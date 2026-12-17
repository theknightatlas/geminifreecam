package com.freecamrec.mixin;

import com.freecamrec.camera.FreecamController;
import com.freecamrec.recording.PathRecorder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void freecamrec$onChangeLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        FreecamController cam = FreecamController.getInstance();
        if (cam.isActive() && (Object) this == client.player) {
            if (!PathRecorder.getInstance().isPlaying()) {
                cam.changeLookDirection(cursorDeltaX, cursorDeltaY);
            }
            ci.cancel();
        }
    }
}
