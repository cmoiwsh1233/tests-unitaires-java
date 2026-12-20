package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

class CheckoutTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);
    private final Catalogue catalogue = mock(Catalogue.class);
    private final Scale scale = mock(Scale.class);
    private final PaymentTerminal terminal = mock(PaymentTerminal.class);
    private final ReceiptPrinter printer = mock(ReceiptPrinter.class);
    private final Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    private final Checkout checkout = new Checkout(catalogue, List.of(), scale, terminal, printer, clock);

    @BeforeEach
    void setUp() {
        when(catalogue.find("A")).thenReturn(Optional.of(new Product("A", "Lait", 200, false)));
        when(catalogue.find("B")).thenReturn(Optional.of(new Product("B", "Pain", 165, false)));
        when(catalogue.find("F")).thenReturn(Optional.of(new Product("F", "Fraises", 199, true)));
    }

    @Test
    void weighsEachBatchSeparatelyWithoutTray() {
        when(scale.grams()).thenReturn(1020, 520);
        checkout.scan("F");
        checkout.scan("F");
        assertThat(checkout.lines()).extracting(Line::grams).containsExactly(1000, 500);
        checkout.cancel("F");
        assertThat(checkout.lines()).extracting(Line::grams).containsExactly(1000);
    }

    @ParameterizedTest
    @CsvSource({"0", "19", "20"})
    void rejectsNonPositiveNetWeight(int gross) {
        when(scale.grams()).thenReturn(gross);
        assertThatIllegalStateException().isThrownBy(() -> checkout.scan("F"));
        assertThat(checkout.lines()).isEmpty();
    }

    @Test
    void groupsUnitsInOrderOfFirstScan() {
        checkout.scan("A");
        checkout.scan("B");
        checkout.scan("A");
        assertThat(checkout.lines()).extracting(l -> l.product().code()).containsExactly("A", "B");
        assertThat(checkout.lines()).extracting(Line::quantity).containsExactly(2, 1);
        assertThat(checkout.subtotal()).isEqualTo(565);
        verifyNoInteractions(scale);
    }

    @Test
    void cancelsOneUnitThenRemovesEmptyLine() {
        checkout.scan("A");
        checkout.scan("A");
        checkout.cancel("A");
        assertThat(checkout.lines()).extracting(Line::quantity).containsExactly(1);
        assertThat(checkout.subtotal()).isEqualTo(200);
        checkout.cancel("A");
        assertThat(checkout.lines()).isEmpty();
    }

    @Test
    void cannotCancelMissingItem() {
        checkout.scan("A");
        assertThatIllegalArgumentException().isThrownBy(() -> checkout.cancel("B"));
        assertThat(checkout.subtotal()).isEqualTo(200);
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "1, true"})
    void checksExpiryAgainstClock(int days, boolean valid) {
        checkout.scan("A");
        Coupon coupon = new Coupon("FLASH", 50, 0, TODAY.plusDays(days));
        assertThat(checkout.applyCoupon(coupon)).isEqualTo(valid);
        assertThat(checkout.coupons()).hasSize(valid ? 1 : 0);
    }

    @ParameterizedTest
    @CsvSource({"199, true", "200, true", "201, false"})
    void checksPurchaseMinimum(int minimum, boolean accepted) {
        checkout.scan("A");
        assertThat(checkout.applyCoupon(new Coupon("BON", 10, minimum, TODAY))).isEqualTo(accepted);
    }

    @Test
    void rejectsDuplicateCodeEvenWithDifferentAmount() {
        checkout.scan("A");
        assertThat(checkout.applyCoupon(new Coupon("BON", 10, 0, TODAY))).isTrue();
        assertThat(checkout.applyCoupon(new Coupon("BON", 30, 0, TODAY))).isFalse();
        assertThat(checkout.total()).isEqualTo(190);
    }

    @Test
    void appliesPromotionsBeforeCouponsWithoutLoweringThresholdBase() {
        var till = new Checkout(catalogue, List.of(new ThreeForTwo("A"),
                new ThresholdDiscount(600, 50)), scale, terminal, printer, clock);
        till.scan("A");
        till.scan("A");
        till.scan("A");
        till.applyCoupon(new Coupon("BON", 10, 600, TODAY));
        assertThat(till.discounts()).extracting(Discount::amount).containsExactly(200, 50, 10);
        assertThat(till.total()).isEqualTo(340);
    }

    @Test
    void capsDiscountedTotalAtZero() {
        checkout.scan("A");
        checkout.applyCoupon(new Coupon("BON", 500, 0, TODAY));
        assertThat(checkout.total()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "99, 1", "100, 1", "101, 2", "365, 4"})
    void roundsPointsUp(int price, int points) {
        when(catalogue.find("X")).thenReturn(Optional.of(new Product("X", "Thé", price, false)));
        checkout.scan("X");
        assertThat(checkout.pointsEarned()).isEqualTo(points);
    }

    @Test
    void earnsPointsOnDiscountedTotalOnly() {
        checkout.scan("A");
        checkout.applyCoupon(new Coupon("BON", 100, 0, TODAY));
        assertThat(checkout.pointsEarned()).isOne();
        checkout.applyCoupon(new Coupon("OFFERT", 100, 0, TODAY));
        assertThat(checkout.pointsEarned()).isZero();
    }

    @Test
    void cannotPayForEmptyBasket() {
        assertThatIllegalStateException().isThrownBy(checkout::pay);
        verifyNoInteractions(terminal, printer);
        assertThat(checkout.isPaid()).isFalse();
    }

    @Test
    void chargesOnlyDiscountedTotal() {
        checkout.scan("A");
        checkout.applyCoupon(new Coupon("BON", 50, 0, TODAY));
        when(terminal.charge(150)).thenReturn(true);
        assertThat(checkout.pay()).isTrue();
        verify(terminal).charge(150);
        verifyNoMoreInteractions(terminal);
    }

    @Test
    void declinedPaymentLeavesBasketOpenWithoutPrinting() {
        checkout.scan("A");
        when(terminal.charge(200)).thenReturn(false);
        assertThat(checkout.pay()).isFalse();
        verifyNoInteractions(printer);
        assertThat(checkout.isPaid()).isFalse();
        checkout.scan("B");
        assertThat(checkout.subtotal()).isEqualTo(365);
    }

    @Test
    void creditsOnlySuccessfulRetry() {
        checkout.scanLoyaltyCard(30);
        checkout.scan("A");
        when(terminal.charge(200)).thenReturn(false, true);
        assertThat(checkout.pay()).isFalse();
        assertThat(checkout.loyaltyPoints()).isEqualTo(30);
        assertThat(checkout.pay()).isTrue();
        assertThat(checkout.loyaltyPoints()).isEqualTo(32);
        verify(terminal, times(2)).charge(200);
        verify(printer).print(any(Receipt.class));
    }

    @Test
    void successfulPaymentPrintsReceiptAndClosesBasket() {
        checkout.scan("A");
        checkout.scan("B");
        checkout.scan("A");
        Coupon coupon = new Coupon("BON", 100, 0, TODAY);
        checkout.applyCoupon(coupon);
        when(terminal.charge(465)).thenReturn(true);
        assertThat(checkout.pay()).isTrue();
        assertThat(checkout.isPaid()).isTrue();
        assertThat(checkout.hasLoyaltyCard()).isFalse();
        var ticket = ArgumentCaptor.forClass(Receipt.class);
        verify(printer).print(ticket.capture());
        Receipt receipt = ticket.getValue();
        assertThat(receipt.lines()).extracting(Line::quantity).containsExactly(2, 1);
        assertThat(receipt.discounts()).containsExactly(new Discount("Coupon BON", 100));
        assertThat(receipt.total()).isEqualTo(465);
        assertThat(receipt.pointsEarned()).isEqualTo(5);
        assertThatIllegalStateException().isThrownBy(() -> checkout.scan("A"));
        assertThatIllegalStateException().isThrownBy(() -> checkout.cancel("A"));
        assertThatIllegalStateException().isThrownBy(() -> checkout.applyCoupon(coupon));
        assertThatIllegalStateException().isThrownBy(checkout::pay);
        verify(terminal).charge(465);
        verifyNoMoreInteractions(terminal, printer);
    }

    @Test
    void cancellationKeepsOnlyEligibleCouponsAndClearsEmptyBasket() {
        checkout.scan("A");
        checkout.scan("B");
        Coupon small = new Coupon("PETIT", 20, 200, TODAY);
        Coupon large = new Coupon("GRAND", 50, 300, TODAY);
        Coupon gift = new Coupon("CADEAU", 10, 0, TODAY);
        checkout.applyCoupon(small);
        checkout.applyCoupon(large);
        checkout.applyCoupon(gift);
        checkout.cancel("B");
        assertThat(checkout.coupons()).containsExactly(small, gift);
        assertThat(checkout.total()).isEqualTo(170);
        checkout.cancel("A");
        assertThat(checkout.coupons()).isEmpty();
        assertThat(checkout.discounts()).isEmpty();
    }

    @Test
    void unknownBarcodeDoesNotChangeBasket() {
        assertThatIllegalArgumentException().isThrownBy(() -> checkout.scan("unknown"));
        assertThat(checkout.lines()).isEmpty();
        verifyNoInteractions(scale, terminal, printer);
    }

    @Test
    void acceptsOneGramAboveTray() {
        when(scale.grams()).thenReturn(21);
        checkout.scan("F");
        assertThat(checkout.lines()).extracting(Line::grams).containsExactly(1);
    }

    @Test
    void canCancelAnEarlierProductWithoutRemovingTheLast() {
        checkout.scan("A");
        checkout.scan("B");
        checkout.cancel("A");
        assertThat(checkout.lines()).extracting(l -> l.product().code()).containsExactly("B");
    }

    @Test
    void zeroBalanceIsStillALoyaltyCard() {
        checkout.scanLoyaltyCard(0);
        checkout.scan("A");
        when(terminal.charge(200)).thenReturn(true);
        assertThat(checkout.pay()).isTrue();
        assertThat(checkout.loyaltyPoints()).isEqualTo(2);
    }
}
