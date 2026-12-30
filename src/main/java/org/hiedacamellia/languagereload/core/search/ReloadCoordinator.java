package org.hiedacamellia.languagereload.core.search;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import org.hiedacamellia.languagereload.core.event.*;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Collect only during the synchronous ClientLanguage.loadFrom call, including nested reloads. */
public final class ReloadCoordinator {
    private static final ThreadLocal<ReloadCoordinator> ACTIVE = new ThreadLocal<>();
    private static volatile TranslationSnapshot current = new TranslationSnapshot(0, Map.of());
    private final Map<String, Map<String, String>> entries = new LinkedHashMap<>();

    private LanguageProfile profile;
    private TranslationSnapshot published;
    private boolean completed;

    public static ReloadCoordinator begin(LanguageProfile profile, boolean enabled) {
        var client = Minecraft.getInstance();
        if (client != null && !client.isSameThread()) throw new IllegalStateException("Language reload off client thread");
        var reload = new ReloadCoordinator(enabled ? profile.fallbacks() : List.of());
        reload.profile = profile;
        MinecraftForge.EVENT_BUS.post(new LanguageChangingEvent(profile, current));
        return reload;
    }

    ReloadCoordinator(List<String> fallbacks) {
        for (String code : fallbacks) entries.put(code, new HashMap<>());
    }

    public <T> T capture(Supplier<T> loader) {
        var previous = ACTIVE.get();
        ACTIVE.set(this);
        try {
            return loader.get();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    public static BiConsumer<String, String> observe(String code, BiConsumer<String, String> original) {
        var active = ACTIVE.get();
        var table = active == null ? null : active.entries.get(code);
        return table == null ? original : original.andThen(table::put);
    }

    public static TranslationSnapshot current() {
        return current;
    }

    // Called on the client thread after Language.inject succeeds.
    public void publish() {
        if (published != null) return;
        published = new TranslationSnapshot(current.generation() + 1, entries);
        current = published;
        if (profile != null) MinecraftForge.EVENT_BUS.post(new LanguageSearchIndexInvalidatedEvent(profile, published));
    }

    public void complete() {
        if (completed || published == null || current != published || profile == null) return;
        completed = true;
        MinecraftForge.EVENT_BUS.post(new LanguageReloadedEvent(profile, published));
    }
}
