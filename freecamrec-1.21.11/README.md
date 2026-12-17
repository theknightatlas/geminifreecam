# FreecamRec (Minecraft 1.21.11 Fabric)

Client-side Freecam mod with cinematic Catmull-Rom spline camera path recording/playback and asynchronous frame / FFmpeg MP4 video capture for Minecraft 1.21.11.

## Default Keybindings
All mod hotkeys can be rebound in-game under **Options -> Controls -> Key Binds -> FreecamRec**:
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

## Building with GitHub Actions (No Local Setup Needed)
1. Push the contents of `freecamrec-1.21.11/` (including the hidden `.github/` folder) to a GitHub repository.
2. Open the **Actions** tab and run **Build FreecamRec Mod** (it also runs automatically on push to `main`/`master`).
3. Download `freecamrec-1.21.11-jar` from the workflow's **Artifacts** section and place the `.jar` alongside **Fabric API 0.141.4+1.21.11** in `.minecraft/mods/`.

## Building Locally
1. Ensure **Java 21** and **Gradle 9.2+** are installed.
2. Run `gradle build`.
3. Copy `build/libs/freecamrec-1.0.0+mc1.21.11.jar` and **Fabric API 0.141.4+1.21.11** into `.minecraft/mods/`.
