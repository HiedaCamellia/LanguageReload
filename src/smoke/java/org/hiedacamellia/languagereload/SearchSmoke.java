package org.hiedacamellia.languagereload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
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
    private static boolean started;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (started || client.getOverlay() != null || client.screen == null) return;
        started = true;
        var trees = new SessionSearchTrees();
        var diamond = new ItemStack(Items.DIAMOND);
        var registries = new RegistryAccess.ImmutableRegistryAccess(List.of(
                new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable()).freeze()));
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
        LanguageReload.LOGGER.info("SEARCH_SMOKE PASS");
        client.stop();
    }
}
