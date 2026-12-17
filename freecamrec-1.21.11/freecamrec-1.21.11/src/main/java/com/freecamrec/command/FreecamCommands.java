package com.freecamrec.command;

import com.freecamrec.camera.FreecamController;
import com.freecamrec.recording.PathRecorder;
import com.freecamrec.recording.VideoRecorder;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class FreecamCommands {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("freecam")
                .then(literal("toggle").executes(ctx -> {
                    FreecamController.getInstance().toggle(MinecraftClient.getInstance());
                    return 1;
                }))
                .then(literal("speed")
                    .then(argument("value", DoubleArgumentType.doubleArg(0.05, 10.0)).executes(ctx -> {
                        double val = DoubleArgumentType.getDouble(ctx, "value");
                        FreecamController.getInstance().setSpeed(val);
                        ctx.getSource().sendFeedback(Text.literal("§aFreecam speed set to §f" + val));
                        return 1;
                    }))
                )
                .then(literal("hud")
                    .then(argument("visible", BoolArgumentType.bool()).executes(ctx -> {
                        boolean visible = BoolArgumentType.getBool(ctx, "visible");
                        FreecamController.getInstance().setShowHudOverlay(visible);
                        ctx.getSource().sendFeedback(Text.literal("§aFreecam HUD overlay: §f" + visible));
                        return 1;
                    }))
                )
                .then(literal("record")
                    .then(literal("start")
                        .executes(ctx -> {
                            VideoRecorder.getInstance().startRecording(MinecraftClient.getInstance(), 30);
                            return 1;
                        })
                        .then(argument("fps", IntegerArgumentType.integer(5, 60)).executes(ctx -> {
                            int fps = IntegerArgumentType.getInteger(ctx, "fps");
                            VideoRecorder.getInstance().startRecording(MinecraftClient.getInstance(), fps);
                            return 1;
                        }))
                    )
                    .then(literal("stop").executes(ctx -> {
                        VideoRecorder.getInstance().stopRecording(MinecraftClient.getInstance());
                        return 1;
                    }))
                )
                .then(literal("path")
                    .then(literal("start").executes(ctx -> {
                        PathRecorder.getInstance().startRecording(MinecraftClient.getInstance());
                        return 1;
                    }))
                    .then(literal("stop").executes(ctx -> {
                        PathRecorder.getInstance().stopRecording(MinecraftClient.getInstance());
                        return 1;
                    }))
                    .then(literal("play").executes(ctx -> {
                        PathRecorder.getInstance().startPlayback(MinecraftClient.getInstance());
                        return 1;
                    }))
                    .then(literal("keyframe").executes(ctx -> {
                        PathRecorder.getInstance().addManualKeyframe(MinecraftClient.getInstance());
                        return 1;
                    }))
                    .then(literal("clear").executes(ctx -> {
                        PathRecorder.getInstance().clear(MinecraftClient.getInstance());
                        return 1;
                    }))
                    .then(literal("save")
                        .then(argument("name", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            PathRecorder.getInstance().savePath(MinecraftClient.getInstance(), name);
                            return 1;
                        }))
                    )
                    .then(literal("load")
                        .then(argument("name", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            PathRecorder.getInstance().loadPath(MinecraftClient.getInstance(), name);
                            return 1;
                        }))
                    )
                    .then(literal("list").executes(ctx -> {
                        List<String> paths = PathRecorder.getInstance().listSavedPaths(MinecraftClient.getInstance());
                        if (paths.isEmpty()) {
                            ctx.getSource().sendFeedback(Text.literal("§7No saved camera paths."));
                        } else {
                            ctx.getSource().sendFeedback(Text.literal("§aSaved paths: §f" + String.join(", ", paths)));
                        }
                        return 1;
                    }))
                )
            );
        });
    }
}
