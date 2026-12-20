package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ProductTest {

    @Test
    void rejectsNonPositivePrices() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Product("A", "Lait", 0, false));
        assertThatIllegalArgumentException().isThrownBy(() -> new Product("A", "Lait", -1, false));
        assertThat(new Product("A", "Lait", 1, false).price()).isOne();
    }
}
