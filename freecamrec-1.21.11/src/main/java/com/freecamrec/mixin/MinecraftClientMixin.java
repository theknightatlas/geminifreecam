package com.freecamrec.mixin;

import com.freecamrec.camera.FreecamController;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void freecamrec$onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        if (FreecamController.getInstance().isActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void freecamrec$onDoItemUse(CallbackInfo ci) {
        if (FreecamController.getInstance().isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void freecamrec$onHandleBlockBreaking(boolean breaking, CallbackInfo ci) {
        if (FreecamController.getInstance().isActive()) {
            ci.cancel();
        }
    }
}
