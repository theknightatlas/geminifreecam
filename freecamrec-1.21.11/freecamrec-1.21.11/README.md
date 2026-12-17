# FreecamRec (Minecraft 1.21.11 Fabric)

Client-side Freecam mod with cinematic Catmull-Rom spline camera path recording/playback and asynchronous frame / FFmpeg MP4 video capture for Minecraft 1.21.11.

## Default Keybindings
- **F4**: Toggle Freecam
- **WASD / Space / Shift / Ctrl**: Move camera (Ctrl = 2.5x speed boost)
- **Mouse Scroll**: Adjust flight speed (0.05x - 10.0x)
- **F8**: Start / Stop video recording (auto-encodes `.mp4` if `ffmpeg` is on `PATH`)
- **R**: Start / Stop live camera path recording
- **K**: Add a manual spline keyframe
- **P**: Play / Stop recorded camera path

## Client Commands
- `/freecam toggle`
- `/freecam speed <0.05..10.0>`
- `/freecam hud <true|false>`
- `/freecam record start [fps]` / `/freecam record stop`
- `/freecam path start|stop|play|keyframe|clear|list`
- `/freecam path save <name>` / `/freecam path load <name>`

## Building
1. Ensure **Java 21** and **Gradle 9.2+** (or a Fabric Gradle Wrapper) are installed.
2. Run `gradle build` (or `./gradlew build`).
3. Copy `build/libs/freecamrec-1.0.0+mc1.21.11.jar` and **Fabric API 0.141.4+1.21.11** into `.minecraft/mods/`.
