package com.unittesting.parking.model;

import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class TariffTest {
    private final Tariff tariff = new Tariff();

    private ZonedDateTime time(String hour) {
        return ZonedDateTime.parse("2026-12-01T" + hour + ":00+01:00[Europe/Paris]");
    }

    @Test
    void freeForFifteenMinutesIncluded() {
        assertThat(tariff.price(time("10:00"), time("10:15"))).isZero();
        assertThat(tariff.price(time("10:00"), time("10:15").plusSeconds(1))).isEqualTo(240);
    }

    @ParameterizedTest
    @CsvSource({"3600,240", "3601,480", "7200,480", "7201,720"})
    void chargesEveryStartedHour(long seconds, int expected) {
        var entry = time("10:00");
        assertThat(tariff.price(entry, entry.plusSeconds(seconds))).isEqualTo(expected);
    }

    @Test
    void aFractionOfASecondStartsAnotherHour() {
        var entry = time("10:00");
        assertThat(tariff.price(entry, entry.plusHours(1).plusNanos(1))).isEqualTo(480);
    }

    @Test
    void nightStartsAtTwentyHours() {
        assertThat(tariff.rateAt(time("19:59"))).isEqualTo(240);
        assertThat(tariff.rateAt(time("20:00"))).isEqualTo(100);
    }

    @Test
    void dayStartsAtEightHours() {
        assertThat(tariff.rateAt(time("07:59"))).isEqualTo(100);
        assertThat(tariff.rateAt(time("08:00"))).isEqualTo(240);
    }

    @Test
    void rateUsesStartOfEachHour() {
        assertThat(tariff.price(time("19:30"), time("21:30"))).isEqualTo(340);
        assertThat(tariff.price(time("07:30"), time("09:30"))).isEqualTo(340);
    }

    @ParameterizedTest
    @CsvSource({"24,0,1800", "25,0,2040", "48,0,3600", "48,30,3840"})
    void capAppliesToEveryTwentyFourHours(int hours, int minutes, int expected) {
        var entry = time("10:00");
        assertThat(tariff.price(entry, entry.plusHours(hours).plusMinutes(minutes))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-03-29T01:30:00+01:00[Europe/Paris],2026-03-29T03:30:00+02:00[Europe/Paris],100",
        "2026-10-25T01:30:00+02:00[Europe/Paris],2026-10-25T03:30:00+01:00[Europe/Paris],300"
    })
    void usesActualTimeAcrossDaylightSaving(String arrival, String departure, int expected) {
        assertThat(tariff.price(ZonedDateTime.parse(arrival), ZonedDateTime.parse(departure)))
                .isEqualTo(expected);
    }
}
