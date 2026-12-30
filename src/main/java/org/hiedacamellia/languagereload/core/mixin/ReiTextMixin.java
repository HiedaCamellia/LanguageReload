package org.hiedacamellia.languagereload.core.mixin;

import com.google.common.collect.MapMaker;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.impl.client.search.argument.type.ArgumentType;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import org.hiedacamellia.languagereload.core.search.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.*;
import java.util.concurrent.ConcurrentMap;

@Pseudo
@Mixin(targets = "me.shedaniel.rei.impl.client.search.argument.type.TextArgumentType", remap = false)
abstract class ReiTextMixin {
    @Unique private static final ConcurrentMap<EntryStack<?>, Map.Entry<Long, List<String>>> languageReload$names =
        new MapMaker().weakKeys().makeMap();

    // Only the text argument. REI retains the original cached value, input method and negation.
    @Inject(method = "matches(Ljava/lang/String;Lme/shedaniel/rei/api/common/entry/EntryStack;Lnet/minecraft/util/Unit;Lme/shedaniel/rei/impl/client/search/argument/type/ArgumentType$ResultSink;)V",
        at = @At("RETURN"), require = 0)
    private void languageReload$match(String name, EntryStack<?> entry, Unit filter, ArgumentType.ResultSink sink, CallbackInfo ci) {
        var snapshot = ReloadCoordinator.current();
        if (snapshot.translations().isEmpty() || !(entry.getValue() instanceof ItemStack item)) return;
        var cached = languageReload$names.get(entry);
        if (cached == null || cached.getKey() != snapshot.generation()) {
            var aliases = MultilingualSearchService.aliases(List.of(item.getHoverName()), snapshot);
            cached = Map.entry(snapshot.generation(), aliases.stream().map(s -> s.toLowerCase(Locale.ROOT)).toList());
            languageReload$names.put(entry, cached);
        }
        for (String alias : cached.getValue()) if (sink.testString(alias)) break;
    }
}
