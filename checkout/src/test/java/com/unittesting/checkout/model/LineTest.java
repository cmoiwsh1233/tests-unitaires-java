package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class LineTest {

    @ParameterizedTest
    @CsvSource({"199, 1248, 248", "199, 1250, 249", "1, 500, 1", "1, 499, 0"})
    void roundsWeightedPrice(int price, int grams, int expected) {
        Product fruit = new Product("F", "Fraises", price, true);
        assertThat(new Line(fruit, 1, grams).amount()).isEqualTo(expected);
    }
}
