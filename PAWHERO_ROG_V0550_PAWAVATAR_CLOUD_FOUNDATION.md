# PawHero Rog v0.5.50 — PawAvatar Cloud Foundation

## Android / shared
- Added persistent PawID and AvatarID.
- Added local/cloud avatar versioning.
- Added sync states: LOCAL_ONLY, DIRTY, SYNCING, SYNCED, ERROR.
- Added render states: NOT_REQUESTED, QUEUED, RENDERING, READY, FAILED.
- Added versioned PawAvatar manifest for Mobile 3D, Watch 3D, RPG atlas+metadata and preview.
- Avatar edits increment local version and mark cloud state dirty when API is configured.
- Added PawAvatarCloudClient using HttpURLConnection (no extra networking dependency).
- Added manual PawAvatar sync action to Avatar Forge.
- Added BuildConfig `PAWAVATAR_API_BASE_URL` read from local.properties.
- Local avatar remains fully functional when no backend is configured.

## Backend
- Added runnable FastAPI service under `pawavatar-cloud/`.
- PUT/GET avatar config endpoints.
- Version conflict protection (HTTP 409 for stale writes).
- Render queue stub and manifest endpoint.
- Local JSON persistence for MVP testing.
- Debug Android build permits local HTTP; production remains intended for HTTPS.

- Added bidirectional sync: newer website version is pulled to Android when the phone has no unsynced local conflict.
- Added automatic refresh on app launch after the first successful cloud sync.
- Added `/studio` browser dev editor to prove website → cloud → phone flow before the final 3D editor exists.
- The phone downloads only JSON config/manifest in this foundation; 3D/sprite assets are not stored until a future screen actually requests them.
