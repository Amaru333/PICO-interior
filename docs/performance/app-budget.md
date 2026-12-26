# Room preview performance budget

The furniture preview runs in a Mixed Stage on PICO OS 6 with Spatial SDK 6.3.4. The baseline is up to two catalog pieces and one SpatialUI attachment over the emulator's room backdrop. The representative view contains both placements.

| Content | Planned geometry | Materials and memory |
| --- | --- | --- |
| Furniture | Up to 22 box-based parts at once. Rounded parts use SDK-generated topology | Shared solid-color materials per finish |
| Room backdrop | System-owned composition | No app-owned room mesh or backdrop texture |
| Reserved for iteration | 15 boxes or 180 triangles | Runtime resource and compositor costs are unmeasured |

The estimated pool counts visible-capable model instances before culling. The scene shares a unit mesh for squared parts, caches rounded meshes by dimensions and radius, and creates each finish once per scene. No app lights, reflections, particles, or photo textures run concurrently. The attachment is a separate compositor surface. Placement changes replace only the selected side's entity subtree and retain shared resources.

Check placement, replacement, and removal in the official emulator. Inspect catalog legibility, resource errors, and whether the other side stays in place during changes. Record emulator cadence separately from headset performance and distinguish app workload from compositor output. Revisit geometry and memory allowances before adding detailed models, textured assets, or concurrent AI work.
