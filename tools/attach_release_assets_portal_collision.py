#!/usr/bin/env python3
"""Attach four prepared PawHero files to one existing private 0.14.1 draft release.

Runs in GitHub Actions with its explicitly supplied GH_TOKEN. It never creates,
changes, deletes or publishes a release, and never deletes/replaces assets.
"""
from __future__ import annotations

import argparse
import hashlib
import http.client
import json
import os
import re
import ssl
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

REPOSITORY = "aldibekbahitjan-ui/PawHeroRog22"
TAG = "v0.14.1-portal-collision"
API_ROOT = f"https://api.github.com/repos/{REPOSITORY}"
UPLOAD_HOST = "uploads.github.com"
EXPECTED_FILES = (
    "PawHero-0.14.1-portal-collision.apk",
    "PawHero-Wear-0.14.1.apk",
    "PawHero-AndroidStudio-0.14.1-portal-collision.zip",
    "SHA256SUMS.txt",
)
CHUNK_SIZE = 1024 * 1024
MAX_ASSET_SIZE = 2 * 1024 * 1024 * 1024
EVIDENCE_NAME = re.compile(r"PawHero-portal-collision-native-evidence-[1-9][0-9]*-a[1-9][0-9]*\.zip")


class UploadError(RuntimeError):
    pass


class NoRedirect(urllib.request.HTTPRedirectHandler):
    # Never forward the API Authorization header to a redirect destination.
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def is_evidence_asset_name(name: object) -> bool:
    return isinstance(name, str) and EVIDENCE_NAME.fullmatch(name) is not None


def validate_evidence_asset(asset: dict):
    """Only our complete, hashed temporary proof ZIPs may accompany delivery files."""
    if (not is_evidence_asset_name(asset.get("name")) or asset.get("state") != "uploaded"
            or type(asset.get("id")) is not int or asset["id"] <= 0
            or type(asset.get("size")) is not int or not 0 < asset["size"] <= MAX_ASSET_SIZE
            or not isinstance(asset.get("digest"), str)
            or re.fullmatch(r"sha256:[0-9a-f]{64}", asset["digest"]) is None):
        raise UploadError("Draft contains incomplete or unverified temporary evidence")


def upload_path(upload_url: str, filename: str, release_id: int) -> str:
    """Accept only GitHub's exact upload endpoint for this repo/release."""
    if not isinstance(upload_url, str):
        raise UploadError("The draft returned an unexpected upload endpoint")
    template = "{?name,label}"
    raw = upload_url[:-len(template)] if upload_url.endswith(template) else upload_url
    parsed = urllib.parse.urlsplit(raw)
    if (parsed.scheme != "https" or parsed.netloc != UPLOAD_HOST
            or parsed.hostname != UPLOAD_HOST or parsed.path != f"/repos/{REPOSITORY}/releases/{release_id}/assets"
            or parsed.query or parsed.fragment or parsed.username or parsed.password
            or parsed.port is not None
            or (filename not in EXPECTED_FILES and not is_evidence_asset_name(filename))):
        raise UploadError("The draft returned an unexpected upload endpoint")
    return parsed.path + "?" + urllib.parse.urlencode({"name": filename})


def digest_file(path: Path) -> tuple[int, str]:
    before = path.stat()
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(CHUNK_SIZE), b""):
            digest.update(block)
    after = path.stat()
    if (before.st_size, before.st_mtime_ns) != (after.st_size, after.st_mtime_ns):
        raise UploadError(f"Prepared file changed while hashing: {path.name}")
    if not 0 < after.st_size <= MAX_ASSET_SIZE:
        raise UploadError(f"Invalid asset size: {path.name}")
    return after.st_size, digest.hexdigest()


def validate_asset(asset: dict, name: str, size: int, digest: str, *, require_digest: bool):
    if asset.get("name") != name or asset.get("state") != "uploaded" or asset.get("size") != size:
        raise UploadError(f"Uploaded asset metadata does not match: {name}")
    actual_digest = asset.get("digest")
    if actual_digest is None and not require_digest:
        return
    if actual_digest != f"sha256:{digest}":
        raise UploadError(f"Existing/uploaded asset digest does not match: {name}")


class DraftUploader:
    def __init__(self, token: str, release_id: int):
        self.token = token
        self.release_id = release_id
        self.opener = urllib.request.build_opener(NoRedirect())

    def headers(self) -> dict[str, str]:
        return {
            "Authorization": f"Bearer {self.token}",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "PawHero-draft-assets/0.14.1",
        }

    def get(self, suffix: str = "") -> dict:
        # URL comes only from constants and fixed API suffixes, never response data.
        request = urllib.request.Request(API_ROOT + suffix, headers=self.headers(), method="GET")
        try:
            with self.opener.open(request, timeout=60) as response:
                value = json.load(response)
        except urllib.error.HTTPError as exc:
            raise UploadError(f"Draft metadata request failed (HTTP {exc.code})") from None
        except (urllib.error.URLError, json.JSONDecodeError, OSError, http.client.HTTPException):
            raise UploadError("Draft metadata request failed") from None
        if not isinstance(value, dict):
            raise UploadError("Unexpected draft metadata response")
        return value

    def verify_draft(self) -> dict:
        repository = self.get()
        if repository.get("full_name") != REPOSITORY or repository.get("private") is not True:
            raise UploadError("Expected the existing owner-private PawHero repository")
        release = self.get(f"/releases/{self.release_id}")
        if (release.get("id") != self.release_id or release.get("tag_name") != TAG
                or release.get("draft") is not True):
            raise UploadError("Expected the existing PawHero draft release")
        # Validate before checking existing assets too; do not accept a foreign endpoint.
        upload_path(release.get("upload_url", ""), EXPECTED_FILES[0], self.release_id)
        if not isinstance(release.get("assets"), list):
            raise UploadError("Draft asset list is missing")
        names = [asset.get("name") for asset in release["assets"] if isinstance(asset, dict)]
        if (len(names) != len(release["assets"]) or any(not isinstance(name, str) for name in names)
                or len(names) != len(set(names))
                or any(name not in EXPECTED_FILES and not is_evidence_asset_name(name) for name in names)):
            raise UploadError("Draft contains unexpected or duplicate asset names")
        for asset in release["assets"]:
            if is_evidence_asset_name(asset.get("name")):
                validate_evidence_asset(asset)
        return release

    def upload(self, path: Path, size: int, digest: str, endpoint: str) -> dict:
        target = upload_path(endpoint, path.name, self.release_id)
        content_type = ("application/vnd.android.package-archive" if path.suffix == ".apk"
                        else "application/zip" if path.suffix == ".zip" else "text/plain; charset=utf-8")
        headers = self.headers()
        headers.update({"Content-Type": content_type, "Content-Length": str(size)})
        connection = http.client.HTTPSConnection(UPLOAD_HOST, timeout=120, context=ssl.create_default_context())
        try:
            connection.putrequest("POST", target)
            for name, value in headers.items():
                connection.putheader(name, value)
            connection.endheaders()
            transferred = hashlib.sha256()
            remaining = size
            with path.open("rb") as stream:
                while remaining:
                    block = stream.read(min(CHUNK_SIZE, remaining))
                    if not block:
                        raise UploadError(f"Prepared file became shorter: {path.name}")
                    connection.send(block)
                    transferred.update(block)
                    remaining -= len(block)
                if stream.read(1):
                    raise UploadError(f"Prepared file became larger: {path.name}")
            if transferred.hexdigest() != digest:
                raise UploadError(f"Prepared file changed during upload: {path.name}")
            response = connection.getresponse()
            body = response.read(1024 * 1024)
            if response.status != 201:
                raise UploadError(f"Asset upload failed for {path.name} (HTTP {response.status})")
            try:
                asset = json.loads(body)
            except json.JSONDecodeError:
                raise UploadError(f"Invalid upload response for {path.name}") from None
            if not isinstance(asset, dict):
                raise UploadError(f"Invalid upload response for {path.name}")
            validate_asset(asset, path.name, size, digest, require_digest=False)
            return asset
        except (OSError, http.client.HTTPException):
            # Do not dump HTTP headers or the token while diagnosing transport errors.
            raise UploadError(f"Asset upload transport failed for {path.name}") from None
        finally:
            connection.close()

    def attach(self, directory: Path):
        if not directory.is_dir() or {item.name for item in directory.iterdir()} != set(EXPECTED_FILES):
            raise UploadError("Expected exactly the four prepared release files")
        expected = {}
        for name in EXPECTED_FILES:
            path = directory / name
            if path.is_symlink() or not path.is_file():
                raise UploadError(f"Expected a regular prepared file: {name}")
            size, digest = digest_file(path)
            expected[name] = (size, digest)
            # Recheck privacy and draft state immediately before each individual upload.
            release = self.verify_draft()
            existing = [asset for asset in release["assets"] if asset.get("name") == name]
            if len(existing) > 1:
                raise UploadError(f"Duplicate draft assets found: {name}")
            if existing:
                validate_asset(existing[0], name, size, digest, require_digest=True)
                asset, status = existing[0], "already-uploaded"
            else:
                asset = self.upload(path, size, digest, release["upload_url"])
                status = "uploaded"
            print(json.dumps({"name": name, "size": size, "sha256": digest,
                              "asset_id": asset.get("id"), "status": status}), flush=True)
        completed = self.verify_draft()
        public_names = [asset["name"] for asset in completed["assets"]
                        if not is_evidence_asset_name(asset["name"])]
        if len(public_names) != len(EXPECTED_FILES) or set(public_names) != set(EXPECTED_FILES):
            raise UploadError("Draft did not finish with exactly the four expected assets")
        for asset in completed["assets"]:
            if asset["name"] in expected:
                size, digest = expected[asset["name"]]
                validate_asset(asset, asset["name"], size, digest, require_digest=True)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", type=Path, default=Path("release-assets"))
    parser.add_argument("--release-id", type=int, required=True, help="Existing private draft release ID for v0.14.1-portal-collision")
    args = parser.parse_args()
    if args.release_id <= 0:
        parser.error("--release-id must be positive")
    token = os.environ.get("GH_TOKEN", "").strip()
    if not token:
        print("GH_TOKEN is required for the existing private draft", file=sys.stderr)
        return 1
    try:
        DraftUploader(token, args.release_id).attach(args.directory)
    except UploadError as exc:
        print(str(exc), file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
