#!/usr/bin/env python3
"""Run fresh survivor, world UI, coach/journal and full native baseline checks."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import subprocess
import sys
from pathlib import Path


def report(path: Path) -> dict:
    return json.loads(path.read_text()) if path.is_file() else {"success": False, "error": "Report missing"}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    if subprocess.check_output(["adb", "shell", "getprop", "ro.kernel.qemu"]).strip() != b"1":
        raise RuntimeError("Fresh native checks may clear only their isolated emulator")
    with args.apk.open("rb") as stream:
        sha = hashlib.file_digest(stream, "sha256").hexdigest()
    combined = {"success": False, "baseline_reused": False, "phone_apk_sha256": sha,
                "apk_build_run": os.environ.get("SOURCE_RUN_ID"),
                "verification_run": os.environ.get("GITHUB_RUN_ID")}
    commands = (
        ("baseline", [sys.executable, "tools/android_smoke.py", "--apk", str(args.apk),
                       "--output", str(args.output / "baseline"), "--expected-version-code", "140",
                       "--expected-version-name", "0.14.0-survivor-world", "--village", "--animation", "--product", "--haven"]),
        ("storybook", [sys.executable, "tools/storybook_smoke.py", "--output", str(args.output / "storybook")]),
        ("world", [sys.executable, "tools/world_ui_smoke.py", "--output", str(args.output / "world")]),
        ("survivor", [sys.executable, "tools/survivor_world_smoke.py", "--output", str(args.output / "survivor")]),
    )
    errors = []
    try:
        # Collect each actual UI suite even if an earlier suite fails. Delivery
        # still requires every suite below; a failure never becomes a waiver.
        for suite, command in commands:
            try:
                subprocess.run(command, check=True)
            except (ValueError, OSError, subprocess.SubprocessError) as error:
                errors.append({"suite": suite, "error": str(error)})
        combined["success"] = not errors
        if errors:
            combined["errors"] = errors
    finally:
        combined["full_baseline_success"] = report(args.output / "baseline/report.json").get("success") is True
        combined["fresh_storybook_success"] = report(args.output / "storybook/report.json").get("success") is True
        combined["fresh_world_chrome_success"] = report(args.output / "world/report.json").get("success") is True
        combined["fresh_survivor_world_success"] = report(args.output / "survivor/report.json").get("success") is True
        combined["success"] = combined["success"] and all(combined[key] for key in (
            "full_baseline_success", "fresh_storybook_success", "fresh_world_chrome_success", "fresh_survivor_world_success"))
        (args.output / "combined-report.json").write_text(json.dumps(combined, indent=2) + "\n")
    return 0 if combined["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
