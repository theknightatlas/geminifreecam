package com.freecamrec;

import com.freecamrec.camera.FreecamController;
import com.freecamrec.command.FreecamCommands;
import com.freecamrec.hud.FreecamHud;
import com.freecamrec.recording.PathRecorder;
import com.freecamrec.recording.VideoRecorder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FreecamRecMod implements ClientModInitializer {
    public static final String MOD_ID = "freecamrec";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static KeyBinding toggleFreecamKey;
    private static KeyBinding toggleVideoRecKey;
    private static KeyBinding togglePathRecKey;
    private static KeyBinding playPathKey;
    private static KeyBinding addKeyframeKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        toggleFreecamKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.freecamrec.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F4, category
        ));
        toggleVideoRecKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.freecamrec.record_video", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, category
        ));
        togglePathRecKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.freecamrec.record_path", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category
        ));
        playPathKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.freecamrec.play_path", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, category
        ));
        addKeyframeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.freecamrec.add_keyframe", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category
        ));

        FreecamCommands.register();

        // Status HUD overlay (inherits vanilla F1 hide behavior)
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.of(MOD_ID, "hud"),
            FreecamHud::render
        );

        // Frame capture hook (addLast runs every frame even when F1 hides HUD)
        HudElementRegistry.addLast(
            Identifier.of(MOD_ID, "frame_capture"),
            (context, tickCounter) -> VideoRecorder.getInstance().onFrameRendered()
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                return;
            }

            FreecamController cam = FreecamController.getInstance();
            PathRecorder path = PathRecorder.getInstance();
            VideoRecorder video = VideoRecorder.getInstance();

            while (toggleFreecamKey.wasPressed()) {
                cam.toggle(client);
            }
            while (toggleVideoRecKey.wasPressed()) {
                video.toggleRecording(client);
            }
            while (togglePathRecKey.wasPressed()) {
                path.toggleRecording(client);
            }
            while (playPathKey.wasPressed()) {
                path.togglePlayback(client);
            }
            while (addKeyframeKey.wasPressed()) {
                path.addManualKeyframe(client);
            }

            cam.tick(client);
            path.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            VideoRecorder.getInstance().stopRecording(client);
            PathRecorder.getInstance().stopAll();
            FreecamController.getInstance().disable();
        });

        LOGGER.info("FreecamRec initialized for Minecraft 1.21.11");
    }
}
