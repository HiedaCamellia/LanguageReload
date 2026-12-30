package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.network.chat.Component;
import org.hiedacamellia.languagereload.core.search.MultilingualSearchService;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = SessionSearchTrees.class, priority = 990)
abstract class SearchManagerMixin {
    @ModifyExpressionValue(method = "lambda$getTooltipLines$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getTooltipLines(Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;"))
    private static List<Component> addAliases(List<Component> lines) {
        return MultilingualSearchService.extend(lines, ReloadCoordinator.current());
    }
}
