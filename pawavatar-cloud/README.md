# PawAvatar Cloud Foundation v0.1

This is the first runnable backend for PawAvatar. It stores the canonical avatar configuration and a versioned render manifest. It does **not** fake generated assets: `/render` currently puts the manifest into `QUEUED`, ready for the future Blender worker.

## Run locally

```bash
cd pawavatar-cloud
python -m pip install -r requirements.txt
python -m uvicorn server:app --host 0.0.0.0 --port 8787 --reload
```

Open API docs at `http://127.0.0.1:8787/docs`.

Open the test browser editor at `http://127.0.0.1:8787/studio`. Paste the PawID/AvatarID displayed in Android, save a newer version on the website, then press **Sync PawAvatar** in the app to test cloud → phone pull.

## Android configuration

Add to the project `local.properties`:

```properties
# Android emulator -> host PC
PAWAVATAR_API_BASE_URL=http://10.0.2.2:8787
```

For a physical Android phone on the same Wi-Fi use the PC's LAN address, for example:

```properties
PAWAVATAR_API_BASE_URL=http://192.168.1.50:8787
```

The debug manifest permits cleartext HTTP only for local development. Production should use HTTPS.

## API

- `PUT /v1/avatars/{avatarId}` — upsert canonical AvatarConfig.
- `GET /v1/avatars/{avatarId}` — read config.
- `POST /v1/avatars/{avatarId}/render` — enqueue render (stub in v0.1).
- `GET /v1/avatars/{avatarId}/manifest` — get render state and asset URLs.
- `GET /health` — service status.

A lower/stale avatar version is rejected with HTTP 409.

## Next worker contract

When the Blender worker finishes an avatar version, it will update the manifest with:

- `mobile3d`: detailed mobile GLB URL.
- `watch3d`: optimized watch GLB URL.
- `rpg.atlas`: pixel WebP atlas URL.
- `rpg.metadata`: frame/animation JSON URL.
- `preview`: small preview image URL.
- `renderStatus`: `READY`.


## v0.2 Meshy Master Base

The uploaded Meshy GLB is now the canonical source base for render-pipeline tests.

- Source master: `assets/master/PawAvatar_Master_Meshy_v1_source.glb` (~268k tris)
- Mobile LOD: `assets/mobile/PawAvatar_Master_Meshy_v1_mobile.glb` (~39k tris)
- Watch LOD: `assets/watch/PawAvatar_Master_Meshy_v1_watch.glb` (~10k tris)
- Normalized standard: glTF +Y up, feet at Y=0, model height = 1.0 m
- Source currently has no skin/armature/animations. Render status is therefore `BASE_READY`, not full `READY`.

`POST /v1/avatars/{avatarId}/render` now materializes real Mobile and Watch GLBs under `/assets/...` and writes their byte size + SHA-256 to the manifest. RPG assets remain null until the rig + animation + pixel renderer stage.
