package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.language.ClientLanguage;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.BiConsumer;

@Mixin(ClientLanguage.class)
abstract class TranslationStorageMixin {
    @ModifyArg(method = "appendFrom", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;loadFromJson(Ljava/io/InputStream;Ljava/util/function/BiConsumer;)V"))
    private static BiConsumer<String, String> captureText(BiConsumer<String, String> original,
                                                         @Local(argsOnly = true) String code) {
        return ReloadCoordinator.observe(code, original);
    }
}
