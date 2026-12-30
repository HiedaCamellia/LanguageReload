package org.hiedacamellia.languagereload.core.mixin;

import org.hiedacamellia.languagereload.core.compat.JeiRefresh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mezz.jei.gui.ingredients.IngredientFilter", remap = false)
abstract class JeiFilterMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void rememberFilter(CallbackInfo ci) {
        JeiRefresh.rememberFilter(this);
    }
}
