package com.urlshortener.code;

/**
 * Base62 with a fixed width: digits 0-9, then A-Z, then a-z (case-sensitive).
 * Short values are left-padded with '0' so every code has the same length.
 */
public final class Base62 {

    public static final int CODE_LENGTH = 7;
    private static final String ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int BASE = 62;

    /** 62^7 = 3,521,614,606,208. Valid values are 0 up to (but not including) this. */
    public static final long LIMIT = 3_521_614_606_208L;

    private Base62() {
    }

    public static String encode(long value) {
        if (value < 0 || value >= LIMIT) {
            throw new IllegalArgumentException("value out of range for 7 base62 characters: " + value);
        }
        char[] chars = new char[CODE_LENGTH];
        for (int i = CODE_LENGTH - 1; i >= 0; i--) {
            chars[i] = ALPHABET.charAt((int) (value % BASE));
            value /= BASE;
        }
        return new String(chars);
    }

    public static long decode(String code) {
        if (code == null || code.length() != CODE_LENGTH) {
            throw new IllegalArgumentException("code must be exactly " + CODE_LENGTH + " characters");
        }
        long value = 0;
        for (int i = 0; i < CODE_LENGTH; i++) {
            int digit = ALPHABET.indexOf(code.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("invalid base62 character: " + code.charAt(i));
            }
            value = value * BASE + digit;
        }
        return value;
    }
}
