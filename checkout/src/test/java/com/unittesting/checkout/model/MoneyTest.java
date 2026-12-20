package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/** A first test to start from. Add yours next to it. */
class MoneyTest {

    @Test
    void formatsEurosAndCents() {
        assertThat(Money.format(130)).isEqualTo("1,30 €");
    }

    @ParameterizedTest
    @CsvSource({"-180, '-1,80 €'", "-5, '-0,05 €'", "-2147483648, '-21474836,48 €'", "5, '0,05 €'", "0, '0,00 €'"})
    void formatsSignedAmounts(int cents, String expected) {
        assertThat(Money.format(cents)).isEqualTo(expected);
    }
}
