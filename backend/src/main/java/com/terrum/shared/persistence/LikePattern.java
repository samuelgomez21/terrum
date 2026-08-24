package com.terrum.shared.persistence;

import java.util.Locale;

public final class LikePattern {

    private static final char ESCAPE = '!';

    private LikePattern() {
    }

    public static String containsLowercase(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return "%" + escape(normalized) + "%";
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == ESCAPE || character == '%' || character == '_') {
                escaped.append(ESCAPE);
            }
            escaped.append(character);
        }
        return escaped.toString();
    }
}
