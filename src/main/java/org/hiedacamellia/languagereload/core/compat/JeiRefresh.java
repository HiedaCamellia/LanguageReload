package org.hiedacamellia.languagereload.core.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.NeoForge;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.event.LanguageReloadedEvent;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;


@JeiPlugin
public final class JeiRefresh implements IModPlugin {
    private IIngredientManager manager;
    private long generation;

    @Override public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(LanguageReload.MODID, "search");
    }

    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (manager == null) NeoForge.EVENT_BUS.register(this);
        manager = runtime.getIngredientManager();
        generation = ReloadCoordinator.current().generation();
    }

    @Override public void onRuntimeUnavailable() {
        if (manager != null) NeoForge.EVENT_BUS.unregister(this);
        manager = null;
    }

    @net.neoforged.bus.api.SubscribeEvent
    public void changed(LanguageReloadedEvent event) {
        if (manager == null || event.snapshot() != ReloadCoordinator.current() || event.snapshot().generation() <= generation) return;
        generation = event.snapshot().generation();
        try {
            var items = manager.getAllIngredients(VanillaTypes.ITEM_STACK);
            if (!items.isEmpty()) manager.refreshIngredientsAtRuntime(VanillaTypes.ITEM_STACK, items);
        } catch (RuntimeException | LinkageError failure) {
            LanguageReload.LOGGER.warn("JEI search refresh failed for generation {}", generation, failure);
        }
    }
}
