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
CRASH_LOG_COMMAND = ("logcat", "-b", "crash", "-d", "-v", "threadtime")
EVENT_LOG_COMMAND = ("logcat", "-b", "events", "-d", "-v", "threadtime",
                     "am_anr:V", "am_crash:V", "*:S")


def adb(*args: str, timeout: int = 40, check: bool = True, binary: bool = False):
    return subprocess.run(["adb", *args], check=check, timeout=timeout,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                          text=not binary).stdout


def has_app_failure(crash_logs: str, event_logs: str) -> bool:
    """Match the crashed process, not package mentions in another process's stack/reason."""
    process = re.escape(PACKAGE) + r"(?::[^\s,\]<>]+)?"
    crash_process = re.compile(r"\b(?:Process:|Cmdline:|ANR in)\s*" + process + r"(?=\s|,|$)")
    native_process = re.compile(r">>>\s*" + process + r"\s*<<<")
    # API29 ActivityManager events: [userId, pid, processName, flags, ...].
    app_event = re.compile(r"\bam_(?:anr|crash)\s*:\s*\[\s*-?\d+\s*,\s*\d+\s*,\s*"
                           + process + r"\s*,")
    return (any(crash_process.search(line) or native_process.search(line)
                for line in crash_logs.splitlines())
            or any(app_event.search(line) for line in event_logs.splitlines()))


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
            label = " ".join(node.get(attribute, "") for attribute in ("text", "content-desc", "resource-id")).casefold()
            if node.get("enabled", "true") == "true" and self.visible(node) and any(term.casefold() in label for term in terms):
                return node
        return None

    def click(self, node: ET.Element, *, settle: float = 1.2):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds", "")))
        adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
        time.sleep(settle)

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
        # Dedicated buffers retain crashes/ANRs since our initial clear without dumping
        # a growing stream of unrelated main/system logs at every checkpoint.
        crashes = adb(*CRASH_LOG_COMMAND, timeout=20)
        (self.output / "device-crash.txt").write_text(crashes, encoding="utf-8")
        events = adb(*EVENT_LOG_COMMAND, timeout=20)
        (self.output / "device-events.txt").write_text(events, encoding="utf-8")
        if has_app_failure(crashes, events):
            raise RuntimeError("PawHero crash/ANR detected; see device-crash.txt and device-events.txt")

    def home(self):
        adb("shell", "am", "start", "-W", "-f", "0x24000000", "-n", MAIN)
        time.sleep(2)
        self.deny_permissions()
        self.activity("com.example.activitypet.phone.MainActivity")

    def exact_label(self, labels: tuple[str, ...], tree: ET.Element | None = None) -> ET.Element | None:
        """Match navigation labels without confusing World with a longer card title."""
        wanted = {label.casefold() for label in labels}
        root = tree if tree is not None else self.tree()
        matches = [node for node in root.iter("node")
                   if node.get("enabled", "true") == "true" and self.visible(node)
                   and (node.get("text", "").strip().casefold() in wanted
                        or node.get("content-desc", "").strip().casefold() in wanted)]
        # A bottom navigation item wins over an identically named title in the content.
        return max(matches, key=lambda node: int(re.findall(r"-?\d+", node.get("bounds", ""))[3]),
                   default=None)

    def hero_status(self, tree: ET.Element) -> dict:
        pattern = r"village_hero:x=(-?\d+(?:\.\d+)?);y=(-?\d+(?:\.\d+)?);state=([a-z_]+)"
        for node in tree.iter("node"):
            # Test tags are resource IDs; old 0.8 evidence used content descriptions.
            match = (re.search(pattern, node.get("resource-id", ""))
                     or re.search(pattern, node.get("content-desc", "")))
            if match and self.visible(node):
                return {"x": float(match[1]), "y": float(match[2]), "state": match[3]}
        raise RuntimeError("Live village hero position/state is missing from the fresh accessibility tree")

    def forge_sheet(self, tree: ET.Element) -> bool:
        # Checking only the title could mistake the village marker for an opened building.
        return (self.find(("кузница", "forge"), tree) is not None
                and self.find(("стоимость", "cost"), tree) is not None
                and self.find(("текущий бонус", "current bonus"), tree) is not None)

    def wait_village(self, *, forge: bool = False) -> ET.Element:
        deadline = time.monotonic() + 20
        while True:
            root = self.tree()
            if forge and self.forge_sheet(root):
                return root
            if not forge and self.find(("pawhero_village_scene",), root) is not None:
                if self.hero_status(root)["state"] == "idle":
                    return root
            if time.monotonic() >= deadline:
                raise RuntimeError("Village did not reach " + ("the Forge building sheet" if forge else "an idle hero"))
            time.sleep(1)

    @staticmethod
    def moved(first: dict, second: dict) -> bool:
        return (first["x"] - second["x"]) ** 2 + (first["y"] - second["y"]) ** 2 > 25 ** 2

    def village(self):
        world = self.exact_label(("мир", "world"))
        if world is None:
            raise RuntimeError("World bottom-navigation action is not reachable")
        self.click(world)
        root = self.wait_village()
        initial = self.hero_status(root)
        all_places = self.find(("все места деревни", "village destinations"), root)
        if all_places is None:
            raise RuntimeError("Village destinations action is not reachable")
        self.capture("village-01-idle")

        forge = self.find(("village_destination:forge",), root)
        if forge is None:
            raise RuntimeError("The live village Forge marker is not reachable")
        self.click(forge, settle=.15)
        # Interrupt promptly, before screenshot/log capture can consume the walk duration.
        # Reuse the stable header bounds; hierarchy inspection would wait until arrival.
        self.click(all_places, settle=.3)
        time.sleep(5)
        interrupted = self.tree()
        destinations_title = any(
            node.get("text", "").strip().casefold() in {"места убежища", "village destinations"}
            and self.visible(node) for node in interrupted.iter("node"))
        if not destinations_title or self.forge_sheet(interrupted):
            raise RuntimeError("An interrupted walk opened the Forge over the village destinations sheet")
        self.capture("village-interrupted")
        self.step("village-route-interruption", "Destinations sheet stayed open past the cancelled Forge arrival")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)
        root = self.wait_village()
        forge = self.find(("village_destination:forge",), root)
        if forge is None:
            raise RuntimeError("The Forge marker did not return after closing village destinations")
        self.click(forge, settle=.6)
        self.capture("village-02-walking-to-forge", hierarchy=False)
        time.sleep(5)
        self.wait_village(forge=True)
        self.capture("village-03-forge-open")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)
        self.activity("com.example.activitypet.phone.MainActivity")
        root = self.wait_village()
        arrived = self.hero_status(root)
        if not self.moved(initial, arrived):
            raise RuntimeError("Forge opened without the hero moving from its initial position")
        self.step("village-forge-arrival", json.dumps({"from": initial, "to": arrived}))
        self.capture("village-04-return-from-forge")

        scene = self.find(("pawhero_village_scene",), root)
        if scene is None:
            raise RuntimeError("Live village viewport is missing after closing the building")
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", scene.get("bounds", "")))
        # Tap the open central avenue using the scene viewport, never fixed device pixels.
        adb("shell", "input", "tap", str(round(x1 + (x2 - x1) * .50)),
            str(round(y1 + (y2 - y1) * .74)))
        time.sleep(.6)
        self.capture("village-05-ground-walk", hierarchy=False)
        time.sleep(5)
        root = self.wait_village()
        ground = self.hero_status(root)
        if not self.moved(arrived, ground):
            raise RuntimeError("Ground tap did not move the live village hero")
        if self.forge_sheet(root):
            raise RuntimeError("A ground tap unexpectedly opened the Forge sheet")
        self.step("village-ground-arrival", json.dumps({"from": arrived, "to": ground}))
        self.capture("village-06-ground-arrival")

        home = self.exact_label(("главная", "home"), root)
        if home is None:
            raise RuntimeError("Home bottom-navigation action is not reachable from the village")
        self.click(home)
        if self.find(("pawhero",)) is None:
            raise RuntimeError("Home did not return after the village walk")

    def run(self, apk: Path, *, village: bool = False):
        adb("wait-for-device", timeout=90)
        adb("install", "-r", "-t", str(apk), timeout=180)
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "pm", "clear", PACKAGE)
        adb("logcat", "-b", "all", "-c")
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

        if village:
            self.village()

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
            ("device-logcat.txt", ("logcat", "-b", "main", "-b", "system", "-d", "-v", "threadtime",
                                   "-t", "2500", "-m", "2500")),
            ("device-crash.txt", CRASH_LOG_COMMAND),
            ("device-events.txt", EVENT_LOG_COMMAND),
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
    parser.add_argument("--village", action="store_true", help="Also exercise live village walking, Forge arrival and a ground tap")
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Native launch, normal default onboarding, home, Rog entry, survivor entry and pause. No physical integrations or gameplay balance coverage."}
    if args.village:
        report["scope"] += " Live village: walking screenshots, hero displacement, cancellation by destinations sheet, Forge sheet on a later arrival, return and ground-tap movement; no purchase or upgrade is performed."
    smoke = None
    try:
        if not args.apk.is_file():
            raise FileNotFoundError(args.apk)
        smoke = Smoke(args.output)
        smoke.run(args.apk, village=args.village)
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
