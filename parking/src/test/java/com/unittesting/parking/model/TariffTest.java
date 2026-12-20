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
}
