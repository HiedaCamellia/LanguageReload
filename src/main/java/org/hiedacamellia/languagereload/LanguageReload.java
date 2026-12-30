package org.hiedacamellia.languagereload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hiedacamellia.languagereload.core.config.ClientConfig;
import org.hiedacamellia.languagereload.core.access.IAdvancementsScreen;
import org.hiedacamellia.languagereload.core.mixin.*;

import java.util.LinkedList;


@Mod(LanguageReload.MODID)
public class LanguageReload {
    public static final String MODID = "languagereload";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public static boolean shouldSetSystemLanguage = false;
    public static final String NO_LANGUAGE = "*";

    public LanguageReload(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.register(ClientConfig.class);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        if(FMLLoader.getCurrent().getDist().isClient())
            modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    public static LinkedList<String> getLanguages() {
        var result = new LinkedList<String>();
        var primary = Minecraft.getInstance().getLanguageManager().getSelected();
        if (!NO_LANGUAGE.equals(primary)) result.add(primary);
        result.addAll(ClientConfig.fallbacks);
        return result;
    }

    public static void reloadLanguages() {
        var client = Minecraft.getInstance();

        // Reload language manager
        client.getLanguageManager().onResourceManagerReload(client.getResourceManager());

        // Update window title and chat
        client.updateTitle();
        client.gui.hud.getChat().rescaleChat();

        // Update book and advancements screens
        if (client.gui.screen() instanceof BookViewScreen bookScreen) {
            ((BookScreenAccessor) bookScreen).languagereload_setCachedPageIndex(-1);
        } else if (client.gui.screen() instanceof AdvancementsScreen advancementsScreen) {
            ((IAdvancementsScreen) advancementsScreen).languagereload_recreateWidgets();
        }

        if (client.level != null) {
            // Update signs
            var chunkManager = (ClientChunkManagerAccessor) client.level.getChunkSource();
            var chunks = ((ClientChunkMapAccessor)(Object) chunkManager.languagereload_getChunks()).languagereload_getChunks();
            for (int i = 0; i < chunks.length(); i++) {
                var chunk = chunks.get(i);
                if (chunk == null) continue;
                for (var blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof SignBlockEntity sign)) continue;
                    ((SignTextAccessor) sign.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT)).languagereload_setOrderedMessages(null);
                    ((SignTextAccessor) sign.getText(net.minecraft.world.level.block.entity.SignTextSlot.BACK)).languagereload_setOrderedMessages(null);
                }
            }

            // Update text displays
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof Display.TextDisplay textDisplay) {
                    ((TextDisplayEntityAccessor) textDisplay).languagereload_setTextLines(null);
                }
            }
        }
    }

    public static void setLanguage(String language, LinkedList<String> fallbacks) {
        if (selectLanguage(language, fallbacks)) reloadLanguages();
    }

    // The first-run locale is selected inside an existing reload. Avoid a second nested reload.
    public static boolean selectLanguage(String language, LinkedList<String> fallbacks) {
        var client = Minecraft.getInstance();
        var languageManager = client.getLanguageManager();
        if (!ClientConfig.SPEC.isLoaded()) return false;


        var languageIsSame = languageManager.getSelected().equals(language);
        var fallbacksAreSame = ClientConfig.fallbacks.equals(fallbacks);
        if (languageIsSame && fallbacksAreSame) return false;

        ClientConfig.PREVIOUS_LANGUAGE.set(languageManager.getSelected());
        ClientConfig.PREVIOUS_FALLBACKS.set(ClientConfig.fallbacks);
        ClientConfig.LANGUAGE.set(language);
        ClientConfig.FALLBACKS.set(fallbacks);
        ClientConfig.SPEC.save();

        languageManager.setSelected(language);
        client.options.languageCode = language;
        client.options.save();
        ClientConfig.load();

        return true;
    }
}
