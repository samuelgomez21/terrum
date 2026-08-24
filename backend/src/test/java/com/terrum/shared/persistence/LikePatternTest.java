package com.terrum.shared.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LikePatternTest {

    @Test
    void shouldEscapeBangForEscapeBangLikeQueries() {
        assertThat(LikePattern.containsLowercase("Quim!ba")).isEqualTo("%quim!!ba%");
    }

    @Test
    void shouldEscapePercentUnderscoreAndBangInOrder() {
        assertThat(LikePattern.containsLowercase("Quim%_!")).isEqualTo("%quim!%!_!!%");
    }
}
