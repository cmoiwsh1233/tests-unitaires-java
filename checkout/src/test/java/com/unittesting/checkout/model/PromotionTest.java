package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class PromotionTest {

    private static final Product MILK = new Product("A", "Lait", 200, false);

    @Test
    void singleUnitDoesNotCreateZeroValueDiscounts() {
        var lines = List.of(new Line(MILK, 1, 0));
        assertThat(new ThreeForTwo("A").apply(lines, 200)).isEmpty();
        assertThat(new SecondHalfPrice("A").apply(lines, 200)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 0", "3, 200", "4, 200", "5, 200", "6, 400", "9, 600"})
    void threeForTwo(int quantity, int expected) {
        Line line = new Line(MILK, quantity, 0);
        var discount = new ThreeForTwo("A").apply(List.of(line), line.amount());
        assertThat(discount.map(Discount::amount).orElse(0)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 100", "3, 100", "4, 200"})
    void halfPricePairs(int quantity, int expected) {
        Line line = new Line(MILK, quantity, 0);
        var discount = new SecondHalfPrice("A").apply(List.of(line), line.amount());
        assertThat(discount.map(Discount::amount).orElse(0)).isEqualTo(expected);
    }

    @Test
    void roundsEachHalfUp() {
        Line line = new Line(new Product("A", "Lait", 245, false), 4, 0);
        assertThat(new SecondHalfPrice("A").apply(List.of(line), line.amount()))
                .get().extracting(Discount::amount).isEqualTo(246);
    }

    @ParameterizedTest
    @CsvSource({"4999, 0", "5000, 500", "5001, 500"})
    void inclusiveThreshold(int subtotal, int expected) {
        var discount = new ThresholdDiscount(5000, 500).apply(List.of(), subtotal);
        assertThat(discount.map(Discount::amount).orElse(0)).isEqualTo(expected);
    }

    @Test
    void thresholdLabelShowsSavingsWithAMinusSign() {
        var discount = new ThresholdDiscount(5000, 500).apply(List.of(), 5000);
        assertThat(discount).contains(new Discount("-5,00 € dès 50,00 €", 500));
    }

    @Test
    void unitPromotionsIgnoreOtherCodesAndWeightedProducts() {
        var lines = List.of(new Line(MILK, 6, 0),
                new Line(new Product("F", "Fraises", 199, true), 1, 1500));
        assertThat(new ThreeForTwo("F").apply(lines, 1499)).isEmpty();
        assertThat(new SecondHalfPrice("F").apply(lines, 1499)).isEmpty();
    }
}
