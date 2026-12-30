package org.hiedacamellia.languagereload.headless;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// ModList is not yet populated before window creation.
@Pseudo
@Mixin(targets = "dev.emi.emi.EmiUtil", remap = false)
abstract class EmiModNameMixin {
    @Inject(method = "getModName", at = @At("HEAD"), cancellable = true)
    private static void modName(String namespace, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(namespace);
    }
}
