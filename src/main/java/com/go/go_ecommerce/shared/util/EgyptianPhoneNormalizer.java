package com.go.go_ecommerce.shared.util;

/**
 * Normalizes Egyptian mobile numbers to the canonical {@code eg_mobile} E.164 format
 * enforced by PostgreSQL ({@code ^\+201[0125][0-9]{8}$}).
 */
public final class EgyptianPhoneNormalizer {

    public static final String INPUT_REGEX = "^(?:\\+20|0020|0)1[0125][0-9]{8}$";

    private EgyptianPhoneNormalizer() {}

    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("+20")) {
            return trimmed;
        }
        if (trimmed.startsWith("0020")) {
            return "+20" + trimmed.substring(4);
        }
        if (trimmed.startsWith("0")) {
            return "+20" + trimmed.substring(1);
        }
        return trimmed;
    }
}
