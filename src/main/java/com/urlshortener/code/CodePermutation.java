package com.urlshortener.code;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * A keyed, reversible shuffle of the numbers 0 .. 62^7 - 1 (ADR-002).
 *
 * How it works, in short:
 * - A Feistel network is a standard way to build a reversible shuffle from any
 *   scrambling function. We use HMAC-SHA256 (keyed with the secret) as that function.
 * - A Feistel network needs a range that is a power of two. We use 2^42, which is a bit
 *   larger than 62^7. If a result lands outside 0 .. 62^7 - 1, we run it through again
 *   ("cycle walking") until it lands inside. This keeps the shuffle one-to-one.
 */
public final class CodePermutation {

    private static final int HALF_BITS = 21;              // 2 halves x 21 bits = 42 bits
    private static final long HALF_MASK = (1L << HALF_BITS) - 1;
    private static final int ROUNDS = 6;

    private final SecretKeySpec key;

    public CodePermutation(String secret) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public long permute(long value) {
        checkRange(value);
        long x = value;
        do {
            x = encryptBlock(x);
        } while (x >= Base62.LIMIT);
        return x;
    }

    public long unpermute(long value) {
        checkRange(value);
        long x = value;
        do {
            x = decryptBlock(x);
        } while (x >= Base62.LIMIT);
        return x;
    }

    private long encryptBlock(long x) {
        long left = x >>> HALF_BITS;
        long right = x & HALF_MASK;
        for (int round = 0; round < ROUNDS; round++) {
            long next = left ^ roundFunction(round, right);
            left = right;
            right = next;
        }
        return (left << HALF_BITS) | right;
    }

    private long decryptBlock(long x) {
        long left = x >>> HALF_BITS;
        long right = x & HALF_MASK;
        for (int round = ROUNDS - 1; round >= 0; round--) {
            long previousLeft = right ^ roundFunction(round, left);
            right = left;
            left = previousLeft;
        }
        return (left << HALF_BITS) | right;
    }

    private long roundFunction(int round, long half) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256"); // Mac objects are not thread-safe, so make one per call
            mac.init(key);
            byte[] input = ByteBuffer.allocate(5).put((byte) round).putInt((int) half).array();
            long hash = ByteBuffer.wrap(mac.doFinal(input)).getLong();
            return hash & HALF_MASK;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    private static void checkRange(long value) {
        if (value < 0 || value >= Base62.LIMIT) {
            throw new IllegalArgumentException("value out of range: " + value);
        }
    }
}
