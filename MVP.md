# AI interior design for PICO Space Pro

An interior designer loads a measured floor plan, gives the app a brief, and compares two furnished options at life size. The designer can move furniture and see what that does to the available clearance.

## Demo scope

- One rectangular living room, one floor, with a door and a window. Bundle a measured sample for instant launch. Support the same simple format as a local JSON import so a designer can load another measured room.
- A small catalog of correctly sized furniture, such as two sofas, a chair, a desk, and a table. Use simple, readable 3D models.
- One brief, editable in a spatial panel. Start with “Seat four people and put a desk by the window. Keep the entrance clear.”
- Two layout options generated from the brief. Switch between them from the same viewpoint. Move or rotate one item and see door and furniture conflicts update.
- Keep whole-house design, PDF and image recognition, room scanning, product links, and collaboration outside the MVP.

## How it works

**Room and furniture data.** Store measurements in meters. Each room has width, depth, and height. Each opening has a wall, an offset, and a width. A hinged door also has hinge and swing information. Each furniture item has a catalog ID, footprint, and height.

**AI suggestions.** Send the brief, room dimensions, openings, and catalog entries to a model through a small backend. Have it return two structured layouts with catalog IDs, floor positions, and quarter-turn rotations. Show the reason for each option, grounded in a measurable feature such as the desk's distance from the window. Keep model credentials on the backend and use synthetic room plans for the demo.

**Geometry checks in Kotlin.** Reject unknown items, malformed placements, out-of-room footprints, furniture overlap, and door-swing conflicts. Measure the clearance shown in the demo using the gap between relevant objects or walls. Check generated results before applying them and recheck on every change. If generation fails or the network is unavailable, open a bundled example labeled “Sample layout” so judges can still test the spatial interaction.

**Spatial UI.** Use the PICO Spatial SDK in Kotlin for a full-scale room and a small control panel. Keep the camera position fixed when changing layouts. Provide select, nudge, and 90-degree rotate controls that work with emulator input. Highlight the conflicting object and door area directly in the scene.

## Build order and Git checkpoints

| Milestone | Check before committing | Suggested commit |
| --- | --- | --- |
| Plan | Scope, demo path, and success criteria agreed | `docs: plan PICO interior design MVP` |
| SDK bring-up | A debug APK installs and launches on the official PICO Emulator | `chore: scaffold Kotlin Spatial SDK app` |
| Room and catalog | The sample loads at the expected scale and a second valid JSON plan changes the room | `feat: render measured room and furniture catalog` |
| Layout comparison | Switching layouts preserves the viewpoint. Moving a cabinet into the door swing shows the conflict, and moving it back clears it | `feat: compare layouts and check door clearance` |
| Live AI | A changed brief generates new valid options. Invalid output and connection loss leave the last usable scene available | `feat: generate validated layouts from design briefs` |
| Submission | A clean install reproduces the demo with the supplied instructions | `docs: add emulator testing and submission instructions` |

Commit and push at each verified milestone once a GitHub remote is connected. Include sanitized fixture plans and asset credits. Keep credentials, client plans, and local build outputs out of Git. Attach the submission APK as a release asset or use a stable download link.

## Emulator demo

1. **0:00–0:20.** Open the measured sample room and show the brief and its two priorities.
2. **0:20–0:55.** Generate two layouts and switch between them from the same viewpoint. Show where the desk sits relative to the window and how seating changes.
3. **0:55–1:25.** Move a cabinet into the door swing. Show the highlighted conflict, then move it clear and show the warning disappear.
4. **1:25–1:45.** Walk through the selected layout at eye level and show the final arrangement.

Record the actual official PICO Emulator session. The submission includes the installable APK, English testing instructions, and a public YouTube demo under three minutes. For the Frontier Models award, document which model is integrated, what it does in the app, and how AI-assisted development was used. For Agentic Workflow, document the development workflow as well.

## References

- [PICO Kotlin quickstart and emulator validation](https://developer.picoxr.com/document/pico-cli/quickstart-spatial/)
- [PICO spatial project modes and emulator workflow](https://developer.picoxr.com/document/spatial-toolkit/manage-projects/)
- [Hackathon submission and prize rules](https://pico-space-program.devpost.com/rules)
