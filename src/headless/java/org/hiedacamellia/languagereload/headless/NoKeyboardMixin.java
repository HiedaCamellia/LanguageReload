package org.hiedacamellia.languagereload.headless;

import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.client.ClientTooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The pre-window launcher has no Minecraft instance to query for modifier state.
@Mixin(ClientTooltipFlag.class)
abstract class NoKeyboardMixin {
    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void noKeys(TooltipFlag flag, CallbackInfoReturnable<TooltipFlag> result) {
        result.setReturnValue(new ClientTooltipFlag(flag.isAdvanced(), flag.isCreative(), false, false, false));
    }
}
