package com.freecamrec.camera;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class FreecamController {
    private static final FreecamController INSTANCE = new FreecamController();

    private boolean active = false;
    private double x, y, z;
    private double prevX, prevY, prevZ;
    private float yaw, pitch;
    private float prevYaw, prevPitch;
    private double speed = 0.6;
    private boolean showHudOverlay = true;
    private int freecamRenderDistance = 32;
    private Integer savedRenderDistance = null;

    private FreecamController() {}

    public static FreecamController getInstance() {
        return INSTANCE;
    }

    public boolean isActive() {
        return active;
    }

    public void toggle(MinecraftClient client) {
        if (active) {
            disable();
            sendActionBar(client, "§eFreecam OFF");
        } else {
            enable(client);
            sendActionBar(client, "§aFreecam ON §7(Scroll to change speed)");
        }
    }

    public void enable(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        Vec3d eyePos = player.getEyePos();
        this.x = this.prevX = eyePos.x;
        this.y = this.prevY = eyePos.y;
        this.z = this.prevZ = eyePos.z;
        this.yaw = this.prevYaw = player.getYaw();
        this.pitch = this.prevPitch = player.getPitch();

        if (!this.active && client.options != null) {
            this.savedRenderDistance = client.options.getViewDistance().getValue();
            applyRenderDistance(client, this.freecamRenderDistance);
        }

        this.active = true;
    }

    public void disable() {
        if (this.active && this.savedRenderDistance != null) {
            MinecraftClient client = MinecraftClient.getInstance();
            applyRenderDistance(client, this.savedRenderDistance);
            this.savedRenderDistance = null;
        }
        this.active = false;
    }

    public int getFreecamRenderDistance() {
        return freecamRenderDistance;
    }

    public void setFreecamRenderDistance(int chunks) {
        this.freecamRenderDistance = MathHelper.clamp(chunks, 2, 32);
        if (this.active) {
            applyRenderDistance(MinecraftClient.getInstance(), this.freecamRenderDistance);
        }
    }

    private void applyRenderDistance(MinecraftClient client, int chunks) {
        if (client == null || client.options == null) return;
        client.options.getViewDistance().setValue(chunks);
        client.options.sendClientSettings();
        if (client.worldRenderer != null) {
            client.worldRenderer.scheduleTerrainUpdate();
        }
    }

    public void setPose(double x, double y, double z, float yaw, float pitch) {
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevZ = this.z;
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;

        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
    }

    public void teleportPose(double x, double y, double z, float yaw, float pitch) {
        this.x = this.prevX = x;
        this.y = this.prevY = y;
        this.z = this.prevZ = z;
        this.yaw = this.prevYaw = yaw;
        this.pitch = this.prevPitch = MathHelper.clamp(pitch, -90.0f, 90.0f);
    }

    public void changeLookDirection(double cursorDeltaX, double cursorDeltaY) {
        float yawDelta = (float) (cursorDeltaX * 0.15);
        float pitchDelta = (float) (cursorDeltaY * 0.15);
        this.yaw += yawDelta;
        this.pitch = MathHelper.clamp(this.pitch + pitchDelta, -90.0f, 90.0f);
    }

    public void adjustSpeed(double scrollDelta) {
        double factor = scrollDelta > 0 ? 1.15 : (1.0 / 1.15);
        this.speed = MathHelper.clamp(this.speed * factor, 0.05, 10.0);
    }

    public void setSpeed(double speed) {
        this.speed = MathHelper.clamp(speed, 0.05, 10.0);
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isShowHudOverlay() {
        return showHudOverlay;
    }

    public void setShowHudOverlay(boolean showHudOverlay) {
        this.showHudOverlay = showHudOverlay;
    }

    public void tick(MinecraftClient client) {
        if (!active || client.player == null) return;

        // If camera path playback is driving the camera, skip manual WASD movement
        if (com.freecamrec.recording.PathRecorder.getInstance().isPlaying()) {
            return;
        }

        this.prevX = this.x;
        this.prevY = this.y;
        this.prevZ = this.z;
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;

        if (client.currentScreen != null) {
            return;
        }

        double forward = 0;
        double strafe = 0;
        double vertical = 0;

        if (client.options.forwardKey.isPressed()) forward += 1.0;
        if (client.options.backKey.isPressed()) forward -= 1.0;
        if (client.options.rightKey.isPressed()) strafe += 1.0;
        if (client.options.leftKey.isPressed()) strafe -= 1.0;
        if (client.options.jumpKey.isPressed()) vertical += 1.0;
        if (client.options.sneakKey.isPressed()) vertical -= 1.0;

        double currentSpeed = this.speed * (client.options.sprintKey.isPressed() ? 2.5 : 1.0);

        float yawRad = (float) Math.toRadians(this.yaw);
        float pitchRad = (float) Math.toRadians(this.pitch);

        // Full 3D look vector for forward movement
        double lookX = -Math.sin(yawRad) * Math.cos(pitchRad);
        double lookY = -Math.sin(pitchRad);
        double lookZ = Math.cos(yawRad) * Math.cos(pitchRad);

        // Horizontal right vector for strafing
        double rightX = -Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);

        double moveX = lookX * forward + rightX * strafe;
        double moveY = lookY * forward + vertical;
        double moveZ = lookZ * forward + rightZ * strafe;

        double len = Math.sqrt(moveX * moveX + moveY * moveY + moveZ * moveZ);
        if (len > 1e-6) {
            moveX = (moveX / len) * currentSpeed;
            moveY = (moveY / len) * currentSpeed;
            moveZ = (moveZ / len) * currentSpeed;
            this.x += moveX;
            this.y += moveY;
            this.z += moveZ;
        }
    }

    public double getInterpolatedX(float tickProgress) {
        return MathHelper.lerp(tickProgress, prevX, x);
    }

    public double getInterpolatedY(float tickProgress) {
        return MathHelper.lerp(tickProgress, prevY, y);
    }

    public double getInterpolatedZ(float tickProgress) {
        return MathHelper.lerp(tickProgress, prevZ, z);
    }

    public float getInterpolatedYaw(float tickProgress) {
        return MathHelper.lerpAngleDegrees(tickProgress, prevYaw, yaw);
    }

    public float getInterpolatedPitch(float tickProgress) {
        return MathHelper.lerp(tickProgress, prevPitch, pitch);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }

    private static void sendActionBar(MinecraftClient client, String message) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(message), true);
        }
    }
}
