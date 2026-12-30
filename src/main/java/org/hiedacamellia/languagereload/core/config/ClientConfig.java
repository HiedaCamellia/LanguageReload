package org.hiedacamellia.languagereload.core.config;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;


public class ClientConfig {

    public static ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue MULTILINGUAL_ITEM_SEARCH = BUILDER
            .define("multilingualItemSearch", true);

    public static final ModConfigSpec.ConfigValue<List<String>> FALLBACKS = BUILDER
            .define("fallbacks", new ArrayList<String>(), ClientConfig::isLanguageList);

    public static final ModConfigSpec.ConfigValue<List<String>> PREVIOUS_FALLBACKS = BUILDER
            .define("previousFallbacks", new ArrayList<String>(), ClientConfig::isLanguageList);

    public static final ModConfigSpec.ConfigValue<String> LANGUAGE = BUILDER
            .define("language", "");

    public static final ModConfigSpec.ConfigValue<String> PREVIOUS_LANGUAGE = BUILDER
            .define("previousLanguage", "");

    // Config reloads can see both the UI's LinkedList and TOML's own list implementation.
    private static boolean isLanguageList(Object value) {
        return value instanceof List<?> list && list.stream().allMatch(String.class::isInstance);
    }
    public static boolean multilingualItemSearch = false;
    public static LinkedList<String> fallbacks = new LinkedList<>();
    public static LinkedList<String> previousFallbacks = new LinkedList<>();
    public static String language = "*";
    public static String previousLanguage = "*";

    @SubscribeEvent
    public static void onLoad(final ModConfigEvent event){
        if (event.getConfig().getSpec() == SPEC && !(event instanceof ModConfigEvent.Unloading)) load();
    }

    public static void load(){
        multilingualItemSearch = MULTILINGUAL_ITEM_SEARCH.get();
        fallbacks = new LinkedList<>(FALLBACKS.get());
        previousFallbacks = new LinkedList<>(PREVIOUS_FALLBACKS.get());
        language = LANGUAGE.get();
        previousLanguage = PREVIOUS_LANGUAGE.get();

    }

    public static ModConfigSpec SPEC = BUILDER.build();

}
