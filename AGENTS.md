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
