package org.hiedacamellia.languagereload.headless;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// No search widget exists in the pre-window client.
@Pseudo
@Mixin(targets = "dev.emi.emi.search.EmiSearch", remap = false)
abstract class EmiScreenMixin {
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private static void skipWidget(CallbackInfo ci) {
        ci.cancel();
    }
}
