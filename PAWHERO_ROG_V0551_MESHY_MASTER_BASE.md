# PawHero Rog v0.5.51 — Meshy Master Base Integration

Uses the user-provided Meshy GLB as the new PawAvatar master source.

## Source analysis
- 134,188 vertices
- 268,376 triangles
- one merged mesh
- no materials/textures in GLB
- no skin/armature
- no animation clips

## Generated LODs
- Mobile: 19,588 vertices / 39,377 triangles
- Watch: 5,215 vertices / 10,496 triangles
- normalized to +Y up, feet at Y=0, height 1.0m
- neutral PBR material added to generated LODs

## Cloud integration
- real source model stored under pawavatar-cloud/assets/master
- real Mobile/Watch GLB assets generated server-side
- manifest now receives URLs, sizes and SHA-256 hashes
- new BASE_READY render status prevents pretending the non-rigged base is a finished personalized avatar
- RPG atlas remains intentionally null until rig/animation/pixel worker is implemented
