package org.hiedacamellia.languagereload.core.search;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.*;
import java.util.regex.Pattern;

public final class MultilingualSearchService {
    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?[s%]");

    private MultilingualSearchService() {}

    public static List<Component> extend(List<Component> lines, TranslationSnapshot snapshot) {
        if (snapshot.translations().isEmpty()) return lines;
        var aliases = aliases(lines, snapshot);
        if (aliases.isEmpty()) return lines;
        var result = new ArrayList<>(lines);
        aliases.forEach(text -> result.add(Component.literal(text)));
        return result;
    }

    public static Set<String> aliases(List<Component> lines, TranslationSnapshot snapshot) {
        var aliases = new LinkedHashSet<String>();
        for (var table : snapshot.translations().values()) {
            for (var line : lines) {
                var text = render(line, table);
                if (!text.isBlank() && !text.equals(line.getString())) aliases.add(text);
            }
        }
        return aliases;
    }

    private static String render(Component component, Map<String, String> table) {
        var text = new StringBuilder();
        if (component.getContents() instanceof TranslatableContents translation) {
            var template = table.getOrDefault(translation.getKey(), "");
            var args = translation.getArgs();
            var matcher = FORMAT.matcher(template);
            int next = 0;
            while (matcher.find()) {
                String replacement = "%";
                if (matcher.group().endsWith("s")) {
                    int index;
                    try {
                        index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
                    } catch (NumberFormatException invalid) {
                        return "";
                    }
                    if (index < 0 || index >= args.length) return "";
                    replacement = args[index] instanceof Component nested ? render(nested, table) : String.valueOf(args[index]);
                }
                matcher.appendReplacement(text, java.util.regex.Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(text);
        } else if (component.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents literal) {
            text.append(literal.text());
        }
        for (var sibling : component.getSiblings()) text.append(render(sibling, table));
        return text.toString();
    }
}
