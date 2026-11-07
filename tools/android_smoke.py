#!/usr/bin/env python3
"""Small real-device UI smoke, using only adb and Python's standard library.

This records actual app screenshots. It does not exercise Health Connect, camera
pose quality, Wear pairing, AI service, long-run balance or frame rate. Run on an
isolated emulator: the script clears this package's test state before starting.
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.pawhero.rog"
MAIN = f"{PACKAGE}/com.example.activitypet.phone.MainActivity"
ROG = "com.example.activitypet.phone.PawHeroRogActivity"
PORTAL = "com.example.activitypet.phone.SurvivorPortalActivity"


def adb(*args: str, timeout: int = 40, check: bool = True, binary: bool = False):
    return subprocess.run(["adb", *args], check=check, timeout=timeout,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                          text=not binary).stdout


class Smoke:
    def __init__(self, output: Path):
        self.output = output
        self.output.mkdir(parents=True, exist_ok=True)
        self.steps: list[dict] = []
        self.width, self.height = 1080, 1920
        sizes = re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))
        if sizes:
            self.width, self.height = map(int, sizes[-1])

    def step(self, name: str, details: str):
        self.steps.append({"step": name, "details": details})
        print(f"{name}: {details}", flush=True)

    def tree(self) -> ET.Element:
        error = None
        for _ in range(3):
            remote = f"/sdcard/pawhero-smoke-{time.monotonic_ns()}.xml"
            try:
                status = adb("shell", "uiautomator", "dump", "--compressed", remote, timeout=35)
                if "ERROR" in status.upper():
                    raise ValueError(f"Android hierarchy dump failed: {status.strip()}")
                raw = adb("exec-out", "cat", remote)
                return ET.fromstring(raw[raw.index("<?xml"):])
            except (ValueError, ET.ParseError, subprocess.SubprocessError) as exc:
                error = exc
                time.sleep(1)
            finally:
                adb("shell", "rm", "-f", remote, check=False)
        raise RuntimeError(f"Unable to inspect Android accessibility tree: {error}")

    def visible(self, node: ET.Element) -> bool:
        bounds = re.findall(r"-?\d+", node.get("bounds", ""))
        if len(bounds) != 4:
            return False
        x1, y1, x2, y2 = map(int, bounds)
        return x2 > x1 and y2 > y1 and x1 >= 0 and y1 >= 0 and x2 <= self.width and y2 <= self.height

    def find(self, terms: tuple[str, ...], tree: ET.Element | None = None) -> ET.Element | None:
        root = tree if tree is not None else self.tree()
        for node in root.iter("node"):
            label = (node.get("text", "") + " " + node.get("content-desc", "")).casefold()
            if node.get("enabled", "true") == "true" and self.visible(node) and any(term.casefold() in label for term in terms):
                return node
        return None

    def click(self, node: ET.Element):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds", "")))
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(1.2)

    def scroll_up(self):
        adb("shell", "input", "swipe", str(self.width // 2), str(int(self.height * .79)),
            str(self.width // 2), str(int(self.height * .33)), "400")
        time.sleep(.5)

    def click_label(self, terms: tuple[str, ...], *, scrolls: int = 0) -> bool:
        for attempt in range(scrolls + 1):
            node = self.find(terms)
            if node is not None:
                self.click(node)
                return True
            if attempt < scrolls:
                self.scroll_up()
        return False

    def deny_permissions(self):
        # Exercise the app without camera/location/health grants; never enable real services.
        for _ in range(4):
            root = self.tree()
            permission_nodes = [node for node in root.iter("node")
                                if "permissioncontroller" in node.get("package", "")]
            if not permission_nodes:
                return
            node = self.find(("don't allow", "deny", "не разрешать", "отклонить"), root)
            if node is None:
                raise RuntimeError("Unhandled Android permission dialog")
            self.click(node)

    def activity(self, expected: str | None = None):
        activity = adb("shell", "dumpsys", "activity", "activities")
        resumed = "\n".join(line for line in activity.splitlines()
                            if "mResumedActivity" in line or "topResumedActivity" in line)
        if PACKAGE not in resumed or (expected is not None and expected not in resumed):
            raise RuntimeError(f"Unexpected foreground activity: {resumed}")
        return resumed.strip()

    def capture(self, name: str, *, hierarchy: bool = True):
        png = adb("exec-out", "screencap", "-p", binary=True)
        if not png.startswith(b"\x89PNG\r\n\x1a\n"):
            raise RuntimeError("Android screenshot is not a PNG")
        (self.output / f"{name}.png").write_bytes(png)
        if hierarchy:
            ET.ElementTree(self.tree()).write(self.output / f"{name}.xml", encoding="utf-8", xml_declaration=True)
        self.activity()
        self.assert_no_crash()
        self.step(name, "Native screenshot recorded" + (" with fresh accessibility tree" if hierarchy else "; animated screen, hierarchy inspected after pause/navigation"))

    def assert_no_crash(self):
        logs = adb("logcat", "-d", "-v", "threadtime", timeout=30)
        # Crashes from unrelated emulator services must not be attributed to PawHero.
        fatal = re.search(r"FATAL EXCEPTION[^\n]*\n(?:[^\n]*\n){0,4}[^\n]*Process: " + re.escape(PACKAGE), logs)
        if fatal or f"ANR in {PACKAGE}" in logs:
            raise RuntimeError("PawHero crash/ANR detected; see device-logcat.txt")

    def home(self):
        adb("shell", "am", "start", "-W", "-f", "0x24000000", "-n", MAIN)
        time.sleep(2)
        self.deny_permissions()
        self.activity("com.example.activitypet.phone.MainActivity")

    def run(self, apk: Path):
        adb("wait-for-device", timeout=90)
        adb("install", "-r", "-t", str(apk), timeout=180)
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "pm", "clear", PACKAGE)
        adb("logcat", "-c")
        self.home()
        time.sleep(2)
        self.capture("01-onboarding")
        if not self.click_label(("продолжить", "continue"), scrolls=2):
            raise RuntimeError("First-launch profile confirmation is not visible")
        self.deny_permissions()
        time.sleep(1)
        if self.find(("pawhero",)) is None:
            raise RuntimeError("Home brand is not visible after onboarding")
        self.capture("02-home")

        if not self.click_label(("начать путь", "begin your journey", "в поход"), scrolls=2):
            raise RuntimeError("Home journey action is not reachable")
        time.sleep(2)
        self.activity(ROG)
        self.capture("03-rog-entry", hierarchy=False)
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)
        self.home()

        # Find the actual portal navigation through the home UI; no private Activity launches.
        if not self.click_label(("разлом эха", "echo rift"), scrolls=5):
            raise RuntimeError("Survivor gateway is not reachable from home")
        self.activity(PORTAL)
        self.capture("04-portal-lobby")
        if not self.click_label(("открыть портал", "open portal"), scrolls=5):
            raise RuntimeError("Portal start action is not reachable")
        time.sleep(4)
        self.activity(PORTAL)
        self.capture("05-survivor", hierarchy=False)
        # Native Back should pause rather than silently lose the running game.
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)
        self.activity(PORTAL)
        paused_tree = self.tree()
        if (self.find(("продолжить забег",), paused_tree) is None
                or self.find(("волна", "wave"), paused_tree) is None):
            raise RuntimeError("Native Back did not expose a survivor resume action")
        self.capture("06-survivor-paused")
        self.assert_no_crash()

    def diagnostics(self):
        for name, command in (
            ("device-logcat.txt", ("logcat", "-d", "-v", "threadtime")),
            ("device-activity.txt", ("shell", "dumpsys", "activity", "activities")),
            ("device-window.txt", ("shell", "dumpsys", "window", "windows")),
        ):
            try:
                (self.output / name).write_text(adb(*command, check=False), encoding="utf-8")
            except Exception as exc:
                (self.output / name).write_text(str(exc), encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--output", type=Path, default=Path("build/device-smoke"))
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Native launch, normal default onboarding, home, Rog entry, survivor entry and pause. No physical integrations or gameplay balance coverage."}
    smoke = None
    try:
        if not args.apk.is_file():
            raise FileNotFoundError(args.apk)
        smoke = Smoke(args.output)
        smoke.run(args.apk)
        report["success"] = True
    except Exception as exc:
        report["error"] = str(exc)
        report["traceback"] = traceback.format_exc()
        print(report["traceback"], file=sys.stderr)
        if smoke is not None:
            try:
                smoke.capture("failure")
            except Exception:
                pass
    finally:
        if smoke is not None:
            report["steps"] = smoke.steps
            smoke.diagnostics()
        (args.output / "report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return 0 if report["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
