package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.language.ClientLanguage;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;
import java.util.function.BiConsumer;

@Mixin(ClientLanguage.class)
abstract class TranslationStorageMixin {
    @WrapOperation(method = "loadFrom", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/fml/i18n/I18nManager;loadTranslations(Ljava/lang/String;)Ljava/util/Map;"))
    private static Map<String, String> captureFml(String code, Operation<Map<String, String>> original) {
        var translations = original.call(code);
        translations.forEach(ReloadCoordinator.observe(code, (key, value) -> {}));
        return translations;
    }

    // Leave NeoForge's component consumer and the actual language construction untouched.
    @ModifyArg(method = "appendFrom(Ljava/lang/String;Ljava/util/List;Ljava/util/Map;Ljava/util/Map;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/locale/Language;loadFromJson(Ljava/io/InputStream;Ljava/util/function/BiConsumer;Ljava/util/function/BiConsumer;)V"),
            index = 1)
    private static BiConsumer<String, String> captureText(BiConsumer<String, String> original,
                                                        @Local(argsOnly = true) String code) {
        return ReloadCoordinator.observe(code, original);
    }
}
