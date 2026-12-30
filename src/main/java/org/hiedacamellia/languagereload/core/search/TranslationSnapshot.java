package org.hiedacamellia.languagereload.core.search;

import java.util.LinkedHashMap;
import java.util.Map;

public record TranslationSnapshot(long generation, Map<String, Map<String, String>> translations) {
    public TranslationSnapshot {
        var copy = new LinkedHashMap<String, Map<String, String>>();
        translations.forEach((code, entries) -> copy.put(code, Map.copyOf(entries)));
        translations = java.util.Collections.unmodifiableMap(copy);
    }
}
