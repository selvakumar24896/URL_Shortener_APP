package com.urlshortener.code;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Base62Test {

    @Test
    void zeroEncodesToSevenZeros() {
        assertThat(Base62.encode(0)).isEqualTo("0000000");
    }

    @Test
    void smallValuesArePaddedToSevenCharacters() {
        assertThat(Base62.encode(1)).isEqualTo("0000001");
        assertThat(Base62.encode(61)).isEqualTo("000000z");
        assertThat(Base62.encode(62)).isEqualTo("0000010");
    }

    @Test
    void largestValueEncodesToSevenZs() {
        assertThat(Base62.encode(Base62.LIMIT - 1)).isEqualTo("zzzzzzz");
    }

    @Test
    void roundTripIncludingZeroAndLargeValues() {
        long[] values = {0, 1, 61, 62, 3_843, 123_456_789L, 3_521_614_606_207L, Base62.LIMIT - 1};
        for (long value : values) {
            assertThat(Base62.decode(Base62.encode(value))).isEqualTo(value);
        }
    }

    @Test
    void encodingIsCaseSensitive() {
        assertThat(Base62.decode("000000a")).isNotEqualTo(Base62.decode("000000A"));
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertThatThrownBy(() -> Base62.encode(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.encode(Base62.LIMIT)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsBadCodesOnDecode() {
        assertThatThrownBy(() -> Base62.decode("abc")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Base62.decode("abc-def")).isInstanceOf(IllegalArgumentException.class);
    }
}
