package com.freecamrec.mixin;

import com.freecamrec.camera.FreecamController;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void freecamrec$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (FreecamController.getInstance().isActive() && client.currentScreen == null && vertical != 0.0) {
            FreecamController.getInstance().adjustSpeed(vertical);
            ci.cancel();
        }
    }
}
