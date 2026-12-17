package com.freecamrec.mixin;

import com.freecamrec.camera.FreecamController;
import com.freecamrec.recording.PathRecorder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;

    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void freecamrec$onUpdate(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress, CallbackInfo ci) {
        FreecamController cam = FreecamController.getInstance();
        if (!cam.isActive()) return;

        PathRecorder path = PathRecorder.getInstance();
        if (path.isPlaying()) {
            path.updatePlayback(MinecraftClient.getInstance(), cam);
            this.setPos(cam.getX(), cam.getY(), cam.getZ());
            this.setRotation(cam.getYaw(), cam.getPitch());
        } else {
            this.setPos(
                cam.getInterpolatedX(tickProgress),
                cam.getInterpolatedY(tickProgress),
                cam.getInterpolatedZ(tickProgress)
            );
            this.setRotation(
                cam.getInterpolatedYaw(tickProgress),
                cam.getInterpolatedPitch(tickProgress)
            );
        }

        // Render the player model while the camera is detached
        this.thirdPerson = true;
    }
}
