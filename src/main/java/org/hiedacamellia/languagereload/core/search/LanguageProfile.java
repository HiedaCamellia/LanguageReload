package org.hiedacamellia.languagereload.core.search;

import java.util.List;
import java.util.function.Predicate;

public record LanguageProfile(String primary, List<String> fallbacks) {
    public LanguageProfile {
        fallbacks = fallbacks.stream().filter(code -> !code.equals(primary)).distinct().toList();
    }

    public List<String> loadFallbacks(Predicate<String> available) {
        var codes = fallbacks.stream().filter(available).toList();
        if (codes.isEmpty() && !primary.equals("*") && !available.test(primary)) return List.of("en_us");
        var ordered = new java.util.ArrayList<>(codes);
        java.util.Collections.reverse(ordered);
        return List.copyOf(ordered);
    }
}
