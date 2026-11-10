#!/usr/bin/env python3
"""Run a fresh full baseline and real Storybook UI checks on the same APK."""
from __future__ import annotations

import argparse
import hashlib
import json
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
    with args.apk.open("rb") as stream:
        sha = hashlib.file_digest(stream, "sha256").hexdigest()
    combined = {"success": False, "baseline_reused": False, "phone_apk_sha256": sha}
    try:
        subprocess.run([sys.executable, "tools/android_smoke.py", "--apk", str(args.apk),
                        "--output", str(args.output / "baseline"), "--expected-version-code", "130",
                        "--expected-version-name", "0.13.0-storybook", "--village", "--animation", "--product", "--haven"], check=True)
        subprocess.run([sys.executable, "tools/storybook_smoke.py", "--output", str(args.output / "storybook")], check=True)
        combined["success"] = True
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        combined["error"] = str(error)
    finally:
        combined["full_baseline_success"] = report(args.output / "baseline/report.json").get("success") is True
        combined["fresh_storybook_success"] = report(args.output / "storybook/report.json").get("success") is True
        combined["success"] = combined["success"] and combined["full_baseline_success"] and combined["fresh_storybook_success"]
        (args.output / "combined-report.json").write_text(json.dumps(combined, indent=2) + "\n")
    return 0 if combined["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
