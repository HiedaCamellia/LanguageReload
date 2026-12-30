package org.hiedacamellia.languagereload.core.event;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.ScreenEvent;
import org.hiedacamellia.languagereload.LanguageReload;
import org.hiedacamellia.languagereload.core.access.LanguageShortcut;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = LanguageReload.MODID, value = Dist.CLIENT)
public final class ScreenShortcuts {
    private static boolean down(int key) {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key);
    }

    @SubscribeEvent
    public static void pressed(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() == GLFW.GLFW_KEY_J && down(GLFW.GLFW_KEY_F3)) {
            event.setCanceled(true);
            ((LanguageShortcut) Minecraft.getInstance().keyboardHandler).languagereload$processShortcut();
        }
    }

    @SubscribeEvent
    public static void released(ScreenEvent.KeyReleased.Pre event) {
        if (event.getKeyCode() == GLFW.GLFW_KEY_J && down(GLFW.GLFW_KEY_F3)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void typed(ScreenEvent.CharacterTyped.Pre event) {
        if (down(GLFW.GLFW_KEY_F3) && down(GLFW.GLFW_KEY_J)) event.setCanceled(true);
    }
}
