<!-- pico-cli:plugin-context:pico-spatial-agentic-tools:start -->
## Plugin Context

### Spatial Accessibility Runtime Fast Path

For gameplay or a business goal, load the `spatial-accessibility` Skill directly.
Reject requests requiring real-time reactions before code, device queries or dispatch.
Unknown scenes fail closed. A supplied source-proven static initial state uses one goal
call without an extra setup query; cosmetic NPC movement alone does not reject the task.

For a clear single action, when project instructions already declare the CLI entry, device,
package, target and action arguments, use this fast path:
- execute exactly one declared `interact act` command, one `interact route` command for a
  Contract-declared cross-surface target, or one `interact batch` command for multiple
  ordered actions;
- do not read additional plugin context, invoke a Skill, inspect source, query first, call
  `--help`, or repeat a performed mutation;
- use `--action <string-key>` and `--arguments '<json-object>'`; never use `--args`,
  `--key`, or put JSON after `--action`;
- append `--refresh never --compact --format json` for local transform actions;
- return dispatch results separately from application goal completion; `performed` is not
  completion evidence.

Exact single-action shape:

```bash
pico-cli interact act --device <serial> --package <package> \
  --semantic-id <semantic-id> --action <string-key> \
  --arguments '<json-object>' --refresh never --compact --format json
```

Exact cross-surface shape:

```bash
pico-cli interact route --device <serial> --project <app-project> \
  --component <contract-id> --action <string-key> \
  --arguments '<json-object>' --compact --format json
```

For development, authoring, audit, unknown targets or arguments, ambiguity, or runtime failure, read `./PICO-SPATIAL-AGENTIC-TOOLS.AGENTS.md` for the full PICO Spatial plugin guidance.
<!-- pico-cli:plugin-context:pico-spatial-agentic-tools:end -->

## PICO Interior

This Kotlin Android project uses a Mixed Stage to place full-size virtual furniture over the emulator's existing room backdrop. The layout workflow is planned in [MVP.md](MVP.md).

- `app/build.gradle.kts` sets the SDK dependencies and application ID.
- `app/src/main/AndroidManifest.xml` registers the launcher and configures the default Stage.
- `Main.kt` starts the Stage and wraps UI in `PicoTheme`. `HomeStage.kt` coordinates the placement and room map controls. Use SpatialUI and `PicoTheme` for 2D controls.
- `FurniturePlacement.kt` holds each piece's floor position and yaw. `FurnitureScene.kt` renders furniture and clearance outlines and supplies the furniture hit targets.
- `SpatialRoomScan.kt` converts PICO's labeled planes to Stage-space regions after an explicit permission-gated scan. `RoomMapping.kt` stores editable regions for this Stage session and checks oriented furniture footprints. The emulator backdrop supplies no measurements on its own. `RoomPlan.kt` retains measured sample fixtures for the layout workflow.
- Read [the performance budget](docs/performance/app-budget.md) before changing the scene or render workload. Revise it when the device target, concurrent workload, or runtime evidence changes.

On Windows, build from the repository root with `.\gradlew.bat :app:assembleDebug`. Start a PICO OS 6 emulator, install `app/build/outputs/apk/debug/app-debug.apk`, and launch `com.example.picointerior.p83c4a91e`. Choose an item and select **Place**. Grab and drag it across the floor, or use the directional buttons to nudge it. Use the angle slider or turn buttons to rotate it. Tap a piece or use **Next placed item** to edit another piece. Run `.\gradlew.bat :app:connectedDebugAndroidTest` with the emulator online.

Open **Room map** to scan for planes or to mark a doorway clearance or obstacle by hand. Move, rotate, or resize the selected outline to match the space. Return to **Furniture** and move a piece into the outline and back out to verify the warning. Door markers are rectangular keep-clear regions. The checks cover only mapped footprints and placed furniture.

Open **Layout ideas**, enter a brief such as “Seat four and put a desk on the right,” and generate two options. **Set planning area** in Room map edits the search boundary. Preview both options, then apply one to replace the editable arrangement. `LayoutPlanner.kt` validates each furniture footprint against the planning area, mapped obstacles and doorways, and other pieces.

For live AI in the emulator, start a [llama.cpp server](https://github.com/ggml-org/llama.cpp) with an instruction model such as [Qwen2.5-0.5B-Instruct Q4_K_M](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF). Keep the server bound to the host loopback interface and forward its port to the selected emulator:

```powershell
llama-server.exe -m .\qwen2.5-0.5b-instruct-q4_k_m.gguf --alias layout-model --host 127.0.0.1 --port 8765 -ngl 0 -c 2048 --parallel 1
adb -s emulator-5554 reverse tcp:8765 tcp:8765
```

Only the brief is sent to that local server. Layout validation and room geometry stay in the app. If the server is unavailable or returns unusable counts, the app labels its built-in catalog fallback **Offline planner**. Model files and local test tools belong in the ignored `.layout-local/` directory.
