package org.hiedacamellia.languagereload.core.event;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRecipeBookSearchCategoriesEvent;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.search.MultilingualSearchService;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;

import java.util.List;
import java.util.stream.Stream;

@EventBusSubscriber(modid = LanguageReload.MODID, value = Dist.CLIENT)
public final class RecipeSearch {
    // NeoForge 26.3 indexes recipe results separately from creative tooltips.
    // Supply only extra names. The default indexer still owns tooltips and identifiers.
    @SubscribeEvent
    public static void register(RegisterRecipeBookSearchCategoriesEvent event) {
        event.registerResultIndexer((result, context, tooltipContext, flag) -> {
            var snapshot = ReloadCoordinator.current();
            if (snapshot.translations().isEmpty()) return Stream.empty();
            return result.resolve(context, SlotDisplay.ItemStackContentsFactory.INSTANCE)
                    .flatMap(stack -> MultilingualSearchService.aliases(List.of(stack.getHoverName()), snapshot).stream())
                    .map(Component::literal);
        }, (result, access, items, context) -> Stream.empty());
    }
}
