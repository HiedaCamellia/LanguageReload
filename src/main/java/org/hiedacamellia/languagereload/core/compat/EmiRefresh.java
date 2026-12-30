package org.hiedacamellia.languagereload.core.compat;

import dev.emi.emi.api.*;
import dev.emi.emi.config.EmiConfig;
import dev.emi.emi.runtime.EmiReloadManager;
import dev.emi.emi.search.EmiSearch;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import org.hiedacamellia.languagereload.core.event.LanguageReloadedEvent;
import org.slf4j.LoggerFactory;

@EmiEntrypoint
public final class EmiRefresh implements EmiPlugin {
    private static boolean registered;
    private static volatile boolean pending;

    @Override public void register(EmiRegistry registry) {
        install();
    }

    private static synchronized void install() {
        if (registered) return;
        MinecraftForge.EVENT_BUS.addListener((LanguageReloadedEvent event) -> pending = true);
        MinecraftForge.EVENT_BUS.addListener(EmiRefresh::tick);
        registered = true;
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pending) return;
        // EMI also bakes on a worker during login. Wait for it, coalescing rapid switches.
        synchronized (EmiReloadManager.class) {
            if (EmiReloadManager.getStatus() <= 0) pending = false;
            if (!EmiReloadManager.isLoaded()) return;
            pending = false;
            boolean appendId = EmiConfig.appendItemModId;
            try {
                EmiSearch.bake();
                EmiSearch.update();
            } catch (RuntimeException | LinkageError failure) {
                LoggerFactory.getLogger(EmiRefresh.class).warn("Could not refresh EMI search", failure);
            } finally {
                EmiConfig.appendItemModId = appendId;
            }
        }
    }
}
