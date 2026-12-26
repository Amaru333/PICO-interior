# Room preview performance budget

The first room preview runs in Full Space on PICO OS 6 with Spatial SDK 6.3.4. The baseline is one static measured room, five catalog pieces, and one SpatialUI attachment. The representative view is the initial eye-level view toward the door, window, and furniture.

| Content | Planned geometry | Materials and memory |
| --- | --- | --- |
| Furniture | Up to 60 boxes or 720 triangles | Shared solid-color materials per finish |
| Room and openings | Up to 45 boxes or 540 triangles | Shared finishes, with no texture maps |
| Reserved for iteration | 15 boxes or 180 triangles | Runtime resource and compositor costs are unmeasured |

The estimated pool counts visible-capable model instances before culling, using 12 triangles per unrounded box. The room shares a unit mesh across models and creates each finish once per scene. No app lights, reflections, particles, or photo textures run concurrently. The attachment is a separate compositor surface. Plan changes replace the outgoing entity subtree and retain the scene's shared resources.

Check both bundled plans in the official emulator at the same viewpoint. Inspect the room shape, catalog legibility, resource errors, and whether the old geometry disappears after a switch. Record emulator cadence separately from headset performance and distinguish app workload from compositor output. Revisit geometry and memory allowances before adding detailed models, textured assets, or concurrent AI work.
