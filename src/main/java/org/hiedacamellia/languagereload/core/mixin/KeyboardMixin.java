package org.hiedacamellia.languagereload.core.mixin;

import org.hiedacamellia.languagereload.core.access.LanguageShortcut;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.hiedacamellia.languagereload.core.event.ScreenShortcuts;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.config.ClientConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Objects;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin implements LanguageShortcut {
    @Shadow @Final private Minecraft minecraft;

    @Shadow
    protected abstract void debugFeedbackComponent(Component message);

    @Shadow
    protected abstract void debugWarningComponent(Component message);

    @Override
    public void languagereload$processShortcut(boolean shift) {
        if (shift) {
            var languageManager = minecraft.getLanguageManager();

            var language = languageManager.getLanguage(ClientConfig.previousLanguage);
            var noLanguage = ClientConfig.previousLanguage.equals(LanguageReload.NO_LANGUAGE);
            if (language == null && !noLanguage) {
                debugWarningComponent(Component.translatable("debug.reload_languages.switch.failure"));
            } else {
                LanguageReload.setLanguage(ClientConfig.previousLanguage, new LinkedList<>(ClientConfig.previousFallbacks));
                var languages = new ArrayList<Component>() {{
                    if (noLanguage)
                        add(Component.literal("\u2205"));
                    if (language != null)
                        add(language.toComponent());
                    addAll(ClientConfig.fallbacks.stream()
                            .map(languageManager::getLanguage)
                            .filter(Objects::nonNull)
                            .map(LanguageInfo::toComponent)
                            .toList());
                }};
                debugFeedbackComponent(Component.translatable("debug.reload_languages.switch.success", ComponentUtils.formatList(languages, Component.literal(", "))));
            }
        } else {
            LanguageReload.reloadLanguages();
            debugFeedbackComponent(Component.translatable("debug.reload_languages.message"));
        }
    }

    @Inject(method = "handleDebugKeys", at = @At("RETURN"), cancellable = true)
    private void onProcessF3(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (ScreenShortcuts.RELOAD.matches(event)) {
            languagereload$processShortcut(event.hasShiftDown());
            cir.setReturnValue(true);
        }
    }
}
