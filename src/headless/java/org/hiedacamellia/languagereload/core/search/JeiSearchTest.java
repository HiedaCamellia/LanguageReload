package org.hiedacamellia.languagereload.core.search;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IModIdHelper;
import mezz.jei.api.helpers.IColorHelper;
import mezz.jei.gui.search.ElementPrefixParser;
import mezz.jei.gui.search.ElementSearch;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.common.config.IIngredientFilterConfig;
import mezz.jei.common.util.Translator;
import mezz.jei.gui.ingredients.IListElementInfo;
import mezz.jei.gui.ingredients.ListElementInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.hiedacamellia.languagereload.core.compat.JeiRefresh;
import org.hiedacamellia.languagereload.core.config.ClientConfig;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.function.Function;

/** Real JEI name builder, with stand-ins for runtime services that need a world and GUI. */
public final class JeiSearchTest {
    private final ItemStack stack;
    private final IIngredientFilterConfig config;
    private final IIngredientManager manager;
    private final ITypedIngredient<?> typed;
    private final IModIdHelper mods;
    private boolean aliases = true;
    private List<String> names;
    private ElementPrefixParser parser;
    private ElementSearch search;
    private int refreshes;

    private static <T> T stub(Class<T> type, Function<Method, Object> result) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, args) -> switch (m.getName()) {
            case "toString" -> type.getName();
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == args[0];
            default -> result.apply(m);
        }));
    }

    private JeiSearchTest(ItemStack stack) {
        this.stack = stack;
        Translator.setLocaleSupplier(() -> Locale.ROOT);
        config = stub(IIngredientFilterConfig.class, m -> switch (m.getName()) {
            case "searchIngredientAliases" -> stub(m.getReturnType(), getter -> aliases);
            default -> {
                if (m.getReturnType().isEnum()) yield disabled(m.getReturnType());
                if (m.getName().endsWith("SearchMode")) {
                    yield stub(m.getReturnType(), getter -> disabled(modernMode()));
                }
                yield stub(m.getReturnType(), getter -> false);
            }
        });
        typed = stub(ITypedIngredient.class, m -> switch (m.getName()) {
            case "getIngredient" -> stack;
            case "getType" -> VanillaTypes.ITEM_STACK;
            default -> null;
        });
        var helper = stub(IIngredientHelper.class, m -> switch (m.getName()) {
            case "getUid", "getUniqueId" -> "minecraft:diamond";
            case "getDisplayName" -> stack.getHoverName().getString();
            case "getDisplayModId" -> "minecraft";
            case "getIdentifier" -> Identifier.withDefaultNamespace("diamond");
            default -> null;
        });
        mods = stub(IModIdHelper.class, m -> "Minecraft");
        manager = stub(IIngredientManager.class, m -> switch (m.getName()) {
            case "getIngredientHelper" -> helper;
            case "getIngredientAliases" -> aliases ? List.of("gem") : List.of();
            case "getAllIngredients" -> List.of(stack);
            case "refreshIngredientsAtRuntime" -> { rebuildSearchIndex(); yield null; }
            default -> null;
        });
    }

    private static Class<?> modernMode() {
        try {
            return Class.forName("mezz.jei.common.config.SearchMode");
        } catch (ClassNotFoundException failure) {
            throw new AssertionError(failure);
        }
    }

    private static Object disabled(Class<?> type) {
        return Arrays.stream(type.getEnumConstants()).filter(v -> v.toString().equals("DISABLED")).findFirst().orElseThrow();
    }

    private void rebuildSearchIndex() {
        var info = ListElementInfo.create(typed, manager, config, mods);
        names = List.copyOf(info.getNames());
        var colors = stub(IColorHelper.class, m -> List.of());
        parser = new ElementPrefixParser(manager, config, colors, mezz.jei.common.search.LuceneSearchStorageBuilder.FACTORY);
        search = new ElementSearch(parser, List.of(info), manager);
        refreshes++;
    }

    static void verify(ItemStack stack, LanguageManager languages, ResourceManager resources) {
        var test = new JeiSearchTest(stack);
        var plugin = new JeiRefresh();
        plugin.onRuntimeAvailable(stub(IJeiRuntime.class, m -> test.manager));
        ClientConfig.multilingualItemSearch = true;
        languages.setSelected("zh_cn");
        ClientConfig.fallbacks = new LinkedList<>(List.of("en_us"));
        languages.onResourceManagerReload(resources);
        test.check(1, "钻石", "diamond");
        ClientConfig.fallbacks = new LinkedList<>(List.of("es_es"));
        languages.onResourceManagerReload(resources);
        test.check(2, "钻石", "diamante");
        test.aliases = false;
        languages.onResourceManagerReload(resources);
        test.check(3, "钻石", null);
        plugin.onRuntimeUnavailable();
        languages.onResourceManagerReload(resources);
        test.check(3, "钻石", null);
        System.out.println("JEI_SEARCH_PASS 29");
    }

    private void check(int expected, String display, String alias) {
        var wanted = alias == null ? List.of(display) : List.of(display, "gem", alias);
        for (var query : List.of("diamond", "diamante", "gem")) {
            int count = search.getSearchResults(parser.parseToken(query).orElseThrow()).size();
            if (count != (wanted.contains(query) ? 1 : 0)) throw new AssertionError("JEI query " + query + " in " + wanted + " returned " + count);
        }
        if ((refreshes != expected || !wanted.equals(names)) || !display.equals(stack.getHoverName().getString()))
            throw new AssertionError("refreshes=" + refreshes + ", names=" + names + ", expected=" + wanted);
    }
}
