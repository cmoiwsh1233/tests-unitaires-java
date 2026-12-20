package com.unittesting.checkout.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryCatalogueTest {
    @Test
    void findsByCodeAndPreservesDisplayOrder() {
        var bread = new Product("B", "Pain", 165, false);
        var milk = new Product("A", "Lait", 200, false);
        var catalogue = new InMemoryCatalogue(List.of(bread, milk));

        assertThat(catalogue.find("A")).contains(milk);
        assertThat(catalogue.find("X")).isEmpty();
        assertThat(catalogue.all()).containsExactly(bread, milk);
    }
}
