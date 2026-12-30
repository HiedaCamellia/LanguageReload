package org.hiedacamellia.languagereload.core.search;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SearchTest {

    @Test void fallbackOrderAndNoLanguage() {
        var profile = new LanguageProfile("zh_cn", List.of("en_us", "es_es", "zh_cn", "en_us"));
        assertEquals(List.of("es_es", "en_us"), profile.loadFallbacks(code -> true));
        assertEquals(List.of("en_us"), profile.loadFallbacks(code -> false));
        assertTrue(new LanguageProfile("*", List.of()).loadFallbacks(code -> false).isEmpty());
    }

    @Test void forgePackPriority() {
        var text = new HashMap<String, String>();
        var session = new ReloadCoordinator(List.of("en_us"));
        session.capture(() -> {
            var sink = ReloadCoordinator.observe("en_us", text::put);
            sink.accept("item", "base");
            var json = "{\"item\":\"pack\"}";
            Language.loadFromJson(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), sink);
            return null;
        });
        session.publish();
        var table = ReloadCoordinator.current().translations().get("en_us");
        assertEquals("pack", table.get("item"));
        assertThrows(UnsupportedOperationException.class, () -> table.clear());
    }

    @Test void switchesNeverChangeRealTooltip() {
        var original = List.<Component>of(Component.translatableWithFallback("test.item", "钻石"));
        long generation = ReloadCoordinator.current().generation();
        for (var pair : List.of(List.of("en_us", "Diamond"), List.of("es_es", "Diamante"), List.of("ar_sa", "ألماس"))) {
            var session = new ReloadCoordinator(List.of(pair.get(0)));
            session.capture(() -> {
                ReloadCoordinator.observe(pair.get(0), (k, v) -> {}).accept("test.item", pair.get(pair.size() - 1));
                return null;
            });
            session.publish();
            var snapshot = ReloadCoordinator.current();
            assertEquals(++generation, snapshot.generation());
            assertEquals(List.of("钻石", pair.get(pair.size() - 1)), MultilingualSearchService.extend(original, snapshot)
                    .stream().map(Component::getString).toList());
            assertEquals("钻石", original.get(0).getString());
        }
        new ReloadCoordinator(List.of()).publish();
        assertSame(original, MultilingualSearchService.extend(original, ReloadCoordinator.current()));
    }

    @Test void failedLoadsDoNotLeak() {
        var before = ReloadCoordinator.current();
        var session = new ReloadCoordinator(List.of("en_us"));
        assertThrows(IllegalStateException.class, () -> session.capture(() -> { throw new IllegalStateException(); }));
        assertSame(before, ReloadCoordinator.current());
        java.util.function.BiConsumer<String, String> sink = (k, v) -> {};
        assertSame(sink, ReloadCoordinator.observe("en_us", sink));
    }
}
