package com.urlshortener.code;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CodePermutationTest {

    private static final String KEY = "test-only-key-not-a-secret-0123456789";
    private final CodePermutation permutation = new CodePermutation(KEY);

    @Test
    void roundTripIncludingZeroAndLargeValues() {
        long[] values = {0, 1, 2, 62, 1_000_000, 123_456_789_012L, Base62.LIMIT - 2, Base62.LIMIT - 1};
        for (long value : values) {
            assertThat(permutation.unpermute(permutation.permute(value))).isEqualTo(value);
        }
    }

    @Test
    void roundTripForManyRandomValues() {
        Random random = new Random(42);
        for (int i = 0; i < 2_000; i++) {
            long value = Math.floorMod(random.nextLong(), Base62.LIMIT);
            long permuted = permutation.permute(value);
            assertThat(permuted).isBetween(0L, Base62.LIMIT - 1);
            assertThat(permutation.unpermute(permuted)).isEqualTo(value);
        }
    }

    @Test
    void neighbouringValuesGiveDistinctResults() {
        Set<Long> seen = new HashSet<>();
        for (long value = 1; value <= 5_000; value++) {
            assertThat(seen.add(permutation.permute(value))).isTrue();
        }
    }

    @Test
    void sequentialValuesAreNotSequentialAfterPermuting() {
        long first = permutation.permute(1);
        long second = permutation.permute(2);
        assertThat(Math.abs(second - first)).isGreaterThan(1_000L);
    }

    @Test
    void sameKeyIsRepeatableAndDifferentKeyGivesDifferentResult() {
        assertThat(new CodePermutation(KEY).permute(12345)).isEqualTo(permutation.permute(12345));
        assertThat(new CodePermutation("another-test-key-0123456789abcdef").permute(12345))
                .isNotEqualTo(permutation.permute(12345));
    }
}
