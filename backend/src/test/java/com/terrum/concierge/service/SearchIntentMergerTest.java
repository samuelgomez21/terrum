package com.terrum.concierge.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.terrum.concierge.interpreter.DeterministicSearchIntentInterpreter;
import com.terrum.concierge.model.SearchIntent;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SearchIntentMergerTest {

    private final DeterministicSearchIntentInterpreter interpreter = new DeterministicSearchIntentInterpreter();
    private final SearchIntentMerger merger = new SearchIntentMerger();

    @Test
    void shouldPreservePreviousAreaAndAddPriceAndTopographyAcrossMessages() {
        SearchIntent first = interpreter.interpret("Quiero unos 2000 metros");
        SearchIntent second = merger.merge(first, interpreter.interpret("maximo 150 millones"));
        SearchIntent third = merger.merge(second, interpreter.interpret("solo planos"));

        assertThat(third.areaMin()).isEqualByComparingTo(new BigDecimal("1800.00"));
        assertThat(third.areaMax()).isEqualByComparingTo(new BigDecimal("2200.00"));
        assertThat(third.priceMax()).isEqualByComparingTo(new BigDecimal("150000000.00"));
        assertThat(third.topography()).isEqualTo("plano");
    }
}
