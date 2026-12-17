package com.freecamrec.hud;

import com.freecamrec.camera.FreecamController;
import com.freecamrec.recording.PathRecorder;
import com.freecamrec.recording.VideoRecorder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;

public class FreecamHud {
    private static final int BG_COLOR = 0xAA101218;
    private static final int BORDER_COLOR = 0xFF3A86FF;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_REC = 0xFFFF4D4D;
    private static final int TEXT_PLAY = 0xFF4ADE80;

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        FreecamController cam = FreecamController.getInstance();
        PathRecorder path = PathRecorder.getInstance();
        VideoRecorder video = VideoRecorder.getInstance();

        if (!cam.isShowHudOverlay()) return;
        if (!cam.isActive() && !video.isRecording() && !path.isRecording() && !path.isPlaying()) {
            return;
        }

        List<HudLine> lines = new ArrayList<>();
        if (cam.isActive()) {
            lines.add(new HudLine(
                String.format("FREECAM  [%.1f, %.1f, %.1f]  Speed: %.2fx",
                    cam.getX(), cam.getY(), cam.getZ(), cam.getSpeed()),
                TEXT_WHITE
            ));
        }

        if (video.isRecording()) {
            boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
            String dot = blink ? "● " : "○ ";
            double sec = video.getElapsedMs() / 1000.0;
            lines.add(new HudLine(
                String.format("%sREC VIDEO  %.1fs  (%d frames @ %d FPS)",
                    dot, sec, video.getFrameCount(), video.getTargetFps()),
                TEXT_REC
            ));
        }

        if (path.isRecording()) {
            lines.add(new HudLine(
                "● REC PATH  (" + path.getKeyframeCount() + " keyframes)",
                TEXT_REC
            ));
        } else if (path.isPlaying()) {
            int pct = (int) Math.round(path.getPlaybackProgress() * 100.0);
            lines.add(new HudLine(
                "▶ PLAYING PATH  (" + pct + "%)",
                TEXT_PLAY
            ));
        }

        int padding = 6;
        int lineHeight = 11;
        int maxWidth = 0;
        for (HudLine line : lines) {
            maxWidth = Math.max(maxWidth, client.textRenderer.getWidth(line.text));
        }

        int x = 8;
        int y = 8;
        int boxW = maxWidth + padding * 2;
        int boxH = lines.size() * lineHeight + padding * 2 - 2;

        context.fill(x, y, x + boxW, y + boxH, BG_COLOR);
        context.fill(x, y, x + 2, y + boxH, BORDER_COLOR);

        int textY = y + padding;
        for (HudLine line : lines) {
            context.drawTextWithShadow(client.textRenderer, line.text, x + padding + 2, textY, line.color);
            textY += lineHeight;
        }
    }

    private record HudLine(String text, int color) {}
}
