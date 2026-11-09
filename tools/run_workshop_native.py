#!/usr/bin/env python3
"""Run fresh feature checks, retaining verified complete baseline evidence on retries."""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
from pathlib import Path

from reuse_workshop_baseline import file_hash


def report(path: Path) -> dict:
    return json.loads(path.read_text()) if path.is_file() else {"success": False, "error": "Report missing"}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    reused = os.environ.get("BASELINE_REUSED") == "true"
    baseline_path = args.output / ("reused-baseline/baseline" if reused else "baseline")
    setup_path = args.output / ("setup" if reused else "baseline")
    combined = {"success": False, "baseline_reused": reused, "phone_apk_sha256": file_hash(args.apk)}
    try:
        if reused:
            proof = report(args.output / "reused-baseline/provenance.json")
            if proof.get("baseline_success") is not True or proof.get("phone_apk_sha256") != combined["phone_apk_sha256"]:
                raise ValueError("The reused baseline does not match this tested phone APK")
            combined["baseline_provenance"] = proof
            if report(baseline_path / "report.json").get("success") is not True:
                raise ValueError("A complete successful baseline is required")
        command = [sys.executable, "tools/android_smoke.py", "--apk", str(args.apk), "--output", str(setup_path),
                   "--expected-version-code", "120", "--expected-version-name", "0.12.0-workshop"]
        if not reused:
            command += ["--village", "--animation", "--product", "--haven"]
        subprocess.run(command, check=True)
        subprocess.run([sys.executable, "tools/workshop_smoke.py", "--output", str(args.output / "workshop")], check=True)
        combined["success"] = True
    except (ValueError, OSError, subprocess.SubprocessError) as error:
        combined["error"] = str(error)
    finally:
        combined["full_baseline_success"] = report(baseline_path / "report.json").get("success") is True
        combined["fresh_setup_success"] = report(setup_path / "report.json").get("success") is True
        combined["fresh_workshop_success"] = report(args.output / "workshop/report.json").get("success") is True
        combined["success"] = combined["success"] and all(combined[k] for k in
            ("full_baseline_success", "fresh_setup_success", "fresh_workshop_success"))
        (args.output / "combined-report.json").write_text(json.dumps(combined, indent=2) + "\n")
    return 0 if combined["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
