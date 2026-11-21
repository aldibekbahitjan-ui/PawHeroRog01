#!/usr/bin/env python3
"""Run fresh public expedition and retained Android regressions on the same APK."""
from __future__ import annotations
import argparse
import hashlib
import json
import os
import subprocess
import sys
from pathlib import Path

FLAGS = {"baseline": "full_baseline_success", "storybook": "fresh_storybook_success",
         "world": "fresh_world_chrome_success", "expedition": "fresh_expedition_success"}


def read_report(path: Path) -> dict:
    return json.loads(path.read_text()) if path.is_file() else {"success": False, "error": "Actual suite report missing"}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--arena-test-apk", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--feature-diagnostic-only", action="store_true")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    if any((args.output / name).exists() for name in ("combined-report.json", "diagnostic-report.json",
            *(suite + "/report.json" for suite in (*FLAGS, "onboarding", "arena")))):
        raise RuntimeError("Native evidence must use fresh output; previous reports cannot be reused")
    if subprocess.check_output(["adb", "shell", "getprop", "ro.kernel.qemu"]).strip() != b"1":
        raise RuntimeError("Only the isolated emulator may be cleared")
    with args.apk.open("rb") as stream:
        sha = hashlib.file_digest(stream, "sha256").hexdigest()
    combined = dict(success=False, baseline_reused=False, phone_apk_sha256=sha,
                    apk_build_run=os.environ.get("SOURCE_RUN_ID"), verification_run=os.environ.get("GITHUB_RUN_ID"),
                    diagnostic_only=args.feature_diagnostic_only, delivery_eligible=False,
                    scope="Real public expedition entry, lock/discovery/movement/pause and interrupted-map restart plus retained Home/village/Rog/coach/journal/World flows. Pure JUnit covers complete seals/waves/repeats/unlocks/death/echo rules. Native full boss victory and all ten levels are not claimed.")
    commands = [
        ("onboarding", [sys.executable, "tools/expedition_baseline_smoke.py", "--apk", str(args.apk),
                        "--output", str(args.output / "onboarding"), "--onboarding-only"]),
        ("expedition", [sys.executable, "tools/expedition_smoke.py", "--output", str(args.output / "expedition")]),
    ]
    if not args.feature_diagnostic_only:
        commands.extend((
            ("baseline", [sys.executable, "tools/expedition_baseline_smoke.py", "--apk", str(args.apk), "--output", str(args.output / "baseline")]),
            ("storybook", [sys.executable, "tools/storybook_smoke.py", "--output", str(args.output / "storybook")]),
            ("world", [sys.executable, "tools/world_ui_smoke.py", "--output", str(args.output / "world")]),
        ))
    flags = dict(FLAGS)
    if args.arena_test_apk is not None:
        flags["arena"] = "fresh_boss_arena_success"
        commands.append(("arena", [sys.executable, "tools/expedition_arena_smoke.py", "--apk", str(args.apk),
                                   "--test-apk", str(args.arena_test_apk), "--output", str(args.output / "arena")]))
        combined["scope"] += " Separate arena instrumentation begins at a deterministic gate checkpoint and checks the actual combat camera, controls and an attack warning."
    errors = []
    try:
        for suite, command in commands:
            try:
                subprocess.run(command, check=True)
            except (ValueError, OSError, subprocess.SubprocessError) as error:
                errors.append({"suite": suite, "error": str(error)})
        combined["success"] = not errors
    finally:
        combined["onboarding_success"] = read_report(args.output / "onboarding/report.json").get("success") is True
        for suite, flag in flags.items():
            combined[flag] = read_report(args.output / suite / "report.json").get("success") is True
        required = ["onboarding_success", "fresh_expedition_success"] if args.feature_diagnostic_only else ["onboarding_success", *FLAGS.values()]
        if args.arena_test_apk is not None:
            required.append("fresh_boss_arena_success")
        combined["success"] = combined["success"] and all(combined.get(flag) is True for flag in required)
        combined["delivery_eligible"] = combined["success"] and not args.feature_diagnostic_only
        if errors:
            combined["errors"] = errors
        name = "diagnostic-report.json" if args.feature_diagnostic_only else "combined-report.json"
        (args.output / name).write_text(json.dumps(combined, indent=2) + "\n")
    return 0 if combined["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
