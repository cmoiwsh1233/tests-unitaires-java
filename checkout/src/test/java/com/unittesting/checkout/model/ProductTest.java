package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

    @Test
    void rejectsNonPositivePrices() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Product("A", "Lait", 0, false));
        assertThatIllegalArgumentException().isThrownBy(() -> new Product("A", "Lait", -1, false));
        assertThat(new Product("A", "Lait", 1, false).price()).isOne();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void rejectsMissingCodeOrName(String invalid) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Product(invalid, "Lait", 1, false));
        assertThatIllegalArgumentException().isThrownBy(() -> new Product("A", invalid, 1, false));
    }
}
