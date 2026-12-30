package org.hiedacamellia.languagereload.core.search;

import dev.emi.emi.api.stack.ItemEmiStack;
import dev.emi.emi.data.EmiAlias;
import dev.emi.emi.registry.EmiStackList;
import dev.emi.emi.search.EmiSearch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.List;

final class EmiSearchTest {
    private static void status(int value) {
        try {
            var field = dev.emi.emi.runtime.EmiReloadManager.class.getDeclaredField("status");
            field.setAccessible(true);
            field.setInt(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void tick() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.TickEvent.ClientTickEvent(net.minecraftforge.event.TickEvent.Phase.END));
    }

    static java.util.function.Consumer<String> fixture(ItemStack item) {
        var stack = new ItemEmiStack(item) {
            @Override public List<Component> getTooltipText() { return List.of(getName()); }
        };
        EmiStackList.stacks = List.of(stack);
        var foreign = new EmiAlias.Baked(List.of(stack), List.of(Component.literal("othergem")));
        EmiStackList.registryAliases = List.of(foreign);
        new org.hiedacamellia.languagereload.core.compat.EmiRefresh().register(null);
        return code -> {
            var previous = EmiSearch.aliases;
            status(1);
            tick();
            if (previous != EmiSearch.aliases) throw new AssertionError("concurrent bake");
            status(2);
            tick();
            if (previous == EmiSearch.aliases) throw new AssertionError("no refresh");
            var updated = EmiSearch.aliases;
            tick();
            if (updated != EmiSearch.aliases) throw new AssertionError("duplicate refresh");
            boolean spanish = code.equals("es_es");
            boolean arabic = code.equals("ar_sa");
            if (new EmiSearch.CompiledQuery("gemanueva").test(stack) != code.equals("pack"))
                throw new AssertionError("EMI pack refresh");
            if (EmiSearch.aliases.search("diamante").isEmpty() == spanish
                || new EmiSearch.CompiledQuery("diamante").test(stack) != spanish
                || new EmiSearch.CompiledQuery("ألماس").test(stack) != arabic
                || new EmiSearch.CompiledQuery("@diamante").test(stack)
                || !new EmiSearch.CompiledQuery("othergem").test(stack)
                || !EmiStackList.registryAliases.equals(List.of(foreign))
                || stack.getTooltipText().size() != 1) throw new AssertionError("EMI " + EmiSearch.aliases.search("diamante").size());
        };
    }
}
