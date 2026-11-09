#!/usr/bin/env python3
"""Reuse a successful complete baseline only from the verified APK's source run."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import stat
import zipfile
from pathlib import Path, PurePosixPath

REPO = "aldibekbahitjan-ui/PawHeroRog22"
BRANCH = "codex/pawhero-workshop-0.12"
REQUIRED = {
    "product-water-persistence", "haven-resident-movement", "haven-world-pause",
    "haven-resident-dialogue", "haven-water-snap", "village-route-interruption",
    "village-forge-arrival", "village-ground-arrival", "rog-facing",
    "rog-process-persistence", "06-survivor-paused",
}


def file_hash(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def verified_baseline(archive: Path, run: dict, native: dict, apk: dict) -> dict | None:
    if (run.get("status") != "completed" or run.get("head_branch") != BRANCH
            or type(run.get("id")) is not int or run["id"] <= 0
            or not re.fullmatch(r"[0-9a-f]{40}", run.get("head_sha", ""))
            or run.get("head_repository", {}).get("full_name") != REPO
            or run.get("path") not in {".github/workflows/android.yml", ".github/workflows/workshop.yml"}):
        raise ValueError("Unverified baseline source run")
    for item, name in ((native, f"PawHero-workshop-native-{run['id']}"), (apk, "PawHero-workshop-debug")):
        source = item.get("workflow_run", {})
        if (item.get("name") != name or item.get("expired") is not False
                or source.get("id") != run["id"] or source.get("head_sha") != run["head_sha"]
                or not re.fullmatch(r"sha256:[0-9a-f]{64}", item.get("digest", ""))):
            raise ValueError("Baseline and APK artifacts must belong to the same exact source run")
    if archive.stat().st_size != native.get("size_in_bytes") or "sha256:" + file_hash(archive) != native["digest"]:
        raise ValueError("Prior native artifact hash/size mismatch")
    with zipfile.ZipFile(archive) as zipped:
        entries = zipped.infolist()
        if (len(entries) > 500 or sum(entry.file_size for entry in entries) > 256 * 1024 * 1024
                or len({entry.filename for entry in entries}) != len(entries)):
            raise ValueError("Unbounded or duplicate prior native entries")
        for entry in entries:
            path = PurePosixPath(entry.filename)
            if path.is_absolute() or ".." in path.parts or stat.S_ISLNK(entry.external_attr >> 16):
                raise ValueError("Unsafe prior native path")
        if zipped.testzip() is not None:
            raise ValueError("Prior native artifact CRC failed")
        if "baseline/report.json" not in zipped.namelist():
            return None
        report = json.loads(zipped.read("baseline/report.json"))
        if report.get("success") is not True:
            return None
        if report.get("package") != "com.pawhero.rog" or not REQUIRED <= {s.get("step") for s in report.get("steps", [])}:
            raise ValueError("Prior baseline did not cover every required regression scenario")
    return {"baseline_success": True, "source_run_id": run["id"], "app_source_sha": run["head_sha"],
            "native_artifact_id": native["id"], "native_artifact_digest": native["digest"],
            "apk_artifact_id": apk["id"], "apk_artifact_digest": apk["digest"],
            "scope": "Complete successful baseline reused for the identical immutable APK artifact; feature checks run fresh."}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path, required=True)
    parser.add_argument("--run-metadata", type=Path, required=True)
    parser.add_argument("--native-metadata", type=Path, required=True)
    parser.add_argument("--apk-metadata", type=Path, required=True)
    parser.add_argument("--phone-apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    provenance = verified_baseline(args.archive, json.loads(args.run_metadata.read_text()),
                                   json.loads(args.native_metadata.read_text()), json.loads(args.apk_metadata.read_text()))
    if provenance is None:
        print("Prior baseline is incomplete; all baseline scenarios will run fresh.")
        return 0
    args.output.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(args.archive) as zipped:
        for entry in zipped.infolist():
            if entry.filename.startswith("baseline/") and not entry.is_dir():
                target = args.output / entry.filename
                target.parent.mkdir(parents=True, exist_ok=True)
                with zipped.open(entry) as source, target.open("wb") as destination:
                    while block := source.read(1024 * 1024):
                        destination.write(block)
    provenance["phone_apk_sha256"] = file_hash(args.phone_apk)
    (args.output / "provenance.json").write_text(json.dumps(provenance, indent=2) + "\n")
    with Path(os.environ["GITHUB_ENV"]).open("a") as environment:
        environment.write("BASELINE_REUSED=true\n")
    print(json.dumps(provenance))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
