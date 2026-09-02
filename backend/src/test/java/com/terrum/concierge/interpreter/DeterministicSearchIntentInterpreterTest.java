package com.terrum.concierge.interpreter;

import static org.assertj.core.api.Assertions.assertThat;

import com.terrum.concierge.model.ConciergeSort;
import com.terrum.concierge.model.SearchIntent;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DeterministicSearchIntentInterpreterTest {

    private final DeterministicSearchIntentInterpreter interpreter = new DeterministicSearchIntentInterpreter();

    @Test
    void shouldInterpretSingleAreaWithApproximateRange() {
        SearchIntent intent = interpreter.interpret("Quiero un lote de 2000 metros");

        assertThat(intent.areaMin()).isEqualByComparingTo(new BigDecimal("1800.00"));
        assertThat(intent.areaMax()).isEqualByComparingTo(new BigDecimal("2200.00"));
    }

    @Test
    void shouldInterpretExactAreaRange() {
        SearchIntent intent = interpreter.interpret("Entre 1500 y 2500 m²");

        assertThat(intent.areaMin()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(intent.areaMax()).isEqualByComparingTo(new BigDecimal("2500.00"));
    }

    @Test
    void shouldInterpretPriceMax() {
        SearchIntent intent = interpreter.interpret("Maximo 150 millones");

        assertThat(intent.priceMax()).isEqualByComparingTo(new BigDecimal("150000000.00"));
    }

    @Test
    void shouldInterpretPriceMin() {
        SearchIntent intent = interpreter.interpret("Desde 80 millones");

        assertThat(intent.priceMin()).isEqualByComparingTo(new BigDecimal("80000000.00"));
    }

    @Test
    void shouldInterpretTopography() {
        SearchIntent intent = interpreter.interpret("Solo planos");

        assertThat(intent.topography()).isEqualTo("plano");
    }

    @Test
    void shouldInterpretLargestSort() {
        SearchIntent intent = interpreter.interpret("El mas grande");

        assertThat(intent.sort()).isEqualTo(ConciergeSort.LARGEST);
    }

    @Test
    void shouldInterpretCheapestSort() {
        SearchIntent intent = interpreter.interpret("Mas barato");

        assertThat(intent.sort()).isEqualTo(ConciergeSort.PRICE_ASC);
    }

    @Test
    void shouldInterpretCombinedCriteria() {
        SearchIntent intent = interpreter.interpret("Quiero lote entre 1500 y 2500 metros en Quimbaya maximo 150 millones solo planos mas barato");

        assertThat(intent.areaMin()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(intent.areaMax()).isEqualByComparingTo(new BigDecimal("2500.00"));
        assertThat(intent.priceMax()).isEqualByComparingTo(new BigDecimal("150000000.00"));
        assertThat(intent.topography()).isEqualTo("plano");
        assertThat(intent.location()).isEqualTo("quimbaya");
        assertThat(intent.sort()).isEqualTo(ConciergeSort.PRICE_ASC);
    }
}
