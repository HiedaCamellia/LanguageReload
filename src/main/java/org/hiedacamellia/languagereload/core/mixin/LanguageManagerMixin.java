package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.resources.language.ClientLanguage;
import org.hiedacamellia.languagereload.core.search.LanguageProfile;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.ResourceManager;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.config.ClientConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;

@Mixin(LanguageManager.class)
abstract class LanguageManagerMixin {
    @Shadow private Map<String, LanguageInfo> languages;
    @Shadow public abstract String getSelected();

    @WrapOperation(method = "onResourceManagerReload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/language/ClientLanguage;loadFrom(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/List;Z)Lnet/minecraft/client/resources/language/ClientLanguage;"))
    private ClientLanguage collect(ResourceManager manager, List<String> codes, boolean rtl,
                                   Operation<ClientLanguage> load, @Share("reload") LocalRef<ReloadCoordinator> reload) {
        var profile = new LanguageProfile(getSelected(), ClientConfig.fallbacks);
        var coordinator = ReloadCoordinator.begin(profile, ClientConfig.multilingualItemSearch);
        reload.set(coordinator);
        return coordinator.capture(() -> load.call(manager, codes, rtl));
    }

    // Vanilla's reload callback schedules the search trees immediately afterwards.
    @Inject(method = "onResourceManagerReload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;inject(Lnet/minecraft/locale/Language;)V", shift = At.Shift.AFTER))
    private void publish(ResourceManager manager, CallbackInfo ci, @Share("reload") LocalRef<ReloadCoordinator> reload) {
        if (reload.get() != null) reload.get().publish();
    }

    @Inject(method = "onResourceManagerReload", at = @At("RETURN"))
    private void complete(ResourceManager manager, CallbackInfo ci, @Share("reload") LocalRef<ReloadCoordinator> reload) {
        if (reload.get() != null) reload.get().complete();
    }

    @Redirect(method = "onResourceManagerReload", at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    boolean onReload$addFallbacks(List<String> list, Object enUsCode) {
        var profile = new LanguageProfile(getSelected(), ClientConfig.fallbacks);
        list.addAll(profile.loadFallbacks(code -> Language.DEFAULT.equals(code) || languages.containsKey(code)));
        if (Language.DEFAULT.equals(getSelected())) list.add(Language.DEFAULT);
        return true;
    }

    @ModifyExpressionValue(method = "onResourceManagerReload", at = @At(value = "INVOKE", remap = false,
            target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"))
    boolean onReload$ignoreNoLanguage(boolean original) {
        return original || getSelected().equals(LanguageReload.NO_LANGUAGE);
    }

    @Inject(method = "onResourceManagerReload", at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    void onReload$setSystemLanguage(ResourceManager manager, CallbackInfo ci) {
        if (LanguageReload.shouldSetSystemLanguage) {
            LanguageReload.shouldSetSystemLanguage = false;
            LanguageReload.LOGGER.info("Language is not set. Setting it to system language");

            var locale = Locale.getDefault();
            var matchingLanguages = languages.keySet().stream()
                    .filter(code -> code.split("_")[0].equalsIgnoreCase(locale.getLanguage()))
                    .toList();
            var count = matchingLanguages.size();
            if (count > 1) matchingLanguages.stream()
                    .filter(code -> {
                        var split = code.split("_");
                        if (split.length < 2) return false;
                        return split[1].equalsIgnoreCase(locale.getCountry());
                    })
                    .findFirst()
                    .ifPresent(lang -> setSystemLanguage(lang, locale));
            else if (count == 1) setSystemLanguage(matchingLanguages.getFirst(), locale);
        }
    }

    @Unique
    private static void setSystemLanguage(String lang, Locale locale) {
        LanguageReload.LOGGER.info("Set language to {} (mapped from {})", lang, locale.toLanguageTag());
        var fallbacks = new LinkedList<String>();
        if (!lang.equals(Language.DEFAULT)) fallbacks.add(Language.DEFAULT);
        LanguageReload.selectLanguage(lang, fallbacks);
    }
}
