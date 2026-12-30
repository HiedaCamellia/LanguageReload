package org.hiedacamellia.languagereload.core.compat;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.common.Internal;
import net.minecraft.world.item.ItemStack;
import org.hiedacamellia.languagereload.core.search.MultilingualSearchService;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

// Referenced only by the optional JEI mixin. No aliases are registered permanently.
public final class JeiAliases {
    private JeiAliases() {}

    public static Collection<String> merge(ITypedIngredient<?> typed, Collection<String> original, boolean legacy) {
        var snapshot = ReloadCoordinator.current();
        if (snapshot.translations().isEmpty() || !(typed.getIngredient() instanceof ItemStack stack)) return original;
        if (legacy && !legacyEnabled()) return original;
        var extra = MultilingualSearchService.aliases(List.of(stack.getHoverName()), snapshot);
        if (extra.isEmpty()) return original;
        var merged = new LinkedHashSet<>(original);
        merged.addAll(extra);
        return List.copyOf(merged);
    }

    // Earlier builds read the toggle in PluginLoader, before our search-only merge.
    private static boolean legacyEnabled() {
        try {
            return Internal.getOptionalJeiClientConfigs()
                    .map(configs -> configs.getIngredientFilterConfig().getSearchIngredientAliases()).orElse(false);
        } catch (LinkageError incompatibleConfig) {
            return false;
        }
    }
}
