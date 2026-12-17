package com.freecamrec.recording;

import com.freecamrec.FreecamRecMod;
import com.freecamrec.camera.FreecamController;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class PathRecorder {
    private static final PathRecorder INSTANCE = new PathRecorder();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type KEYFRAME_LIST_TYPE = new TypeToken<List<CameraKeyframe>>() {}.getType();

    private final List<CameraKeyframe> keyframes = new ArrayList<>();
    private boolean recording = false;
    private boolean playing = false;
    private long recordStartMs = 0L;
    private long playbackStartMs = 0L;
    private long manualIntervalMs = 2000L;

    private PathRecorder() {}

    public static PathRecorder getInstance() {
        return INSTANCE;
    }

    public boolean isRecording() { return recording; }
    public boolean isPlaying() { return playing; }
    public int getKeyframeCount() { return keyframes.size(); }

    public void toggleRecording(MinecraftClient client) {
        if (recording) {
            stopRecording(client);
        } else {
            startRecording(client);
        }
    }

    public void startRecording(MinecraftClient client) {
        playing = false;
        keyframes.clear();
        FreecamController cam = FreecamController.getInstance();
        if (!cam.isActive()) {
            cam.enable(client);
        }
        recording = true;
        recordStartMs = System.currentTimeMillis();
        captureKeyframe(cam, 0L);
        notify(client, "§c● Path recording started");
    }

    public void stopRecording(MinecraftClient client) {
        if (!recording) return;
        recording = false;
        notify(client, "§e■ Path recording stopped §7(" + keyframes.size() + " frames)");
    }

    public void addManualKeyframe(MinecraftClient client) {
        if (recording || playing) return;
        FreecamController cam = FreecamController.getInstance();
        if (!cam.isActive()) {
            cam.enable(client);
        }
        long timestamp = keyframes.isEmpty() ? 0L : keyframes.getLast().timeMs + manualIntervalMs;
        captureKeyframe(cam, timestamp);
        notify(client, "§b+ Added keyframe #" + keyframes.size() + " §7(" + (timestamp / 1000.0) + "s)");
    }

    public void togglePlayback(MinecraftClient client) {
        if (playing) {
            stopPlayback(client);
        } else {
            startPlayback(client);
        }
    }

    public void startPlayback(MinecraftClient client) {
        if (keyframes.size() < 2) {
            notify(client, "§cNeed at least 2 keyframes to play a path.");
            return;
        }
        recording = false;
        FreecamController cam = FreecamController.getInstance();
        if (!cam.isActive()) {
            cam.enable(client);
        }
        CameraKeyframe first = keyframes.getFirst();
        cam.teleportPose(first.x, first.y, first.z, first.yaw, first.pitch);
        playing = true;
        playbackStartMs = System.currentTimeMillis();
        notify(client, "§a▶ Playing camera path §7(" + String.format("%.1fs", getDurationMs() / 1000.0) + ")");
    }

    public void stopPlayback(MinecraftClient client) {
        if (!playing) return;
        playing = false;
        notify(client, "§e■ Playback stopped");
    }

    public void stopAll() {
        recording = false;
        playing = false;
    }

    public void clear(MinecraftClient client) {
        stopAll();
        keyframes.clear();
        notify(client, "§7Cleared camera path.");
    }

    public long getDurationMs() {
        if (keyframes.size() < 2) return 0L;
        return keyframes.getLast().timeMs;
    }

    public double getPlaybackProgress() {
        if (!playing || getDurationMs() <= 0) return 0.0;
        double elapsed = System.currentTimeMillis() - playbackStartMs;
        return MathHelper.clamp(elapsed / getDurationMs(), 0.0, 1.0);
    }

    public void tick(MinecraftClient client) {
        FreecamController cam = FreecamController.getInstance();
        if (!cam.isActive()) return;

        if (recording) {
            long elapsed = System.currentTimeMillis() - recordStartMs;
            captureKeyframe(cam, elapsed);
        } else if (playing) {
            updatePlayback(client, cam);
        }
    }

    /**
     * Called per render frame via CameraMixin for ultra-smooth spline playback.
     */
    public void updatePlayback(MinecraftClient client, FreecamController cam) {
        if (!playing || keyframes.size() < 2) return;

        long elapsed = System.currentTimeMillis() - playbackStartMs;
        long total = getDurationMs();
        if (elapsed >= total) {
            CameraKeyframe last = keyframes.getLast();
            cam.teleportPose(last.x, last.y, last.z, last.yaw, last.pitch);
            playing = false;
            notify(client, "§a✓ Camera path finished");
            return;
        }

        int i1 = 0;
        while (i1 < keyframes.size() - 2 && keyframes.get(i1 + 1).timeMs < elapsed) {
            i1++;
        }
        int i0 = Math.max(0, i1 - 1);
        int i2 = Math.min(keyframes.size() - 1, i1 + 1);
        int i3 = Math.min(keyframes.size() - 1, i1 + 2);

        CameraKeyframe k0 = keyframes.get(i0);
        CameraKeyframe k1 = keyframes.get(i1);
        CameraKeyframe k2 = keyframes.get(i2);
        CameraKeyframe k3 = keyframes.get(i3);

        long segDur = Math.max(1L, k2.timeMs - k1.timeMs);
        double t = MathHelper.clamp((elapsed - k1.timeMs) / (double) segDur, 0.0, 1.0);

        double x = catmullRom(k0.x, k1.x, k2.x, k3.x, t);
        double y = catmullRom(k0.y, k1.y, k2.y, k3.y, t);
        double z = catmullRom(k0.z, k1.z, k2.z, k3.z, t);
        float yaw = MathHelper.lerpAngleDegrees((float) t, k1.yaw, k2.yaw);
        float pitch = MathHelper.lerp((float) t, k1.pitch, k2.pitch);

        cam.teleportPose(x, y, z, yaw, pitch);
    }

    public boolean savePath(MinecraftClient client, String name) {
        if (keyframes.isEmpty()) {
            notify(client, "§cNo keyframes to save.");
            return false;
        }
        String safeName = name.replaceAll("[^a-zA-Z0-9_-]", "_");
        Path dir = getPathsDir(client);
        Path file = dir.resolve(safeName + ".json");
        try {
            Files.createDirectories(dir);
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(keyframes, writer);
            }
            notify(client, "§aSaved path to §f" + file.getFileName());
            return true;
        } catch (IOException e) {
            FreecamRecMod.LOGGER.error("Failed to save camera path", e);
            notify(client, "§cFailed to save path: " + e.getMessage());
            return false;
        }
    }

    public boolean loadPath(MinecraftClient client, String name) {
        String safeName = name.replaceAll("[^a-zA-Z0-9_-]", "_");
        Path file = getPathsDir(client).resolve(safeName + ".json");
        if (!Files.exists(file)) {
            notify(client, "§cPath not found: " + safeName);
            return false;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            List<CameraKeyframe> loaded = GSON.fromJson(reader, KEYFRAME_LIST_TYPE);
            if (loaded == null || loaded.isEmpty()) {
                notify(client, "§cPath file is empty.");
                return false;
            }
            stopAll();
            keyframes.clear();
            keyframes.addAll(loaded);
            notify(client, "§aLoaded path §f" + safeName + " §7(" + keyframes.size() + " frames)");
            return true;
        } catch (IOException e) {
            FreecamRecMod.LOGGER.error("Failed to load camera path", e);
            notify(client, "§cFailed to load path: " + e.getMessage());
            return false;
        }
    }

    public List<String> listSavedPaths(MinecraftClient client) {
        Path dir = getPathsDir(client);
        if (!Files.exists(dir)) return List.of();
        try (Stream<Path> stream = Files.list(dir)) {
            return stream
                .filter(p -> p.toString().endsWith(".json"))
                .map(p -> p.getFileName().toString().replaceFirst("\\.json$", ""))
                .sorted()
                .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private void captureKeyframe(FreecamController cam, long timeMs) {
        keyframes.add(new CameraKeyframe(
            cam.getX(), cam.getY(), cam.getZ(), cam.getYaw(), cam.getPitch(), timeMs
        ));
    }

    private static double catmullRom(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * (
            (2.0 * p1)
            + (-p0 + p2) * t
            + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2
            + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
        );
    }

    private static Path getPathsDir(MinecraftClient client) {
        return client.runDirectory.toPath().resolve("freecamrec").resolve("paths");
    }

    private static void notify(MinecraftClient client, String msg) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(msg), false);
        }
    }
}
