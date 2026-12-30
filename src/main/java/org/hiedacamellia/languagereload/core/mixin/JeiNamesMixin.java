package org.hiedacamellia.languagereload.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import org.hiedacamellia.languagereload.core.compat.JeiAliases;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

@Pseudo
@Mixin(targets = "mezz.jei.gui.ingredients.ListElementInfo", remap = false)
abstract class JeiNamesMixin {
    @org.spongepowered.asm.mixin.Unique
    private static final String ALIASES = "Lmezz/jei/api/runtime/IIngredientManager;getIngredientAliases(Lmezz/jei/api/ingredients/ITypedIngredient;)Ljava/util/Collection;";

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = ALIASES), require = 0)
    private Collection<String> legacyNames(IIngredientManager manager, ITypedIngredient<?> typed,
                                            Operation<Collection<String>> original) {
        return JeiAliases.merge(typed, original.call(manager, typed), true);
    }

    @WrapOperation(method = "createNames", at = @At(value = "INVOKE", target = ALIASES), require = 0)
    private Collection<String> names(IIngredientManager manager, ITypedIngredient<?> typed,
                                      Operation<Collection<String>> original) {
        return JeiAliases.merge(typed, original.call(manager, typed), false);
    }
}
