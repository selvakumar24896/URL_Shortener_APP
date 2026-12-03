package com.urlshortener.code;

import com.urlshortener.AppProperties;
import org.springframework.stereotype.Component;

/** Turns a sequence number into a 7-character code: permute, then base62-encode with padding. */
@Component
public class CodeGenerator {

    private final CodePermutation permutation;

    public CodeGenerator(AppProperties properties) {
        this.permutation = new CodePermutation(properties.codeKey());
    }

    public String codeFor(long sequenceValue) {
        return Base62.encode(permutation.permute(sequenceValue));
    }
}
