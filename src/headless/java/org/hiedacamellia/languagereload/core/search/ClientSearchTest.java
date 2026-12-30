package org.hiedacamellia.languagereload.core.search;

import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.client.searchtree.FullTextSearchTree;
import net.minecraft.client.searchtree.SearchRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.loading.LoadingModList;
import org.hiedacamellia.languagereload.core.config.ClientConfig;
import org.hiedacamellia.languagereload.core.event.*;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class ClientSearchTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static PackResources pack(Path root, String english) throws Exception {
        var folder = Files.createDirectories(root.resolve("assets/minecraft/lang"));
        Files.writeString(root.resolve("pack.mcmeta"), """
                {"language":{"zh_cn":{"name":"Chinese","region":"CN","bidirectional":false},
                             "es_es":{"name":"Spanish","region":"ES","bidirectional":false},
                             "ar_sa":{"name":"Arabic","region":"SA","bidirectional":true}}}
                """);
        Files.writeString(folder.resolve("en_us.json"), "{\"item.minecraft.diamond\":\"" + english + "\"}");
        Files.writeString(folder.resolve("zh_cn.json"), "{\"item.minecraft.diamond\":\"钻石\"}");
        Files.writeString(folder.resolve("es_es.json"), "{\"item.minecraft.diamond\":\"Diamante\"}");
        Files.writeString(folder.resolve("ar_sa.json"), "{\"item.minecraft.diamond\":\"ألماس\"}");
        return new PathPackResources(root.getFileName().toString(), root, false);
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

    public static void reloadAndSearch(Path root) throws Exception {
        try {
            checkLanguageConfig();
        } catch (RuntimeException | AssertionError failure) {
            failure.printStackTrace();
            throw failure;
        }
        var events = new ArrayList<String>();
        var thread = Thread.currentThread();
        long generation = ReloadCoordinator.current().generation();
        MinecraftForge.EVENT_BUS.start();
        MinecraftForge.EVENT_BUS.addListener((LanguageChangingEvent e) -> events.add("begin"));
        MinecraftForge.EVENT_BUS.addListener((LanguageSearchIndexInvalidatedEvent e) -> events.add("index"));
        MinecraftForge.EVENT_BUS.addListener((LanguageReloadedEvent e) -> {
            check(Thread.currentThread() == thread && e.snapshot() == ReloadCoordinator.current(), "thread or snapshot");
            events.add("done" + e.snapshot().generation());
        });
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES,
                List.of(pack(root.resolve("base"), "Obsolete"), pack(root.resolve("top"), "Diamond")))) {
            var manager = new LanguageManager("zh_cn");
            ClientConfig.multilingualItemSearch = true;
            ClientConfig.fallbacks = new LinkedList<>(List.of("en_us"));
            manager.reload(new PreparableReloadListener.PreparationBarrier() {
                public <T> CompletableFuture<T> wait(T value) { return CompletableFuture.completedFuture(value); }
            }, resources, InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, Runnable::run, Runnable::run).join();

            var diamond = new ItemStack(Items.DIAMOND);
            var recipe = new ShapelessRecipe(new ResourceLocation("test", "output"), "", CraftingBookCategory.MISC,
                    diamond, NonNullList.create());
            var collection = new RecipeCollection(RegistryAccess.EMPTY, List.of(recipe));
            var trees = new SearchRegistry();
            trees.register(SearchRegistry.CREATIVE_NAMES, items -> new FullTextSearchTree<>(
                    item -> Stream.of(item.getHoverName().getString()), item -> Stream.empty(), items));
            trees.register(SearchRegistry.RECIPE_COLLECTIONS, recipes -> new FullTextSearchTree<>(
                    group -> Stream.of(diamond.getHoverName().getString()), group -> Stream.empty(), recipes));
            trees.populate(SearchRegistry.CREATIVE_NAMES, List.of(diamond));
            trees.populate(SearchRegistry.RECIPE_COLLECTIONS, List.of(collection));
            trees.onResourceManagerReload(resources);
            check(diamond.getHoverName().getString().equals("钻石"), "display");
            check(trees.getTree(SearchRegistry.CREATIVE_NAMES).search("diamond").equals(List.of(diamond)), "English");
            check(trees.getTree(SearchRegistry.RECIPE_COLLECTIONS).search("diamond").equals(List.of(collection)), "recipe");
            check(trees.getTree(SearchRegistry.CREATIVE_NAMES).search("obsolete").isEmpty(), "pack priority");

            manager.setSelected("en_us");
            ClientConfig.fallbacks = new LinkedList<>(List.of("es_es"));
            manager.onResourceManagerReload(resources);
            trees.onResourceManagerReload(resources);
            check(diamond.getHoverName().getString().equals("Diamond"), "English display");
            check(trees.getTree(SearchRegistry.CREATIVE_NAMES).search("diamante").equals(List.of(diamond)), "Spanish");
            check(trees.getTree(SearchRegistry.RECIPE_COLLECTIONS).search("钻石").isEmpty(), "stale recipe");
            manager.setSelected("ar_sa");
            ClientConfig.multilingualItemSearch = false;
            manager.onResourceManagerReload(resources);
            trees.onResourceManagerReload(resources);
            check(Language.getInstance().isDefaultRightToLeft(), "RTL");
            check(trees.getTree(SearchRegistry.CREATIVE_NAMES).search("diamante").isEmpty(), "disabled");
            check(events.equals(List.of("begin", "index", "done" + (generation + 1),
                    "begin", "index", "done" + (generation + 2),
                    "begin", "index", "done" + (generation + 3))), events.toString());
            System.out.println("FORGE_EVENTS_AND_SEARCH_PASS");
            if (LoadingModList.get().getModFileById("jei") != null) {
                JeiSearchTest.verify(diamond, manager, resources);
            } else check(!Boolean.getBoolean("languagereload.expectJei"), "missing JEI");
            for (String mod : List.of("Emi", "Rei")) {
                if (!Boolean.getBoolean("languagereload.expect" + mod)) continue;
                String id = mod.equals("Emi") ? "emi" : "roughlyenoughitems";
                if (LoadingModList.get().getModFileById(id) == null) throw new AssertionError(id);
                manager.setSelected("zh_cn");
                var verify = mod.equals("Emi") ? EmiSearchTest.fixture(diamond) : ReiSearchTest.fixture(diamond);
                var spanish = root.resolve("top/assets/minecraft/lang/es_es.json");
                for (String code : List.of("es_es", "pack", "ar_sa", "es_es", "off")) {
                    boolean pack = code.equals("pack");
                    String name = pack ? "GemaNueva" : "Diamante";
                    Files.writeString(spanish, "{\"item.minecraft.diamond\":\"" + name + "\"}");
                    ClientConfig.multilingualItemSearch = !code.equals("off");
                    ClientConfig.fallbacks = new LinkedList<>(List.of(code.equals("ar_sa") ? code : "es_es"));
                    manager.onResourceManagerReload(resources);
                    check(diamond.getHoverName().getString().equals("钻石"), "display");
                    verify.accept(code);
                }
                System.out.println(mod + "_SEARCH_PASS");
            }
        }
    }
}
