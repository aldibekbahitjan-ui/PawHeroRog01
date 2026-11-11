#!/usr/bin/env python3
"""Run fresh portal/collision, world UI, coach/journal and full native baseline checks."""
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


def feature_diagnostic(apk: Path, output: Path, sha: str) -> int:
    """Debug public portal and collision paths after real onboarding; never produce delivery proof."""
    import time
    import traceback

    from android_smoke import PACKAGE, Smoke, adb

    if any(path.exists() for path in (output / "combined-report.json",
                                      output / "diagnostic-report.json",
                                      output / "portal/report.json")):
        raise RuntimeError("Feature diagnostics require fresh output; delivery reports cannot be reused")
    result = {"success": False, "diagnostic_only": True, "delivery_eligible": False,
              "onboarding_success": False, "fresh_portal_collision_success": False,
              "phone_apk_sha256": sha, "apk_build_run": os.environ.get("SOURCE_RUN_ID"),
              "verification_run": os.environ.get("GITHUB_RUN_ID"),
              "scope": "Real default onboarding and public portal and collision paths only; no baseline, storybook or World UI delivery coverage."}
    smoke = Smoke(output / "onboarding")
    try:
        # Repeat the emulator guard immediately before installing/clearing test
        # state. This path never launches a private activity or injects a profile.
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Feature diagnostics may clear only their isolated emulator")
        adb("wait-for-device", timeout=90)
        adb("install", "-r", "-t", str(apk), timeout=180)
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "pm", "clear", PACKAGE)
        adb("logcat", "-b", "all", "-c")
        smoke.home()
        time.sleep(2)
        smoke.capture("01-onboarding")
        if not smoke.click_label(("продолжить", "continue"), scrolls=2):
            raise RuntimeError("First-launch profile confirmation is not visible")
        smoke.deny_permissions()
        time.sleep(1)
        if smoke.find(("pawhero",)) is None:
            raise RuntimeError("Home brand is not visible after onboarding")
        smoke.capture("02-home")
        result["onboarding_success"] = True
        subprocess.run([sys.executable, "tools/portal_collision_smoke.py", "--output",
                        str(output / "portal")], check=True)
        result["fresh_portal_collision_success"] = report(output / "portal/report.json").get("success") is True
        smoke.assert_no_crash()
        result["success"] = result["fresh_portal_collision_success"]
    except Exception as error:
        result["error"] = str(error)
        result["traceback"] = traceback.format_exc()
        print(result["traceback"], file=sys.stderr)
        try:
            smoke.capture("failure")
        except Exception:
            pass
    finally:
        result["onboarding_steps"] = smoke.steps
        smoke.diagnostics()
        (output / "diagnostic-report.json").write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n")
    return 0 if result["success"] else 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--feature-diagnostic-only", action="store_true",
                        help="Debug public portal and collision paths after real onboarding; never produces combined delivery proof")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    prior_reports = (args.output / "combined-report.json", args.output / "diagnostic-report.json",
                     *(args.output / suite / "report.json" for suite in ("baseline", "storybook", "world", "portal")))
    if any(path.exists() for path in prior_reports):
        raise RuntimeError("Fresh native checks cannot reuse existing reports")
    if subprocess.check_output(["adb", "shell", "getprop", "ro.kernel.qemu"]).strip() != b"1":
        raise RuntimeError("Fresh native checks may clear only their isolated emulator")
    with args.apk.open("rb") as stream:
        sha = hashlib.file_digest(stream, "sha256").hexdigest()
    if args.feature_diagnostic_only:
        return feature_diagnostic(args.apk, args.output, sha)
    combined = {"success": False, "baseline_reused": False, "phone_apk_sha256": sha,
                "apk_build_run": os.environ.get("SOURCE_RUN_ID"),
                "verification_run": os.environ.get("GITHUB_RUN_ID")}
    commands = (
        ("baseline", [sys.executable, "tools/android_smoke.py", "--apk", str(args.apk),
                       "--output", str(args.output / "baseline"), "--expected-version-code", "141",
                       "--expected-version-name", "0.14.1-portal-collision", "--village", "--animation", "--product", "--haven"]),
        ("storybook", [sys.executable, "tools/storybook_smoke.py", "--output", str(args.output / "storybook")]),
        ("world", [sys.executable, "tools/world_ui_smoke.py", "--output", str(args.output / "world")]),
        ("portal", [sys.executable, "tools/portal_collision_smoke.py", "--output", str(args.output / "portal")]),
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
        combined["fresh_portal_collision_success"] = report(args.output / "portal/report.json").get("success") is True
        combined["success"] = combined["success"] and all(combined[key] for key in (
            "full_baseline_success", "fresh_storybook_success", "fresh_world_chrome_success", "fresh_portal_collision_success"))
        (args.output / "combined-report.json").write_text(json.dumps(combined, indent=2) + "\n")
    return 0 if combined["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
