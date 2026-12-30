package org.hiedacamellia.languagereload.headless;

import net.minecraft.client.main.Main;
import org.hiedacamellia.languagereload.core.search.ClientSearchTest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Files;

@Mixin(Main.class)
public class MainMixin {
    @Inject(method = "main", remap = false, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderThread()V", shift = At.Shift.AFTER), cancellable = true)
    private static void verify(String[] args, CallbackInfo ci) throws Exception {
        ClientSearchTest.reloadAndSearch(Files.createTempDirectory(java.nio.file.Path.of("."), "packs"));
        System.out.println("HEADLESS_SEARCH_PASS");
        ci.cancel();
    }
}
