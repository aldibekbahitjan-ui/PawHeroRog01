#!/usr/bin/env python3
"""Run the separate arena instrumentation APK on an isolated Android emulator."""
from __future__ import annotations

import argparse
import hashlib
import json
import uuid
from pathlib import Path

from android_smoke import PACKAGE, adb


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--test-apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    report = {"success": False}
    try:
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Arena instrumentation must run on an isolated emulator")
        report["phone_apk_sha256"] = digest(args.apk)
        report["test_apk_sha256"] = digest(args.test_apk)
        for apk in (args.apk, args.test_apk):
            if "Success" not in adb("install", "-r", str(apk), timeout=150):
                raise RuntimeError(f"Android did not install {apk.name}")
        proof_id = uuid.uuid4().hex
        runner = f"{PACKAGE}.test/com.example.activitypet.phone.ExpeditionArenaInstrumentation"
        instrumentation = adb(
            "shell", "am", "instrument", "-w", "-r", "-e", "probeId", proof_id,
            runner, timeout=240, check=False,
        )
        (args.output / "instrumentation.txt").write_text(instrumentation)
        remote = f"cache/arena-ui-check-{proof_id}"
        for name in (
            "report.json", "arena-01-outside-gate.png", "arena-02-battle.png",
            "arena-03-movement.png", "arena-04-attack-warning.png", "arena-failure.png",
        ):
            data = adb("exec-out", "run-as", PACKAGE, "cat", f"{remote}/{name}", binary=True, check=False)
            if name == "report.json" and data:
                report["instrumentation"] = json.loads(data)
            if name.endswith(".png") and data.startswith(b"\x89PNG\r\n\x1a\n"):
                (args.output / name).write_bytes(data)
        if (report.get("instrumentation", {}).get("success") is not True
                or "INSTRUMENTATION_RESULT: arena=PASS" not in instrumentation
                or "INSTRUMENTATION_CODE: -1" not in instrumentation
                or len(list(args.output.glob("arena-0*.png"))) != 4):
            raise RuntimeError("Arena instrumentation did not complete or has missing native PNGs")
        report["success"] = True
    except Exception as error:
        report["error"] = str(error)
    finally:
        (args.output / "report.json").write_text(json.dumps(report, indent=2) + "\n")
        print(json.dumps(report, ensure_ascii=False), flush=True)
    return 0 if report["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
