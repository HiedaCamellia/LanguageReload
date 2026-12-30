package org.hiedacamellia.languagereload.core.compat;

import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.world.item.ItemStack;
import org.hiedacamellia.languagereload.core.search.MultilingualSearchService;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

// Referenced only by the optional JEI mixin. No aliases are registered permanently.
public final class JeiAliases {
    private JeiAliases() {}

    public static Collection<String> merge(ITypedIngredient<?> typed, Collection<String> original) {
        var snapshot = ReloadCoordinator.current();
        if (snapshot.translations().isEmpty() || !(typed.getIngredient() instanceof ItemStack stack)) return original;
        var extra = MultilingualSearchService.aliases(List.of(stack.getHoverName()), snapshot);
        if (extra.isEmpty()) return original;
        var merged = new LinkedHashSet<>(original);
        merged.addAll(extra);
        return List.copyOf(merged);
    }
}
