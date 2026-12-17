package com.freecamrec.recording;

import com.freecamrec.FreecamRecMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class VideoRecorder {
    private static final VideoRecorder INSTANCE = new VideoRecorder();
    private static final DateTimeFormatter SESSION_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private volatile boolean recording = false;
    private int targetFps = 30;
    private long startTimeMs = 0L;
    private long lastFrameCaptureNs = 0L;
    private Path sessionDir;
    private final AtomicInteger frameCounter = new AtomicInteger(0);
    private final AtomicInteger pendingWrites = new AtomicInteger(0);
    private ExecutorService writerPool;

    private VideoRecorder() {}

    public static VideoRecorder getInstance() {
        return INSTANCE;
    }

    public boolean isRecording() { return recording; }
    public int getFrameCount() { return frameCounter.get(); }
    public int getTargetFps() { return targetFps; }

    public long getElapsedMs() {
        return recording ? (System.currentTimeMillis() - startTimeMs) : 0L;
    }

    public void toggleRecording(MinecraftClient client) {
        if (recording) {
            stopRecording(client);
        } else {
            startRecording(client, targetFps);
        }
    }

    public void startRecording(MinecraftClient client, int fps) {
        if (recording) return;
        this.targetFps = Math.clamp(fps, 5, 60);

        String stamp = LocalDateTime.now().format(SESSION_FMT);
        this.sessionDir = client.runDirectory.toPath()
            .resolve("freecamrec")
            .resolve("recordings")
            .resolve("rec_" + stamp);

        try {
            Files.createDirectories(sessionDir);
        } catch (IOException e) {
            FreecamRecMod.LOGGER.error("Could not create recording directory", e);
            sendChat(client, "§cFailed to create recording folder: " + e.getMessage());
            return;
        }

        frameCounter.set(0);
        pendingWrites.set(0);
        writerPool = Executors.newFixedThreadPool(
            Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
            r -> {
                Thread t = new Thread(r, "FreecamRec-FrameWriter");
                t.setDaemon(true);
                return t;
            }
        );

        startTimeMs = System.currentTimeMillis();
        lastFrameCaptureNs = 0L;
        recording = true;
        sendChat(client, "§c● Recording started §7(" + targetFps + " FPS → " + sessionDir.getFileName() + ")");
    }

    public void onFrameRendered() {
        if (!recording) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.getFramebuffer() == null) return;

        long nowNs = System.nanoTime();
        long frameIntervalNs = 1_000_000_000L / targetFps;
        if (lastFrameCaptureNs != 0L && (nowNs - lastFrameCaptureNs) < frameIntervalNs) {
            return;
        }

        // Back-pressure guard to prevent memory exhaustion on slow disks
        if (pendingWrites.get() > 16) {
            return;
        }

        lastFrameCaptureNs = nowNs;
        int frameNum = frameCounter.incrementAndGet();
        Path outFile = sessionDir.resolve(String.format("frame_%06d.png", frameNum));
        pendingWrites.incrementAndGet();

        ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), 1, image -> {
            ExecutorService pool = this.writerPool;
            if (pool == null || pool.isShutdown()) {
                image.close();
                pendingWrites.decrementAndGet();
                return;
            }
            pool.submit(() -> {
                try (image) {
                    image.writeTo(outFile.toFile());
                } catch (IOException e) {
                    FreecamRecMod.LOGGER.error("Failed writing frame {}", frameNum, e);
                } finally {
                    pendingWrites.decrementAndGet();
                }
            });
        });
    }

    public void stopRecording(MinecraftClient client) {
        if (!recording) return;
        recording = false;

        Path finishedDir = this.sessionDir;
        int totalFrames = frameCounter.get();
        int fps = this.targetFps;
        ExecutorService pool = this.writerPool;
        this.writerPool = null;

        sendChat(client, "§e■ Finalizing " + totalFrames + " frames...");

        Thread finalizer = new Thread(() -> {
            if (pool != null) {
                pool.shutdown();
                try {
                    pool.awaitTermination(60, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            tryEncodeWithFfmpeg(client, finishedDir, fps, totalFrames);
        }, "FreecamRec-Finalizer");
        finalizer.setDaemon(true);
        finalizer.start();
    }

    private void tryEncodeWithFfmpeg(MinecraftClient client, Path dir, int fps, int totalFrames) {
        if (totalFrames <= 0) return;

        Path outputMp4 = dir.resolve("recording.mp4");
        ProcessBuilder pb = new ProcessBuilder(
            "ffmpeg", "-y",
            "-framerate", String.valueOf(fps),
            "-i", dir.resolve("frame_%06d.png").toString(),
            "-c:v", "libx264",
            "-pix_fmt", "yuv420p",
            "-crf", "18",
            outputMp4.toString()
        );
        pb.redirectErrorStream(true);

        try {
            Process proc = pb.start();
            int exitCode = proc.waitFor();
            if (exitCode == 0 && Files.exists(outputMp4)) {
                client.execute(() -> sendChat(client, "§a✓ MP4 saved: §f" + outputMp4));
            } else {
                notifyManualFfmpeg(client, dir, fps);
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            notifyManualFfmpeg(client, dir, fps);
        }
    }

    private void notifyManualFfmpeg(MinecraftClient client, Path dir, int fps) {
        String cmd = "ffmpeg -framerate " + fps + " -i \"" + dir.resolve("frame_%06d.png")
            + "\" -c:v libx264 -pix_fmt yuv420p \"" + dir.resolve("recording.mp4") + "\"";
        client.execute(() -> {
            sendChat(client, "§a✓ PNG sequence saved to: §f" + dir);
            sendChat(client, "§7(Install FFmpeg on PATH for auto-MP4, or run: " + cmd + ")");
        });
    }

    private static void sendChat(MinecraftClient client, String message) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(message), false);
        }
    }
}
