package com.unittesting.parking.model;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class CarParkTest {

    private static final class TestClock extends Clock {
        private Instant instant = Instant.parse("2026-12-01T09:00:00Z");
        private final ZoneId zone;

        TestClock(ZoneId zone) {
            this.zone = zone;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId newZone) {
            return Clock.fixed(instant, newZone);
        }

        @Override
        public Instant instant() {
            return instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }
    }

    private TestClock clock;
    private Barrier entryBarrier;
    private Barrier exitBarrier;
    private TicketPrinter printer;
    private PaymentTerminal terminal;
    private CarPark park;

    @BeforeEach
    void setUp() {
        clock = new TestClock(ZoneId.of("Europe/Paris"));
        entryBarrier = mock(Barrier.class);
        exitBarrier = mock(Barrier.class);
        printer = mock(TicketPrinter.class);
        terminal = mock(PaymentTerminal.class);
        park = new CarPark(2, clock, new Tariff(), entryBarrier, exitBarrier, printer, terminal);
    }

    @Test
    void fullCarParkRejectsCars() {
        Ticket first = park.enter().orElseThrow();
        Ticket second = park.enter().orElseThrow();
        assertThat(park.enter()).isEmpty();
        assertThat(park.freeSpaces()).isZero();
        verify(printer).print(first);
        verify(printer).print(second);
        verifyNoMoreInteractions(printer);
    }

    @Test
    void barrierStaysClosedIfFull() {
        park.enter().orElseThrow();
        park.enter().orElseThrow();
        clearInvocations(entryBarrier, printer);

        assertThat(park.enter()).isEmpty();
        verifyNoInteractions(entryBarrier, printer);
    }

    @Test
    void ticketNumbersNeverRepeated() {
        Ticket first = park.enter().orElseThrow();
        Ticket second = park.enter().orElseThrow();
        when(terminal.charge(anyInt())).thenReturn(true);
        Ticket replacement = park.lostTicket().orElseThrow();

        assertThat(first.number()).isEqualTo(1);
        assertThat(second.number()).isEqualTo(2);
        assertThat(replacement.number()).isEqualTo(3);
        assertThat(park.exit(replacement)).isTrue();
        assertThat(park.enter().orElseThrow().number()).isEqualTo(4);
    }

    @Test
    void gracePeriodIncludesLastSecond() {
        Ticket ticket = park.enter().orElseThrow();
        clock.advance(Duration.ofMinutes(50));
        when(terminal.charge(240)).thenReturn(true);
        assertThat(park.pay(ticket)).isTrue();

        clock.advance(Duration.ofMinutes(15));
        assertThat(park.amountDue(ticket)).isZero();
    }

    @Test
    void onlyUnpaidDifferenceRemainsDue() {
        Ticket ticket = park.enter().orElseThrow();
        clock.advance(Duration.ofMinutes(50));
        when(terminal.charge(240)).thenReturn(true);
        assertThat(park.pay(ticket)).isTrue();

        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThat(park.amountDue(ticket)).isEqualTo(240);
        assertThat(park.pay(ticket)).isTrue();
        assertThat(ticket.amountPaid()).isEqualTo(480);
        verify(terminal, times(2)).charge(240);
    }

    @Test
    void amountDueNeverNegative() {
        Ticket ticket = park.enter().orElseThrow();
        ticket.recordPayment(2500, park.now());
        clock.advance(Duration.ofMinutes(16));
        assertThat(park.amountDue(ticket)).isZero();
    }

    @Test
    void freeParkingDoesNotContactTerminal() {
        Ticket ticket = park.enter().orElseThrow();
        assertThat(park.pay(ticket)).isTrue();
        assertThat(ticket.isPaid()).isTrue();
        assertThat(ticket.amountPaid()).isZero();
        assertThat(ticket.paidAt()).isEqualTo(park.now());
        verifyNoInteractions(terminal);
    }

    @Test
    void declinedPaymentDoesNotValidateTicket() {
        Ticket ticket = park.enter().orElseThrow();
        clock.advance(Duration.ofMinutes(30));
        when(terminal.charge(240)).thenReturn(false);
        assertThat(park.pay(ticket)).isFalse();

        assertThat(ticket.isPaid()).isFalse();
        assertThat(ticket.amountPaid()).isZero();
        assertThat(ticket.paidAt()).isNull();
        assertThat(park.amountDue(ticket)).isEqualTo(240);
        verify(terminal).charge(240);
    }

    @Test
    void lostTicketCostsTwentyFiveEuros() {
        park.enter().orElseThrow();
        when(terminal.charge(2500)).thenReturn(true);
        Ticket replacement = park.lostTicket().orElseThrow();

        verify(terminal).charge(2500);
        assertThat(replacement.isPaid()).isTrue();
        assertThat(replacement.amountPaid()).isEqualTo(2500);
        assertThat(replacement.paidAt()).isEqualTo(park.now());
    }

    @Test
    void declinedLostTicketReturnsEmpty() {
        Ticket original = park.enter().orElseThrow();
        when(terminal.charge(2500)).thenReturn(false);

        assertThat(park.lostTicket()).isEmpty();
        verify(terminal).charge(2500);
        assertThat(park.enter().orElseThrow().number()).isEqualTo(original.number() + 1);
    }

    @Test
    void ticketCanOnlyBeUsedOnce() {
        Ticket ticket = park.enter().orElseThrow();
        assertThat(park.exit(ticket)).isTrue();
        assertThat(ticket.isUsed()).isTrue();
        assertThat(park.exit(ticket)).isFalse();
        verify(exitBarrier, times(1)).open();
        assertThatThrownBy(() -> park.pay(ticket)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void exitFreesOneSpace() {
        Ticket first = park.enter().orElseThrow();
        Ticket second = park.enter().orElseThrow();
        assertThat(park.freeSpaces()).isZero();

        assertThat(park.exit(first)).isTrue();
        assertThat(park.freeSpaces()).isEqualTo(1);
        assertThat(park.enter().orElseThrow().number()).isGreaterThan(second.number());
        assertThat(park.freeSpaces()).isZero();
    }

    @Test
    void capacityMustBePositive() {
        for (int capacity : new int[]{0, -1}) {
            assertThatThrownBy(() -> new CarPark(capacity, clock, new Tariff(),
                    entryBarrier, exitBarrier, printer, terminal))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void entryPrintsTicketAndOpensBarrier() {
        ZonedDateTime arrival = park.now();
        Ticket ticket = park.enter().orElseThrow();

        assertThat(ticket.entry()).isEqualTo(arrival);
        assertThat(ticket.isUsed()).isFalse();
        assertThat(park.capacity()).isEqualTo(2);
        assertThat(park.freeSpaces()).isEqualTo(1);
        var order = inOrder(printer, entryBarrier);
        order.verify(printer).print(ticket);
        order.verify(entryBarrier).open();
        verifyNoInteractions(exitBarrier, terminal);
    }

    @Test
    void unpaidTicketCannotOpenExitBarrier() {
        Ticket ticket = park.enter().orElseThrow();
        clock.advance(Duration.ofHours(1));

        assertThat(park.exit(ticket)).isFalse();
        assertThat(ticket.isUsed()).isFalse();
        assertThat(park.freeSpaces()).isEqualTo(1);
        verifyNoInteractions(exitBarrier, terminal);
    }

    @Test
    void paymentAfterGracePeriodPreservesPreviousPaymentIfDeclined() {
        Ticket ticket = park.enter().orElseThrow();
        clock.advance(Duration.ofMinutes(50));
        when(terminal.charge(240)).thenReturn(true, false);
        assertThat(park.pay(ticket)).isTrue();
        ZonedDateTime firstPayment = ticket.paidAt();

        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThat(park.pay(ticket)).isFalse();
        assertThat(ticket.amountPaid()).isEqualTo(240);
        assertThat(ticket.paidAt()).isEqualTo(firstPayment);
        assertThat(park.amountDue(ticket)).isEqualTo(240);
    }

    @Test
    void paidPassAllowsExitAtFifteenMinutes() {
        park.enter().orElseThrow();
        when(terminal.charge(2500)).thenReturn(true);
        Ticket replacement = park.lostTicket().orElseThrow();
        clock.advance(Duration.ofMinutes(15));

        assertThat(park.exit(replacement)).isTrue();
        assertThat(park.freeSpaces()).isEqualTo(2);
        assertThat(replacement.isUsed()).isTrue();
        verify(exitBarrier).open();
    }
}
