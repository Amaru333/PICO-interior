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

This Kotlin Android project uses the PICO Stage template for a room-scale walkthrough. It renders bundled measured room plans, full-size furniture, and a SpatialUI catalog panel. The layout workflow is planned in [MVP.md](MVP.md).

- `app/build.gradle.kts` sets the SDK dependencies and application ID.
- `app/src/main/AndroidManifest.xml` registers the launcher and configures the default Stage.
- `Main.kt` starts the Stage and wraps UI in `PicoTheme`. `HomeStage.kt` renders the catalog and switches between room plans. Use SpatialUI and `PicoTheme` for 2D controls.
- `RoomPlan.kt` reads dimensions in meters from `app/src/main/assets/rooms/`. `RoomScene.kt` owns the procedural geometry and shares rendering resources across room changes.
- Read [the performance budget](docs/performance/app-budget.md) before changing the scene or render workload. Revise it when the device target, concurrent workload, or runtime evidence changes.

On Windows, build from the repository root with `.\gradlew.bat :app:assembleDebug`. Start a PICO OS 6 emulator, install `app/build/outputs/apk/debug/app-debug.apk`, and launch `com.example.picointerior.p83c4a91e`. The expected first view is the living room and furniture catalog. Use the catalog's room button to open the compact plan and switch back. Run `.\gradlew.bat :app:connectedDebugAndroidTest` with the emulator online.
