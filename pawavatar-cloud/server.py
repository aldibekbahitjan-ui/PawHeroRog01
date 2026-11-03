from __future__ import annotations

import hashlib
import json
import shutil
import time
import uuid
from pathlib import Path
from typing import Any, Optional, Literal

from fastapi import FastAPI, HTTPException
from fastapi.responses import HTMLResponse
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel, ConfigDict, Field

ROOT = Path(__file__).resolve().parent
DATA = ROOT / "data"
AVATARS = DATA / "avatars"
MANIFESTS = DATA / "manifests"
GENERATED = DATA / "generated"
ASSETS = ROOT / "assets"
MASTER = ASSETS / "master"
MOBILE_BASE = ASSETS / "mobile" / "PawAvatar_Master_Meshy_v1_mobile.glb"
WATCH_BASE = ASSETS / "watch" / "PawAvatar_Master_Meshy_v1_watch.glb"
MASTER_META = MASTER / "PawAvatar_Master_Meshy_v1.json"
AVATARS.mkdir(parents=True, exist_ok=True)
MANIFESTS.mkdir(parents=True, exist_ok=True)
GENERATED.mkdir(parents=True, exist_ok=True)

app = FastAPI(
    title="PawAvatar Cloud — Meshy Master Base",
    version="0.2.0",
    description="PawID/PawAvatar config + manifest API with a real Meshy master 3D base and generated Mobile/Watch LOD assets.",
)

app.mount("/assets", StaticFiles(directory=str(DATA / "generated")), name="generated-assets")


class AvatarConfig(BaseModel):
    model_config = ConfigDict(extra="forbid")
    bodyType: Literal["PETITE", "BALANCED", "STRONG"] = "BALANCED"
    skinTone: Literal["FAIR", "WARM", "TAN", "DEEP"] = "WARM"
    hairStyle: Literal["BOB", "SHORT", "WAVY", "PONYTAIL"] = "BOB"
    hairColor: Literal["BLACK", "BROWN", "BLONDE", "RED"] = "BROWN"
    eyeStyle: Literal["ROUND", "SOFT", "SHARP"] = "SOFT"
    outfitStyle: Literal["SPORT", "CASUAL", "FARMER", "MAGE"] = "SPORT"
    palette: Literal["MINT", "ROSE", "SKY", "AMBER", "LILAC"] = "LILAC"
    accessory: Literal["NONE", "BANDANA", "GLASSES", "PENDANT", "SATCHEL"] = "BANDANA"


class AvatarEnvelope(BaseModel):
    model_config = ConfigDict(extra="forbid")
    pawId: str = Field(min_length=1, max_length=128)
    avatarId: str = Field(min_length=1, max_length=128)
    version: int = Field(ge=1)
    avatar: AvatarConfig


class AvatarResponse(AvatarEnvelope):
    updatedAtEpochMillis: int


class AssetRef(BaseModel):
    url: str
    version: int
    contentType: str = "application/octet-stream"
    byteSize: Optional[int] = None
    sha256: Optional[str] = None


class RpgAssetRef(BaseModel):
    atlas: AssetRef
    metadata: AssetRef


class AvatarManifest(BaseModel):
    avatarId: str
    version: int
    renderStatus: str = "NOT_REQUESTED"
    mobile3d: Optional[AssetRef] = None
    watch3d: Optional[AssetRef] = None
    rpg: Optional[RpgAssetRef] = None
    preview: Optional[AssetRef] = None
    updatedAtEpochMillis: int = 0


class RenderResponse(BaseModel):
    avatarId: str
    version: int
    renderStatus: str



def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def generated_asset_ref(path: Path, avatar_id: str, version: int) -> AssetRef:
    relative = path.relative_to(GENERATED).as_posix()
    return AssetRef(
        url=f"/assets/{relative}",
        version=version,
        contentType="model/gltf-binary",
        byteSize=path.stat().st_size,
        sha256=sha256_file(path),
    )


def materialize_base_3d_assets(avatar_id: str, version: int) -> tuple[AssetRef, AssetRef]:
    if not MOBILE_BASE.exists() or not WATCH_BASE.exists():
        raise HTTPException(status_code=503, detail="PawAvatar Meshy master LOD assets are missing")
    target_dir = GENERATED / avatar_id / f"v{version}"
    target_dir.mkdir(parents=True, exist_ok=True)
    mobile = target_dir / "mobile.glb"
    watch = target_dir / "watch.glb"
    shutil.copy2(MOBILE_BASE, mobile)
    shutil.copy2(WATCH_BASE, watch)
    return (
        generated_asset_ref(mobile, avatar_id, version),
        generated_asset_ref(watch, avatar_id, version),
    )

def now_ms() -> int:
    return int(time.time() * 1000)


def avatar_path(avatar_id: str) -> Path:
    return AVATARS / f"{avatar_id}.json"


def manifest_path(avatar_id: str) -> Path:
    return MANIFESTS / f"{avatar_id}.json"


def read_json(path: Path) -> dict[str, Any]:
    if not path.exists():
        raise HTTPException(status_code=404, detail="PawAvatar not found")
    return json.loads(path.read_text(encoding="utf-8"))


def write_json(path: Path, value: dict[str, Any]) -> None:
    temp = path.with_suffix(path.suffix + ".tmp")
    temp.write_text(json.dumps(value, ensure_ascii=False, indent=2), encoding="utf-8")
    temp.replace(path)


def default_manifest(avatar_id: str, version: int) -> dict[str, Any]:
    return AvatarManifest(
        avatarId=avatar_id,
        version=version,
        renderStatus="NOT_REQUESTED",
        updatedAtEpochMillis=now_ms(),
    ).model_dump()


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok", "service": "pawavatar-cloud", "version": "0.2.0"}


@app.get("/studio", response_class=HTMLResponse)
def studio() -> str:
    return (ROOT / "studio.html").read_text(encoding="utf-8")


@app.get("/v1/master-model")
def master_model() -> dict[str, Any]:
    if not MASTER_META.exists():
        raise HTTPException(status_code=404, detail="Master model metadata missing")
    return json.loads(MASTER_META.read_text(encoding="utf-8"))


@app.post("/v1/avatars", response_model=AvatarResponse)
def create_avatar(payload: AvatarEnvelope) -> AvatarResponse:
    avatar_id = payload.avatarId or f"avatar_{uuid.uuid4().hex[:12]}"
    path = avatar_path(avatar_id)
    if path.exists():
        raise HTTPException(status_code=409, detail="avatarId already exists")
    body = payload.model_dump()
    body["avatarId"] = avatar_id
    body["updatedAtEpochMillis"] = now_ms()
    write_json(path, body)
    write_json(manifest_path(avatar_id), default_manifest(avatar_id, payload.version))
    return AvatarResponse(**body)


@app.put("/v1/avatars/{avatar_id}", response_model=AvatarResponse)
def upsert_avatar(avatar_id: str, payload: AvatarEnvelope) -> AvatarResponse:
    if payload.avatarId != avatar_id:
        raise HTTPException(status_code=400, detail="avatarId in path and body must match")

    path = avatar_path(avatar_id)
    if path.exists():
        existing = read_json(path)
        existing_version = int(existing.get("version", 0))
        if payload.version < existing_version:
            raise HTTPException(
                status_code=409,
                detail=f"stale avatar version {payload.version}; cloud already has {existing_version}",
            )

    body = payload.model_dump()
    body["updatedAtEpochMillis"] = now_ms()
    write_json(path, body)

    manifest_file = manifest_path(avatar_id)
    if manifest_file.exists():
        manifest = read_json(manifest_file)
        if int(manifest.get("version", 0)) != payload.version:
            manifest = default_manifest(avatar_id, payload.version)
    else:
        manifest = default_manifest(avatar_id, payload.version)
    write_json(manifest_file, manifest)
    return AvatarResponse(**body)


@app.get("/v1/avatars/{avatar_id}", response_model=AvatarResponse)
def get_avatar(avatar_id: str) -> AvatarResponse:
    return AvatarResponse(**read_json(avatar_path(avatar_id)))


@app.post("/v1/avatars/{avatar_id}/render", response_model=RenderResponse)
def request_render(avatar_id: str) -> RenderResponse:
    avatar = read_json(avatar_path(avatar_id))
    version = int(avatar["version"])

    # v0.2 uses the real Meshy master character as the common source model.
    # Until rigging + modular hair/clothing are added, the AvatarConfig does not
    # deform this base yet. We still produce real device-specific GLBs so the
    # delivery/cache/render path can be tested end-to-end.
    mobile_ref, watch_ref = materialize_base_3d_assets(avatar_id, version)
    manifest = AvatarManifest(
        avatarId=avatar_id,
        version=version,
        renderStatus="BASE_READY",
        mobile3d=mobile_ref,
        watch3d=watch_ref,
        rpg=None,
        preview=None,
        updatedAtEpochMillis=now_ms(),
    ).model_dump()
    write_json(manifest_path(avatar_id), manifest)
    return RenderResponse(avatarId=avatar_id, version=version, renderStatus="BASE_READY")


@app.get("/v1/avatars/{avatar_id}/manifest", response_model=AvatarManifest)
def get_manifest(avatar_id: str) -> AvatarManifest:
    avatar = read_json(avatar_path(avatar_id))
    path = manifest_path(avatar_id)
    if not path.exists():
        write_json(path, default_manifest(avatar_id, int(avatar["version"])))
    return AvatarManifest(**read_json(path))
