# Room preview performance budget

The furniture preview runs in a Mixed Stage on PICO OS 6 with Spatial SDK 6.3.4. The representative test has two movable catalog pieces and one SpatialUI attachment over the emulator's room backdrop.

| Content | Planned geometry | Materials and memory |
| --- | --- | --- |
| Furniture | Up to 22 box-based parts with two catalog pieces. Rounded parts use SDK-generated topology | Shared solid-color materials per finish |
| Selection and movement | One box hit target per piece | Moving and rotating update the existing transforms |
| Room mapping | Four shared-mesh strips per visible region or conflicting item | Use thin outlines and three shared finishes. Plane tracking runs only during an explicit scan |
| Layout suggestions | Up to six furniture pieces in one preview at a time | The bounded search runs off the UI thread. Model inference runs on the host. Preview and editable poses share rendering resources |
| Room backdrop | System-owned composition | No app-owned room mesh or backdrop texture |
| Reserved for iteration | 15 boxes or 180 triangles | Runtime resource and compositor costs are unmeasured |

The estimated pool counts visible-capable model instances before culling. The scene shares a unit mesh for squared parts, caches rounded meshes by dimensions and radius, and creates each finish once per scene. No app lights, reflections, particles, or photo textures run concurrently. The attachment is a separate compositor surface. Entity creation and removal follow catalog placement and deletion.

Check placement, dragging, rotation, and removal in the official emulator. Verify that moving or rotating into and out of mapped regions updates the outline and the warning together. Inspect catalog legibility, resource errors, and whether other pieces stay in place during edits. Record emulator cadence separately from headset performance and distinguish app workload from compositor output. Revisit geometry and memory allowances for dense layouts, detailed models, textured assets, or concurrent AI work.
