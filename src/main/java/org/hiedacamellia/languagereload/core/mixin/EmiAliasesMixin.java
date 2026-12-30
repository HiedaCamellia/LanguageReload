package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.emi.emi.data.EmiAlias;
import dev.emi.emi.registry.EmiStackList;
import net.minecraft.network.chat.Component;
import org.hiedacamellia.languagereload.core.search.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.*;

@Pseudo
@Mixin(targets = "dev.emi.emi.search.EmiSearch", remap = false)
abstract class EmiAliasesMixin {
    // addAlias has no inverse. Give this bake a private view of the registry.
    @ModifyExpressionValue(method = "bake", require = 0, at = @At(value = "FIELD",
        target = "Ldev/emi/emi/registry/EmiStackList;registryAliases:Ljava/util/List;"))
    private static List<EmiAlias.Baked> languageReload$aliases(List<EmiAlias.Baked> originals) {
        var snapshot = ReloadCoordinator.current();
        if (snapshot.translations().isEmpty()) return originals;
        var result = new ArrayList<>(originals);
        for (var stack : EmiStackList.stacks) {
            try {
                var names = MultilingualSearchService.aliases(List.of(stack.getName()), snapshot);
                if (!names.isEmpty()) result.add(new EmiAlias.Baked(List.of(stack),
                    names.stream().<Component>map(Component::literal).toList()));
            } catch (RuntimeException ignored) {
                // A third-party stack may have no usable name outside its own screen.
            }
        }
        return result;
    }
}
