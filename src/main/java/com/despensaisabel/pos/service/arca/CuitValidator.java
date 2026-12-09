package com.despensaisabel.pos.service.arca;

public final class CuitValidator {

    private static final int[] WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private CuitValidator() {
    }

    public static String cleanDigits(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9]", "");
    }

    public static boolean isValid(String raw) {
        String digits = cleanDigits(raw);
        if (digits.length() != 11) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += (digits.charAt(i) - '0') * WEIGHTS[i];
        }
        int mod = 11 - (sum % 11);
        int expected = (mod == 11) ? 0 : (mod == 10 ? 9 : mod);
        int actual = digits.charAt(10) - '0';
        return actual == expected;
    }

    public static String format(String raw) {
        String digits = cleanDigits(raw);
        if (digits.length() != 11) {
            return raw != null ? raw.trim() : "";
        }
        return digits.substring(0, 2) + "-" + digits.substring(2, 10) + "-" + digits.substring(10);
    }

    public static long toLong(String raw) {
        String digits = cleanDigits(raw);
        if (digits.isEmpty()) {
            return 0L;
        }
        return Long.parseLong(digits);
    }
}
