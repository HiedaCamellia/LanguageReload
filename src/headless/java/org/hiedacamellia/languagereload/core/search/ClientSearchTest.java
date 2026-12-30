package org.hiedacamellia.languagereload.core.search;

import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.*;
import net.neoforged.neoforge.client.RecipeBookManager;
import org.hiedacamellia.languagereload.core.config.ClientConfig;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;


public class ClientSearchTest {
    private static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(expected + " != " + actual);
    }

    private static void assertTrue(boolean value) {
        if (!value) throw new AssertionError();
    }

    private static PackResources pack(Path root, String name, String english) throws IOException {
        var folder = Files.createDirectories(root.resolve("assets/minecraft/lang"));
        Files.writeString(root.resolve("pack.mcmeta"), """
                {"language":{"zh_cn":{"name":"Chinese","region":"CN","bidirectional":false},
                             "es_es":{"name":"Spanish","region":"ES","bidirectional":false},
                             "ar_sa":{"name":"Arabic","region":"SA","bidirectional":true}}}
                """);
        Files.writeString(folder.resolve("en_us.json"), "{\"item.minecraft.diamond\":\"" + english + "\"}");
        Files.writeString(folder.resolve("zh_cn.json"), """
                {"item.minecraft.diamond":"钻石","test.rich":[{"text":"宝石","bold":true}]}
                """);
        Files.writeString(folder.resolve("es_es.json"), "{\"item.minecraft.diamond\":\"Diamante\"}");
        Files.writeString(folder.resolve("ar_sa.json"), "{\"item.minecraft.diamond\":\"ألماس\"}");
        return new PathPackResources(new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty()), root);
    }

    private static void checkLanguageConfig() {
        var config = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
        ClientConfig.SPEC.correct(config);
        for (var codes : java.util.List.of(java.util.List.of("en_us"),
                java.util.List.of("af_za", "zh_tw"), java.util.List.of("zh_tw", "en_us", "es_es"),
                java.util.List.<String>of())) {
            config.set("previousFallbacks", java.util.List.copyOf(codes));
            config.set("fallbacks", new java.util.LinkedList<>(codes));
            ClientConfig.SPEC.correct(config);
            if (!codes.equals(config.get("fallbacks")) || !codes.equals(config.get("previousFallbacks")))
                throw new AssertionError("Language order reset during validation: " + codes);
            var text = new com.electronwill.nightconfig.toml.TomlWriter().writeToString(config);
            var parsed = new com.electronwill.nightconfig.toml.TomlParser().parse(text);
            ClientConfig.SPEC.correct(parsed);
            if (!codes.equals(parsed.get("fallbacks")) || !codes.equals(parsed.get("previousFallbacks")))
                throw new AssertionError("Language order reset after TOML reload: " + codes);
        }
        System.out.println("LANGUAGE_CONFIG_ROUNDTRIP_PASS");
    }

    public static void reloadAndSearch(Path root) throws IOException {
        checkLanguageConfig();
        // Resolve non-rendered targets too, so stale accessors or injection points fail the run.
        for (var target : List.of(net.minecraft.client.KeyboardHandler.class, net.minecraft.client.Options.class,
                net.minecraft.client.gui.screens.options.LanguageSelectScreen.class,
                net.minecraft.client.gui.screens.options.LanguageSelectScreen.LanguageSelectionList.class,
                net.minecraft.client.gui.screens.advancements.AdvancementsScreen.class,
                net.minecraft.client.gui.screens.advancements.AdvancementTab.class,
                net.minecraft.client.gui.screens.advancements.AdvancementWidget.class,
                net.minecraft.client.gui.screens.inventory.BookViewScreen.class,
                net.minecraft.client.gui.screens.recipebook.RecipeBookComponent.class,
                net.minecraft.world.level.block.entity.SignText.class,
                net.minecraft.world.entity.Display.TextDisplay.class,
                net.minecraft.client.multiplayer.ClientChunkCache.class,
                net.minecraft.client.multiplayer.ClientChunkCache.Storage.class)) {
            target.getDeclaredMethods();
        }
        assertTrue(org.hiedacamellia.languagereload.core.access.LanguageShortcut.class
                .isAssignableFrom(net.minecraft.client.KeyboardHandler.class));
        System.out.println("MIXIN_TARGETS_PASS");
        // This test runs before ClientModLoader would start the game bus.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.start();
        var thread = Thread.currentThread();
        var events = new ArrayList<String>();
        long first = ReloadCoordinator.current().generation() + 1;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (org.hiedacamellia.languagereload.core.event.LanguageChangingEvent event) -> events.add("begin"));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (org.hiedacamellia.languagereload.core.event.LanguageSearchIndexInvalidatedEvent event) -> events.add("index"));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (org.hiedacamellia.languagereload.core.event.LanguageReloadedEvent event) -> {
                    assertTrue(thread == Thread.currentThread());
                    assertTrue(event.snapshot() == ReloadCoordinator.current());
                    events.add("done" + event.snapshot().generation());
                });
        var oldLanguage = Language.getInstance();
        var oldFallbacks = ClientConfig.fallbacks;
        var oldEnabled = ClientConfig.multilingualItemSearch;
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES,
                List.of(pack(root.resolve("base"), "base", "Obsolete"), pack(root.resolve("top"), "top", "Diamond")))) {
            var trees = new SessionSearchTrees();
            // 26.3 binds item defaults when registry data is available, after the pre-window hook.
            var lookup = net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
            Items.DIAMOND.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.builder()
                    .set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.minecraft.diamond"))
                    .build());
            var diamond = new ItemStack(Items.DIAMOND);
            diamond.set(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY,
                    net.minecraft.world.item.component.TooltipDisplay.DEFAULT.withHidden(
                            net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, true));
            var manager = new LanguageManager(null, "zh_cn", lang -> {
                events.add("vanilla");
                trees.rebuildAfterLanguageChange();
            });
            ClientConfig.multilingualItemSearch = true;
            ClientConfig.fallbacks = new LinkedList<>(List.of("en_us"));
            manager.reload(new PreparableReloadListener.SharedState(resources), Runnable::run,
                    new PreparableReloadListener.PreparationBarrier() {
                @Override public <T> java.util.concurrent.CompletableFuture<T> wait(T ready) {
                    return java.util.concurrent.CompletableFuture.completedFuture(ready);
                }
            }, Runnable::run).join();
            assertEquals("钻石", diamond.getHoverName().getString());
            assertTrue(Language.getInstance().getComponent("test.rich").getStyle().isBold());
            assertEquals("Diamond", ReloadCoordinator.current().translations().get("en_us").get("item.minecraft.diamond"));
            var fml = net.neoforged.fml.i18n.I18nManager.loadTranslations("en_us");
            assertTrue(!fml.isEmpty());
            assertTrue(ReloadCoordinator.current().translations().get("en_us").entrySet().containsAll(fml.entrySet()));
            System.out.println("FML_TRANSLATIONS_PASS " + fml.size());
            RecipeBookManager.init();
            var output = new SlotDisplay.ItemStackSlotDisplay(net.minecraft.world.item.ItemStackTemplate.fromStack(diamond));
            var recipe = new ShapelessCraftingRecipeDisplay(List.of(output), output, output);
            var entry = new RecipeDisplayEntry(new RecipeDisplayId(0), recipe, OptionalInt.empty(),
                    net.minecraft.world.item.crafting.RecipeBookCategories.CRAFTING_MISC, Optional.empty());
            var collection = new net.minecraft.client.gui.screens.recipebook.RecipeCollection(List.of(entry));
            java.util.function.Supplier<List<String>> recipeNames = () -> RecipeBookManager.getTooltipLines(collection,
                    net.minecraft.util.context.ContextMap.EMPTY, net.minecraft.world.item.Item.TooltipContext.EMPTY,
                    net.minecraft.world.item.TooltipFlag.Default.NORMAL).toList();
            assertTrue(recipeNames.get().containsAll(List.of("钻石", "Diamond")));
            trees.updateCreativeTooltips(lookup, List.of(diamond));
            assertEquals(List.of(diamond), trees.creativeNameSearch().search("diamond"));
            assertTrue(trees.creativeNameSearch().search("obsolete").isEmpty());
            manager.setSelected("en_us");
            ClientConfig.fallbacks = new LinkedList<>(List.of("es_es"));
            manager.onResourceManagerReload(resources);
            assertEquals("Diamond", diamond.getHoverName().getString());
            assertEquals(List.of(diamond), trees.creativeNameSearch().search("diamante"));
            assertTrue(trees.creativeNameSearch().search("钻石").isEmpty());
            assertTrue(recipeNames.get().contains("Diamante") && !recipeNames.get().contains("钻石"));
            manager.setSelected("ar_sa");
            ClientConfig.multilingualItemSearch = false;
            manager.onResourceManagerReload(resources);
            assertTrue(Language.getInstance().isDefaultRightToLeft());
            assertTrue(!recipeNames.get().contains("Diamante"));
            System.out.println("RECIPE_INDEX_PASS");
            assertTrue(trees.creativeNameSearch().search("diamante").isEmpty());
            assertEquals(List.of("begin", "index", "vanilla", "done" + first,
                    "begin", "index", "vanilla", "done" + (first + 1),
                    "begin", "index", "vanilla", "done" + (first + 2)), events);
            System.out.println("RELOAD_EVENTS_PASS");
            if (net.neoforged.fml.loading.FMLLoader.getCurrent().getLoadingModList().getModFileById("jei") != null) {
                JeiSearchTest.verify(diamond, manager, resources);
            } else if (Boolean.getBoolean("languagereload.expectJei")) {
                throw new AssertionError("JEI not loaded");
            }
            if (Boolean.getBoolean("languagereload.expectRei")) {
                String id = "roughlyenoughitems";
                if (net.neoforged.fml.loading.FMLLoader.getCurrent().getLoadingModList().getModFileById(id) == null) throw new AssertionError(id);
                manager.setSelected("zh_cn");
                var verify = ReiSearchTest.fixture(diamond);
                var spanish = root.resolve("top/assets/minecraft/lang/es_es.json");
                for (String code : List.of("es_es", "pack", "ar_sa", "es_es", "off")) {
                    boolean pack = code.equals("pack");
                    String name = pack ? "GemaNueva" : "Diamante";
                    Files.writeString(spanish, "{\"item.minecraft.diamond\":\"" + name + "\"}");
                    ClientConfig.multilingualItemSearch = !code.equals("off");
                    ClientConfig.fallbacks = new LinkedList<>(List.of(code.equals("ar_sa") ? code : "es_es"));
                    manager.onResourceManagerReload(resources);
                    assertEquals("钻石", diamond.getHoverName().getString());
                    verify.accept(code);
                }
                System.out.println("REI_SEARCH_PASS");
            }
        } finally {
            Language.inject(oldLanguage);
            ClientConfig.fallbacks = oldFallbacks;
            ClientConfig.multilingualItemSearch = oldEnabled;
            new ReloadCoordinator(List.of()).publish();
        }
    }
}
