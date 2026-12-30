package org.hiedacamellia.languagereload.core.compat;

import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.overlay.ScreenOverlay;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.impl.client.search.argument.Argument;
import net.minecraftforge.common.MinecraftForge;
import org.hiedacamellia.languagereload.core.event.LanguageReloadedEvent;
import org.slf4j.LoggerFactory;

@REIPluginClient
public final class ReiRefresh implements REIClientPlugin {
    private static boolean registered;

    @Override public void registerEntries(EntryRegistry registry) {
        install();
    }

    private static synchronized void install() {
        if (registered) return;
        MinecraftForge.EVENT_BUS.addListener(ReiRefresh::refresh);
        registered = true;
    }

    private static void refresh(LanguageReloadedEvent event) {
        try {
            // REI's language-code check misses pack changes with the same primary language.
            Argument.resetCache(false);
            REIRuntime.getInstance().getOverlay().ifPresent(ScreenOverlay::queueReloadSearch);
        } catch (RuntimeException | LinkageError failure) {
            LoggerFactory.getLogger(ReiRefresh.class).warn("Could not refresh REI search", failure);
        }
    }
}
