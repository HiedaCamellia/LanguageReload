package org.hiedacamellia.languagereload.core.mixin;

import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.searchtree.FullTextSearchTree;
import net.minecraft.world.item.ItemStack;
import org.hiedacamellia.languagereload.core.search.MultilingualSearchService;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

@Mixin(FullTextSearchTree.class)
abstract class SearchManagerMixin {
    // Forge builds one tree per creative tab. Capture one snapshot per rebuild.
    @ModifyArg(method = "refresh", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/searchtree/PlainTextSearchTree;create(Ljava/util/List;Ljava/util/function/Function;)Lnet/minecraft/client/searchtree/PlainTextSearchTree;"))
    private Function<Object, Stream<String>> addAliases(Function<Object, Stream<String>> original) {
        var snapshot = ReloadCoordinator.current();
        if (snapshot.translations().isEmpty()) return original;
        return entry -> {
            var text = original.apply(entry);
            if (entry instanceof ItemStack stack) {
                return Stream.concat(text, MultilingualSearchService.aliases(List.of(stack.getHoverName()), snapshot).stream());
            }
            if (entry instanceof RecipeCollection recipes) {
                var names = recipes.getRecipes().stream()
                        .map(recipe -> recipe.getResultItem(recipes.registryAccess()).getHoverName()).toList();
                return Stream.concat(text, MultilingualSearchService.aliases(names, snapshot).stream());
            }
            return text;
        };
    }
}
