#!/usr/bin/env python3
"""Fresh ordinary onboarding and retained Home/village/Rog Android regressions.

The old survivor wave lobby is intentionally not exercised here: expedition_smoke
checks the new public survivor route separately. No app state is injected.
"""
from __future__ import annotations
import argparse
import json
import time
import traceback
from pathlib import Path
from android_smoke import JOURNEY_ACTIONS, PACKAGE, ROG, Smoke, adb

VERSION_CODE = 150
VERSION_NAME = "0.15.0-expeditions"


def onboarding(smoke: Smoke, apk: Path):
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
        raise RuntimeError("Only the isolated Android emulator may be installed/cleared")
    if not apk.is_file():
        raise FileNotFoundError(apk)
    adb("wait-for-device", timeout=90)
    adb("install", "-r", "-t", str(apk), timeout=180)
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "pm", "clear", PACKAGE)
    adb("logcat", "-b", "all", "-c")
    smoke.home()
    time.sleep(2)
    smoke.capture("01-onboarding")
    if not smoke.click_label(("продолжить", "continue"), scrolls=2):
        raise RuntimeError("Actual default onboarding confirmation is missing")
    smoke.deny_permissions()
    if smoke.find(("pawhero",)) is None:
        raise RuntimeError("Home brand did not appear after ordinary onboarding")
    smoke.capture("02-home")
    smoke.step("ordinary-onboarding", "Actual profile confirmation and denied optional permissions; no injected profile or rewards")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--onboarding-only", action="store_true")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    result = {"success": False, "package": PACKAGE, "steps": [], "onboarding_only": args.onboarding_only,
              "scope": "Fresh public onboarding; full mode also verifies Home water/settings persistence, village NPC/routes/bridge, Rog entry/facing/attack/pause/process restoration. New survivor expedition is tested separately. No physical health/camera/Wear/live-AI/FPS/balance certification."}
    smoke = None
    try:
        smoke = Smoke(args.output)
        onboarding(smoke, args.apk)
        if not args.onboarding_only:
            smoke.product(haven=True, expected_code=VERSION_CODE, expected_name=VERSION_NAME)
            smoke.village(haven=True)
            if not smoke.click_label(JOURNEY_ACTIONS, scrolls=5):
                raise RuntimeError("Actual Home journey entry is missing")
            time.sleep(2)
            smoke.activity(ROG)
            smoke.capture("03-rog-entry", hierarchy=False)
            smoke.rog_animation(checkpoint=True)
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(.4)
            smoke.home()
        smoke.assert_no_crash()
        result["success"] = True
    except Exception as error:
        result["error"] = str(error)
        result["traceback"] = traceback.format_exc()
        print(result["traceback"], flush=True)
        if smoke is not None:
            try:
                smoke.capture("failure")
            except Exception:
                pass
    finally:
        if smoke is not None:
            result["steps"] = smoke.steps
            smoke.diagnostics()
        (args.output / "report.json").write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n")
    return 0 if result["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
