package org.hiedacamellia.languagereload.core.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.event.LanguageReloadedEvent;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Collection;

@JeiPlugin
public final class JeiRefresh implements IModPlugin {
    private static WeakReference<Object> filter = new WeakReference<>(null);
    private static final Method REFRESH = findRefresh();
    private IIngredientManager manager;
    private long generation;

    private static Method findRefresh() {
        try {
            return IIngredientManager.class.getMethod("refreshIngredientsAtRuntime", IIngredientType.class, Collection.class);
        } catch (NoSuchMethodException legacy) {
            return null;
        }
    }

    public static void rememberFilter(Object instance) {
        if (REFRESH == null) filter = new WeakReference<>(instance);
    }

    @Override public ResourceLocation getPluginUid() {
        return new ResourceLocation(LanguageReload.MODID, "search");
    }

    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (manager == null) MinecraftForge.EVENT_BUS.register(this);
        manager = runtime.getIngredientManager();
        generation = ReloadCoordinator.current().generation();
    }

    @Override public void onRuntimeUnavailable() {
        if (manager != null) MinecraftForge.EVENT_BUS.unregister(this);
        manager = null;
        filter.clear();
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public void changed(LanguageReloadedEvent event) {
        if (manager == null || event.snapshot() != ReloadCoordinator.current() || event.snapshot().generation() <= generation) return;
        generation = event.snapshot().generation();
        try {
            if (REFRESH != null) {
                var items = manager.getAllIngredients(VanillaTypes.ITEM_STACK);
                if (!items.isEmpty()) REFRESH.invoke(manager, VanillaTypes.ITEM_STACK, items);
            } else {
                var legacy = filter.get();
                if (legacy != null) legacy.getClass().getMethod("rebuildItemFilter").invoke(legacy);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LanguageReload.LOGGER.warn("JEI search refresh failed for generation {}", generation, failure);
        }
    }
}
