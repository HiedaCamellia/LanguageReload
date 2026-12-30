package org.hiedacamellia.languagereload.core.event;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.access.LanguageShortcut;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = LanguageReload.MODID, value = Dist.CLIENT)
public final class ScreenShortcuts {
    public static final KeyMapping RELOAD = new KeyMapping("key.debug.reloadLanguages",
            GLFW.GLFW_KEY_J, KeyMapping.Category.DEBUG);

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(RELOAD);
    }

    private static boolean debugDown() {
        return Minecraft.getInstance().options.keyDebugModifier.isDown();
    }

    @SubscribeEvent
    public static void pressed(ScreenEvent.KeyPressed.Pre event) {
        if (debugDown() && RELOAD.matches(event.getKeyEvent())) {
            event.setCanceled(true);
            ((LanguageShortcut) Minecraft.getInstance().keyboardHandler)
                    .languagereload$processShortcut(event.getKeyEvent().hasShiftDown());
        }
    }

    @SubscribeEvent
    public static void released(ScreenEvent.KeyReleased.Pre event) {
        if (debugDown() && RELOAD.matches(event.getKeyEvent())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void typed(ScreenEvent.CharacterTyped.Pre event) {
        if (debugDown() && !RELOAD.isUnbound() && InputConstants.isKeyDown(
                Minecraft.getInstance().getWindow(), RELOAD.getKey().getValue())) event.setCanceled(true);
    }
}
