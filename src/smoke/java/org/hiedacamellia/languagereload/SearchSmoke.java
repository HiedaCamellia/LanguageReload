package org.hiedacamellia.languagereload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.hiedacamellia.languagereload.core.search.ReloadCoordinator;

import java.util.LinkedList;
import java.util.List;

@EventBusSubscriber(modid = LanguageReload.MODID)
public final class SearchSmoke {
    private static int frames;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post tick) {
        var client = Minecraft.getInstance();
        if (client.gui.overlay() != null || client.gui.screen() == null) return;
        if (frames++ == 0) {
            client.gui.setScreen(new net.minecraft.client.gui.screens.options.LanguageSelectScreen(
                    client.gui.screen(), client.options, client.getLanguageManager()));
            return;
        }
        if (frames < 6) return;
        if (!(client.gui.screen() instanceof net.minecraft.client.gui.screens.options.LanguageSelectScreen screen))
            throw new AssertionError("Language selection screen was replaced");
        if (screen.children().stream().filter(org.hiedacamellia.languagereload.client.gui.LanguageList.class::isInstance).count() != 2)
            throw new AssertionError("missing language lists");
        LanguageReload.LOGGER.info("LANGUAGE_SCREEN_PASS");
        var trees = new SessionSearchTrees();
        var registries = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        // The main menu does not have a server registry sync.
        Items.DIAMOND.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.builder()
                .set(net.minecraft.core.component.DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.translatable("item.minecraft.diamond"))
                .build());
        var diamond = new ItemStack(Items.DIAMOND);
        diamond.set(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY,
                net.minecraft.world.item.component.TooltipDisplay.DEFAULT.withHidden(
                        net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, true));
        for (var pair : List.of(List.of("zh_cn", "en_us", "diamond", "钻石"),
                                List.of("en_us", "es_es", "diamante", "Diamond"),
                                List.of("ar_sa", "zh_cn", "钻石", ""))) {
            LanguageReload.setLanguage(pair.get(0), new LinkedList<>(List.of(pair.get(1))));
            trees.updateCreativeTooltips(registries, List.of(diamond));
            if (!trees.creativeNameSearch().search(pair.get(2)).contains(diamond))
                throw new AssertionError("Missing alias " + pair);
            if (!pair.get(3).isEmpty() && !diamond.getHoverName().getString().equals(pair.get(3)))
                throw new AssertionError("Display language changed " + pair);
            if (pair.get(0).equals("en_us") && !trees.creativeNameSearch().search("钻石").isEmpty())
                throw new AssertionError("Stale Chinese alias");
            if (pair.get(0).equals("ar_sa") && !client.getLanguageManager().getSelected().equals("ar_sa"))
                throw new AssertionError("RTL language not selected");
            LanguageReload.LOGGER.info("SEARCH_SMOKE {} generation {}", pair, ReloadCoordinator.current().generation());
        }
        var modifier = client.options.keyDebugModifier;
        var before = ReloadCoordinator.current().generation();
        boolean down = modifier.isDown();
        try {
            modifier.setDown(true);
            for (int flags : List.of(0, com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT)) {
                var input = new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_J, 0, flags);
                var event = new net.neoforged.neoforge.client.event.ScreenEvent.KeyPressed.Pre(screen, input);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                if (!event.isCanceled() || ReloadCoordinator.current().generation() != ++before)
                    throw new AssertionError("shortcut did not reload exactly once");
            }
            if (!client.getLanguageManager().getSelected().equals("en_us"))
                throw new AssertionError("previous language not restored");
        } finally {
            modifier.setDown(down);
        }
        LanguageReload.LOGGER.info("SHORTCUT_PASS");
        LanguageReload.LOGGER.info("SEARCH_SMOKE PASS");
        client.stop();
    }
}
