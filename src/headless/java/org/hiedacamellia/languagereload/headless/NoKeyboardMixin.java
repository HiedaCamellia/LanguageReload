package org.hiedacamellia.languagereload.headless;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// ClientTooltipFlag polls GLFW before scheduling a search. No window exists in this test.
@Mixin(Screen.class)
abstract class NoKeyboardMixin {
    @Inject(method = {"hasShiftDown", "hasControlDown", "hasAltDown"}, at = @At("HEAD"), cancellable = true)
    private static void noKeys(CallbackInfoReturnable<Boolean> result) {
        result.setReturnValue(false);
    }
}
