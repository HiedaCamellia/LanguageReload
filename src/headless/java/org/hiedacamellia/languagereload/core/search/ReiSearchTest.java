package org.hiedacamellia.languagereload.core.search;

import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.impl.client.search.argument.type.*;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Proxy;
import java.util.*;

final class ReiSearchTest {
    static java.util.function.Consumer<String> fixture(ItemStack item) {
        var entry = (EntryStack<?>) Proxy.newProxyInstance(EntryStack.class.getClassLoader(), new Class[]{EntryStack.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getValue" -> item;
                case "asFormattedText" -> item.getHoverName();
                default -> throw new UnsupportedOperationException(method.getName());
            });
        net.minecraft.data.models.blockstates.PropertyDispatch.QuadFunction<me.shedaniel.math.Point,
            net.minecraft.world.item.TooltipFlag, Boolean, net.minecraft.world.item.Item.TooltipContext,
            me.shedaniel.rei.api.client.gui.widgets.TooltipContext> provider =
            me.shedaniel.rei.impl.client.gui.widget.TooltipContextImpl::new;
        me.shedaniel.rei.impl.ClientInternals.attachInstance(provider, "tooltipContextProvider");
        var type = new TextArgumentType();
        if (!type.checkApplicable("-diamante", false).isInverted()
            || !ModArgumentType.INSTANCE.getPrefix().equals("@")
            || !new TagArgumentType().getPrefix().equals("$")) throw new AssertionError("grammar");
        return code -> {
            var values = new ArrayList<String>();
            var cached = type.cacheData(entry);
            var sink = new ArgumentType.ResultSink() {
                public boolean testString(String value) { values.add(value); return false; }
                public boolean testTrue() { throw new AssertionError(); }
            };
            new TagArgumentType().matches(new String[]{"gems"}, entry, null, sink);
            if (!values.equals(List.of("gems"))) throw new AssertionError("tag pollution");
            values.clear();
            type.matches(cached, entry, null, sink);
            if (values.contains("gemanueva") != code.equals("pack")) throw new AssertionError(values);
            if (!cached.equals("钻石") || !values.getFirst().equals(cached)
                || values.contains("diamante") != code.equals("es_es")
                || values.contains("ألماس") != code.equals("ar_sa")) throw new AssertionError(values);
        };
    }
}
