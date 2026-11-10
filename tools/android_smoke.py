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
from ui_viewport import center_in_scroll_viewport, scroll_gesture

# Prefer the stable native control ID; retain labels for earlier app versions.
JOURNEY_ACTIONS = ("storybook_home_journey", "продолжить путь", "continue your journey",
                   "начать путь", "begin your journey", "в поход")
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


def rog_actor_facings(tree: ET.Element) -> dict[str, dict]:
    """Read actual sprite presentation tags; facing never comes from spoken labels."""
    actors = {}
    pattern = re.compile(r"rog_actor_(hero|enemy_[^:]+):facing=(left|right)(?:;.*)?")
    for node in tree.iter("node"):
        match = pattern.fullmatch(node.get("resource-id", ""))
        if match:
            bounds = re.findall(r"-?\d+", node.get("bounds", ""))
            if len(bounds) == 4:
                area = list(map(int, bounds))
                if area[2] > area[0] and area[3] > area[1] and min(area) >= 0:
                    actors[match[1]] = {"facing": match[2], "bounds": area}
    return actors


def assert_opposing_rog_facings(actors: dict[str, dict]) -> None:
    hero = actors.get("hero")
    enemies = [actor for key, actor in actors.items() if key.startswith("enemy_")]
    if hero is None or not enemies:
        raise RuntimeError("Rog combat sprite facing tags are missing")
    if hero["facing"] != "right" or any(enemy["facing"] != "left" for enemy in enemies):
        raise RuntimeError("Rog fox/enemies are not facing each other")
    hero_center = (hero["bounds"][0] + hero["bounds"][2]) / 2
    if any((enemy["bounds"][0] + enemy["bounds"][2]) / 2 <= hero_center for enemy in enemies):
        raise RuntimeError("Rog facing tags contradict the visible left/right actor positions")


def water_progress(tree: ET.Element) -> tuple[int, int]:
    """Read the actual Home hydration value, never unrelated numbers or test IDs."""
    for node in tree.iter("node"):
        if node.get("resource-id", "") != "product_water_value":
            continue
        text = " ".join(child.get("text", "") for child in node.iter("node"))
        match = re.search(r"(?<!\d)(\d+)\s*/\s*(\d+)(?!\d)", text)
        if match:
            amount, target = map(int, match.groups())
            if amount >= 0 and target > 0:
                return amount, target
    raise RuntimeError("Home water amount/goal is missing from the actual hydration value")


def haven_actor_positions(tree: ET.Element) -> dict[str, dict]:
    """Actor world positions are snapshot semantics of the actual Canvas simulation."""
    result = {}
    pattern = re.compile(r"haven_npc:(rabbit|badger|owl|raccoon);x=(-?\d+(?:\.\d+)?);y=(-?\d+(?:\.\d+)?);state=(walk|idle)")
    for node in tree.iter("node"):
        match = pattern.fullmatch(node.get("resource-id", ""))
        if match:
            x, y = float(match[2]), float(match[3])
            if not (90 <= x <= 910 and 150 <= y <= 1270):
                raise RuntimeError("Haven resident position is outside the playable world")
            result[match[1]] = {"x": x, "y": y, "state": match[4]}
    return result


def haven_view(tree: ET.Element) -> tuple[float, float, float]:
    pattern = re.compile(r"haven_view:scale=(\d+(?:\.\d+)?);cx=(-?\d+(?:\.\d+)?);cy=(-?\d+(?:\.\d+)?)")
    for node in tree.iter("node"):
        match = pattern.fullmatch(node.get("resource-id", ""))
        if match:
            scale, cx, cy = map(float, match.groups())
            if not (.01 <= scale <= 10 and 0 <= cx <= 1000 and 0 <= cy <= 1400):
                raise RuntimeError("Invalid Haven viewport transform")
            return scale, cx, cy
    raise RuntimeError("Haven actual camera transform is missing")


def in_haven_water(point: dict) -> bool:
    return (815 <= point["y"] <= 935 and
            (90 <= point["x"] <= 435 or 565 <= point["x"] <= 910))


def immersive_confirmation(tree: ET.Element) -> ET.Element | None:
    """Android's one-time fullscreen education overlay, never an app permission."""
    system = [node for node in tree.iter("node")
              if node.get("package") in {"android", "com.android.systemui"}]
    labels = " ".join(node.get("text", "").casefold() for node in system)
    if not any(term in labels for term in ("viewing full screen", "полноэкранн", "полный экран")):
        return None
    return next((node for node in system
                 if node.get("text", "").strip().casefold() in {"got it", "понятно"}
                 and node.get("enabled", "true") == "true"), None)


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
        for _ in range(5):
            remote = f"/sdcard/pawhero-smoke-{time.monotonic_ns()}.xml"
            try:
                status = adb("shell", "uiautomator", "dump", "--compressed", remote, timeout=35)
                if "ERROR" in status.upper():
                    raise ValueError(f"Android hierarchy dump failed: {status.strip()}")
                raw = adb("exec-out", "cat", remote)
                start = raw.find("<?xml")
                if start < 0:
                    raise ValueError("Android did not return a fresh XML hierarchy")
                root = ET.fromstring(raw[start:])
                confirmation = immersive_confirmation(root)
                if confirmation is not None and self.visible(confirmation):
                    self.click(confirmation, settle=.6)
                    self.step("android-fullscreen-tip", "Acknowledged the system fullscreen education overlay")
                    error = ValueError("Fullscreen overlay dismissed; waiting for fresh app hierarchy")
                    continue
                return root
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
            if node.get("enabled", "true") == "true" and self.visible(node) and center_in_scroll_viewport(root, node, self.width, self.height) and any(term.casefold() in label for term in terms):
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

    def haven_overview(self, root: ET.Element) -> ET.Element:
        overview = self.find(("показать всю деревню", "show village"), root)
        if overview is None:
            raise RuntimeError("Haven overview action is not reachable")
        before = self.hero_status(root)
        self.click(overview, settle=.5)
        root = self.wait_village()
        if self.moved(before, self.hero_status(root)):
            raise RuntimeError("Haven overview moved the hero instead of only the camera")
        return root

    def tap_haven_world(self, root: ET.Element, world_x: float, world_y: float):
        """Convert the actual camera model to a normal on-screen ground tap."""
        for attempt in range(2):
            scene = self.find(("pawhero_village_scene",), root)
            if scene is None:
                raise RuntimeError("Haven viewport is missing before a ground tap")
            left, top, right, bottom = map(int, re.findall(r"-?\d+", scene.get("bounds", "")))
            scale, cx, cy = haven_view(root)
            x = left + (right - left) / 2 + (world_x - cx) * scale
            y = top + (bottom - top) / 2 + (world_y - cy) * scale
            if left + 5 < x < right - 5 and top + 5 < y < bottom - 5:
                adb("shell", "input", "tap", str(round(x)), str(round(y)))
                return
            if attempt == 0:
                root = self.haven_overview(root)
        raise RuntimeError("The requested Haven ground point is outside the visible overview")

    def optional_haven_clip(self):
        """Original Android recording of the living world, never a generated animation."""
        remote = f"/sdcard/pawhero-haven-{time.monotonic_ns()}.mp4"
        destination = self.output / "haven-living-world.mp4"
        process = None
        try:
            process = subprocess.Popen(
                ["adb", "shell", "screenrecord", "--size", "720x1280", "--bit-rate", "1200000",
                 "--time-limit", "8", remote], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            process.wait(timeout=15)
            if process.returncode == 0:
                adb("pull", remote, str(destination), timeout=35)
                with destination.open("rb") as stream:
                    header = stream.read(8)
                if destination.stat().st_size > 1024 and header[4:8] == b"ftyp":
                    self.step("haven-native-clip", "8-second native living-world recording saved; no FPS claim")
                else:
                    self.step("haven-native-clip", "Optional encoder output unusable; resident/navigation checks remain required")
            else:
                self.step("haven-native-clip", "Optional Android encoder unavailable; resident/navigation checks remain required")
        except (OSError, subprocess.SubprocessError) as exc:
            self.step("haven-native-clip", f"Optional recording unavailable: {type(exc).__name__}; core checks remain required")
        finally:
            if process is not None and process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=3)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=3)
            adb("shell", "rm", "-f", remote, check=False)
        self.activity("com.example.activitypet.phone.MainActivity")
        self.assert_no_crash()

    def haven(self, root: ET.Element):
        root = self.haven_overview(root)
        first = haven_actor_positions(root)
        wanted = {"rabbit", "badger", "owl", "raccoon"}
        if set(first) != wanted:
            raise RuntimeError("The four actual Haven residents are not exposed in the scene")
        moved = {}
        # Snapshot semantics update slowly for accessibility; Canvas actors move continuously.
        for _ in range(6):
            time.sleep(3.2)
            root = self.tree()
            current = haven_actor_positions(root)
            if set(current) != wanted:
                raise RuntimeError("A Haven resident disappeared while the scene was active")
            moved.update({key: {"from": first[key], "to": current[key]} for key in wanted
                          if self.moved(first[key], current[key])})
            if set(moved) == wanted:
                break
        if set(moved) != wanted:
            raise RuntimeError("Not all four actual Haven residents moved during the bounded observation window")
        self.step("haven-resident-movement", json.dumps(moved))
        self.capture("haven-01-living-overview")

        all_places = self.find(("все места деревни", "village destinations"), root)
        if all_places is None:
            raise RuntimeError("Haven destinations action is missing")
        self.click(all_places, settle=.4)
        frozen_tree = self.tree()
        def frozen_tag(tree: ET.Element) -> str:
            tags = [node.get("resource-id", "") for node in tree.iter("node")
                    if node.get("resource-id", "").startswith("haven_paused_state:t=")]
            if len(tags) != 1 or any(key + "=" not in tags[0] for key in wanted):
                raise RuntimeError("Haven destinations do not expose the actual paused world snapshot")
            return tags[0]
        frozen = frozen_tag(frozen_tree)
        time.sleep(2)
        if frozen_tag(self.tree()) != frozen:
            raise RuntimeError("Haven world clock/residents advanced behind the destinations sheet")
        self.capture("haven-02-world-paused")
        self.step("haven-world-pause", "Actual world clock and all resident positions stayed unchanged behind destinations")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.5)
        root = self.wait_village()

        rabbit = self.find(("haven_npc:rabbit;",), root)
        if rabbit is None:
            root = self.haven_overview(root)
            rabbit = self.find(("haven_npc:rabbit;",), root)
        if rabbit is None:
            raise RuntimeError("The rabbit resident interaction is not reachable in overview")
        before_talk = self.hero_status(root)
        self.click(rabbit, settle=.5)
        deadline = time.monotonic() + 18
        while True:
            root = self.tree()
            if self.find(("haven_npc_dialogue",), root) is not None:
                break
            if time.monotonic() >= deadline:
                raise RuntimeError("Walking to a resident did not open a real dialogue bubble")
            time.sleep(.7)
        self.capture("haven-03-resident-dialogue")
        close = self.find(("haven_npc_dialogue_close",), root)
        if close is None:
            raise RuntimeError("Resident dialogue close action is missing")
        self.click(close, settle=.5)
        root = self.wait_village()
        # The real dialogue card can cover the hero's tiny accessibility marker.
        # Read position after closing it, when the scene is exposed again; require
        # the same actual approach rather than inspecting an occluded Canvas actor.
        after_talk = self.hero_status(root)
        if not self.moved(before_talk, after_talk):
            raise RuntimeError("Resident dialogue opened without the hero approaching from the courtyard")
        self.capture("haven-03b-resident-approach")
        self.step("haven-resident-dialogue", "Normal resident tap, hero approach and dialogue close succeeded without a reward action")

        # Blocked water input must snap to a real reachable bank, never place the hero in water.
        root = self.haven_overview(root)
        before_water = self.hero_status(root)
        self.tap_haven_world(root, 120, 875)
        root = self.wait_village()
        bank = self.hero_status(root)
        if in_haven_water(bank) or not self.moved(before_water, bank):
            raise RuntimeError("A normal blocked-water tap did not move the Haven hero to a safe bank")
        self.capture("haven-04-water-bank")
        self.step("haven-water-snap", json.dumps(bank))
        self.tap_haven_world(root, 500, 1080)
        root = self.wait_village()
        spawn = self.hero_status(root)
        if abs(spawn["x"] - 500) > 20 or abs(spawn["y"] - 1080) > 20:
            raise RuntimeError("Haven ground navigation did not return to the lower-bank courtyard")
        self.capture("haven-05-lower-courtyard")
        self.optional_haven_clip()

    def village(self, *, haven: bool = False):
        world = self.exact_label(("мир", "world"))
        if world is None:
            raise RuntimeError("World bottom-navigation action is not reachable")
        self.click(world)
        root = self.wait_village()
        if haven:
            self.haven(root)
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
        if any(node.get("resource-id") == "world_destinations" for node in root.iter("node")):
            # A wandering resident can overlap the house's Canvas touch target.
            # The real destinations row invokes the same walk/arrival action.
            second_start = self.hero_status(root)
            destinations = self.find(("world_destinations",), root)
            if (destinations is None or destinations.get("resource-id") != "world_destinations"
                    or destinations.get("clickable") != "true"):
                raise RuntimeError("World destinations control is not reachable before the Forge route")
            self.click(destinations, settle=.5)
            root = self.tree()
            forge = self.find(("world_destination_list_forge",), root)
            if (forge is None or forge.get("resource-id") != "world_destination_list_forge"
                    or forge.get("clickable") != "true"):
                raise RuntimeError("The exact Forge destinations row is not reachable")
            self.capture("village-forge-route-selection")
        else:
            # Keep the original house-marker route for earlier app versions.
            forge = self.find(("village_destination:forge",), root)
            if forge is None:
                # Following even a short interrupted walk can move the Forge above
                # the clip. The player overview control changes only the camera.
                overview = self.find(("показать всю деревню", "show village"), root)
                if overview is None:
                    raise RuntimeError("Village overview is not reachable after cancelling a route")
                before_overview = self.hero_status(root)
                self.click(overview, settle=.6)
                root = self.wait_village()
                if self.moved(before_overview, self.hero_status(root)):
                    raise RuntimeError("Village overview unexpectedly moved the hero")
                forge = self.find(("village_destination:forge",), root)
            if forge is None:
                raise RuntimeError("The Forge marker did not return after closing village destinations")
            second_start = self.hero_status(root)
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
        if not self.moved(initial, arrived) or not self.moved(second_start, arrived):
            raise RuntimeError("Forge opened without the hero moving from its initial position")
        self.step("village-forge-arrival", json.dumps({"from": initial, "to": arrived}))
        self.capture("village-04-return-from-forge")

        scene = self.find(("pawhero_village_scene",), root)
        if scene is None:
            raise RuntimeError("Live village viewport is missing after closing the building")
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", scene.get("bounds", "")))
        # Haven has real banks/water; select an actual safe world point across the bridge.
        if haven:
            self.tap_haven_world(root, 500, 1080)
        else:
            adb("shell", "input", "tap", str(round(x1 + (x2 - x1) * .50)),
                str(round(y1 + (y2 - y1) * .74)))
        time.sleep(.6)
        self.capture("village-05-ground-walk", hierarchy=False)
        time.sleep(5)
        root = self.wait_village()
        ground = self.hero_status(root)
        if not self.moved(arrived, ground):
            raise RuntimeError("Ground tap did not move the live village hero")
        if haven and (arrived["y"] >= 815 or ground["y"] <= 935 or in_haven_water(ground)):
            raise RuntimeError("Haven Forge/ground walk did not cross between the actual stream banks")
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

    def rog_event(self, tree: ET.Element) -> str:
        for node in tree.iter("node"):
            tag = node.get("resource-id", "")
            if tag.startswith("rog_combat_event:"):
                return tag
        raise RuntimeError("The paused Rog combat event tag is missing")

    def handle_rog_optional(self, root: ET.Element) -> bool:
        # These are normal UI decisions on the fresh test profile, with no purchases.
        pick = self.find(("rog_skill_pick_0",), root)
        if pick is not None:
            self.click(pick)
            return True
        titles = {re.sub(r"^[^\w]+", "", n.get("text", "").strip().casefold()).rstrip("! .")
                  for n in root.iter("node")}
        choices = (
            ("основной навык", ("взять",)),
            ("обязательное улучшение", ("взять",)),
            ("бонусное испытание", ("пропустить без штрафа",)),
            ("неизвестный портал", ("пройти мимо",)),
            ("магазин навыков", ("закрыть",)),
            ("эликсир", ("+12 max hp", "восстановить 40%")),
            ("победа", ("продолжить",)),
        )
        for heading, labels in choices:
            if heading in titles:
                action = self.find(labels, root)
                if action is None:
                    raise RuntimeError(f"Rog modal action is not reachable: {heading}")
                self.click(action)
                return True
        return False

    def optional_rog_clip(self, resume: ET.Element):
        """Save a short actual Android recording; unsupported encoders do not waive UI checks."""
        remote = f"/sdcard/pawhero-rog-animation-{time.monotonic_ns()}.mp4"
        destination = self.output / "rog-animation.mp4"
        command = ["adb", "shell", "screenrecord", "--size", "720x1280", "--bit-rate", "1200000",
                   "--time-limit", "12", remote]
        process = None
        try:
            process = subprocess.Popen(command, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            time.sleep(.25)
            self.click(resume, settle=.3)
            # Native recording captures continuous frames; no hierarchy request during playback.
            process.wait(timeout=18)
            if process.returncode == 0:
                adb("pull", remote, str(destination), timeout=35)
                with destination.open("rb") as stream:
                    header = stream.read(8)
                if destination.stat().st_size > 1024 and header[4:8] == b"ftyp":
                    self.step("rog-animation-clip", "12-second native screen recording saved; no FPS claim")
                else:
                    self.step("rog-animation-clip", "Optional encoder output was unusable; facing and action checks remain required")
            else:
                self.step("rog-animation-clip", "Optional Android encoder unavailable; facing and action checks passed separately")
        except (OSError, subprocess.SubprocessError) as exc:
            self.step("rog-animation-clip", f"Optional recording unavailable: {type(exc).__name__}; core checks remain required")
        finally:
            if process is not None and process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=3)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=3)
            adb("shell", "rm", "-f", remote, check=False)
        self.activity(ROG)
        self.assert_no_crash()

    def reach_paused_rog_combat(self, root: ET.Element, rolls: int) -> tuple[ET.Element, int]:
        """Use normal board decisions, sharing one twelve-roll bound across encounters."""
        for _ in range(36):
            if self.find(("rog_combat_arena",), root) is not None:
                resume = self.find(("rog_combat_resume",), root)
                if resume is None:
                    pause = self.find(("rog_combat_pause",), root)
                    if pause is None:
                        raise RuntimeError("Rog combat has no reachable pause control")
                    self.click(pause, settle=0)
                    root = self.tree()
                if self.find(("rog_combat_resume",), root) is not None:
                    return root, rolls
                # A short encounter may have reached its real victory screen
                # before the pause control could be delivered; inspect that UI.
                continue
            if self.handle_rog_optional(root):
                root = self.tree()
                continue
            roll = self.find(("rog_board_roll", "бросить 2 кубика"), root)
            if roll is None:
                raise RuntimeError("No normal Rog board roll or optional modal action is reachable")
            if rolls >= 12:
                raise RuntimeError("Rog combat was not reached after 12 normal board rolls")
            self.click(roll, settle=.3)
            rolls += 1
            if rolls == 1:
                self.capture("rog-board-walking", hierarchy=False)
            # P is an idempotent normal pause shortcut and has no effect on the board.
            # Pause as soon as combat starts rather than letting a short battle finish
            # while a hierarchy dump waits for idle. Repeated P never resumes a battle.
            for _ in range(18):
                adb("shell", "input", "keyevent", "KEYCODE_P")
                time.sleep(.15)
            root = self.tree()
        raise RuntimeError("Rog navigation did not reach combat within the bounded UI decisions")

    def rog_animation(self, *, checkpoint: bool = False):
        """Require real opposing actors, persistence, a frozen event and an attack/cast."""
        self.activity(ROG)
        root, rolls = self.reach_paused_rog_combat(self.tree(), 0)

        if self.find(("rog_combat_resume",), root) is None:
            raise RuntimeError("Rog keyboard pause did not expose the resume control")
        actors = rog_actor_facings(root)
        assert_opposing_rog_facings(actors)
        self.step("rog-facing", json.dumps({"board_rolls": rolls, "actors": actors}))
        self.capture("rog-combat-facing")
        frozen = self.rog_event(root)
        if checkpoint:
            # Let normal lifecycle persistence finish, then kill the actual process.
            # Re-enter through Home; never inject a checkpoint or launch a private Activity.
            adb("shell", "input", "keyevent", "KEYCODE_HOME")
            time.sleep(1)
            adb("shell", "am", "force-stop", PACKAGE)
            self.home()
            if not self.click_label(JOURNEY_ACTIONS, scrolls=5):
                raise RuntimeError("Home journey action is not reachable after the Rog process restart")
            time.sleep(1)
            self.activity(ROG)
            root = self.tree()
            if (self.find(("rog_combat_resume",), root) is None
                    or self.rog_event(root) != frozen):
                raise RuntimeError("Rog checkpoint did not restore the same paused combat event after process death")
            restored_actors = rog_actor_facings(root)
            assert_opposing_rog_facings(restored_actors)
            if set(restored_actors) != set(actors):
                raise RuntimeError("Rog checkpoint restored different visible actors")
            self.capture("rog-checkpoint-restored")
            self.step("rog-process-persistence", "Normal Home re-entry restored the same paused event and actors after force-stop")
        adb("shell", "input", "keyevent", "KEYCODE_P")
        time.sleep(.7)
        root = self.tree()
        if self.rog_event(root) != frozen:
            raise RuntimeError("Paused Rog combat kept advancing its visual event timeline")
        # A checkpoint can be in the final HIT of a short legitimate battle.
        # A victory is not an attack sample: continue through normal UI and try
        # another real encounter, while still requiring ATTACK/CAST to pass.
        attack_observed = False
        for encounter in range(1, 4):
            for sample in range(24):
                event_present = any(node.get("resource-id", "").startswith("rog_combat_event:")
                                    for node in root.iter("node"))
                if not event_present:
                    titles = {re.sub(r"^[^\w]+", "", n.get("text", "").strip().casefold()).rstrip("! .")
                              for n in root.iter("node")}
                    if "победа" not in titles:
                        raise RuntimeError("Rog attack probe lost combat without a normal victory screen")
                    self.capture(f"rog-attack-victory-{encounter}")
                    self.step("rog-attack-probe-victory", json.dumps({"encounter": encounter,
                              "board_rolls": rolls, "attack_observed": False,
                              "details": "Real victory will be continued normally; it does not satisfy the attack check"}))
                    if encounter == 3:
                        raise RuntimeError("No attack/cast observed in three normal Rog encounters")
                    # The same helper clicks actual Victory Continue / skill
                    # choices and the dice. It never creates a run or checkpoint.
                    root, rolls = self.reach_paused_rog_combat(root, rolls)
                    assert_opposing_rog_facings(rog_actor_facings(root))
                    self.capture(f"rog-probe-encounter-{encounter + 1}")
                    break
                event = self.rog_event(root)
                if re.search(r"action=(?:ATTACK|CAST)(?:;|$)", event, re.IGNORECASE):
                    attack_observed = True
                    break
                resume = self.find(("rog_combat_resume",), root)
                if resume is None:
                    raise RuntimeError("Rog resume action is not reachable between attack samples")
                # Pause immediately after the actual resume tap. A .22s settle
                # plus adb latency can consume the entire remainder of an event.
                # An IDLE turn has a normal 180ms resolution delay, which
                # restarts if paused too early; let that delay complete once.
                settle = .20 if re.search(r"action=IDLE(?:;|$)", event, re.IGNORECASE) else 0
                self.click(resume, settle=settle)
                adb("shell", "input", "keyevent", "KEYCODE_P")
                time.sleep(.05)
                root = self.tree()
            else:
                raise RuntimeError("No attack/cast presentation observed in 24 real Rog samples")
            if attack_observed:
                break
        if not attack_observed:
            raise RuntimeError("No attack/cast presentation was observed in real Rog combat")
        assert_opposing_rog_facings(rog_actor_facings(root))
        self.step("rog-attack-presentation", self.rog_event(root))
        self.capture("rog-combat-attack")
        resume = self.find(("rog_combat_resume",), root)
        if resume is None:
            raise RuntimeError("Rog resume action missing after attack presentation check")
        self.optional_rog_clip(resume)

    def scroll_find(self, terms: tuple[str, ...], *, toward_top: bool = False, attempts: int = 6,
                    require_scroll_clearance: bool = False) -> tuple[ET.Element, ET.Element]:
        for attempt in range(attempts + 1):
            root = self.tree()
            node = self.find(terms, root)
            if node is not None and (not require_scroll_clearance or center_in_scroll_viewport(
                    root, node, self.width, self.height, require_scroll_clearance=True)):
                return node, root
            if attempt < attempts:
                gesture = scroll_gesture(root, self.width, self.height, toward_top)
                adb("shell", "input", "swipe", *(str(v) for v in gesture["from"] + gesture["to"]), "400")
                time.sleep(.5)
        raise RuntimeError("Product UI action is not reachable: " + ", ".join(terms))

    def hide_keyboard(self):
        state = adb("shell", "dumpsys", "input_method", timeout=25)
        if re.search(r"\b(?:mInputShown|mIsInputViewShown|isInputViewShown)=true\b", state):
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(.4)

    def product(self, *, haven: bool = False, expected_code: int | None = None, expected_name: str | None = None):
        """Exercise real manual hydration and a saved goal on the isolated fresh profile."""
        package = adb("shell", "dumpsys", "package", PACKAGE)
        code, version = (110, "0.11.0-haven") if haven else (100, "0.10.0-product")
        code = expected_code if expected_code is not None else code
        version = expected_name if expected_name is not None else version
        if (re.search(r"\bversionCode=" + str(code) + r"\b", package) is None
                or re.search(r"(?m)^\s*versionName=" + re.escape(version) + r"\s*$", package) is None):
            raise RuntimeError(f"Product check requires the actual {code} / {version} APK")
        _, root = self.scroll_find(("product_water_value",))
        before, old_goal = water_progress(root)
        # A readable value can be visible while its button is below the list clip.
        # Scroll to the actual enabled action before tapping, never through navigation.
        add, _ = self.scroll_find(("product_water_add_250",))
        self.click(add, settle=.7)
        _, root = self.scroll_find(("product_water_value",))
        amount, current_goal = water_progress(root)
        if amount != before + 250 or current_goal != old_goal:
            raise RuntimeError(f"Manual water entry did not add exactly 250 ml: {before}/{old_goal} -> {amount}/{current_goal}")
        self.capture("product-01-water-added")

        settings, _ = self.scroll_find(("product_settings_open",), toward_top=True,
                                       require_scroll_clearance=True)
        self.capture("product-settings-ready")
        self.click(settings, settle=.6)
        root = self.tree()
        if self.find(("product_settings_screen",), root) is None:
            raise RuntimeError("The product settings screen did not open")
        field, _ = self.scroll_find(("product_goal_water",))
        new_goal = 2250 if old_goal != 2250 else 2500
        self.click(field, settle=.4)
        # Edit through normal Android text input; no repository writes or fake health values.
        adb("shell", "input", "keyevent", "KEYCODE_MOVE_END", *("KEYCODE_DEL",) * 16)
        adb("shell", "input", "text", str(new_goal))
        time.sleep(.4)
        self.hide_keyboard()
        save, _ = self.scroll_find(("product_goals_save",))
        self.click(save, settle=.7)
        self.capture("product-02-settings-saved")
        root = self.tree()
        if self.find(("product_settings_screen",), root) is not None:
            back = self.find(("product_settings_back",), root)
            if back is None:
                back, _ = self.scroll_find(("product_settings_back",), toward_top=True)
            self.click(back, settle=.7)
        _, root = self.scroll_find(("product_water_value",))
        if water_progress(root) != (amount, new_goal):
            raise RuntimeError("Saved manual hydration goal is not reflected on Home")
        self.capture("product-03-goal-on-home")

        adb("shell", "am", "force-stop", PACKAGE)
        self.home()
        _, root = self.scroll_find(("product_water_value",))
        if water_progress(root) != (amount, new_goal):
            raise RuntimeError("Water entry or daily goal did not persist after a real process restart")
        self.capture("product-04-restarted-progress")
        self.step("product-water-persistence", json.dumps({"before_ml": before, "after_ml": amount,
                  "old_goal_ml": old_goal, "saved_goal_ml": new_goal}))
        # Restore the Home entry point before the existing village and game checks.
        self.scroll_find(("product_settings_open",), toward_top=True)

    def run(self, apk: Path, *, village: bool = False, animation: bool = False, product: bool = False, haven: bool = False, expected_code: int | None = None, expected_name: str | None = None):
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

        if product or haven:
            self.product(haven=haven, expected_code=expected_code, expected_name=expected_name)

        if village or haven:
            self.village(haven=haven)

        if not self.click_label(JOURNEY_ACTIONS, scrolls=5):
            raise RuntimeError("Home journey action is not reachable")
        time.sleep(2)
        self.activity(ROG)
        self.capture("03-rog-entry", hierarchy=False)
        if animation:
            self.rog_animation(checkpoint=product or haven)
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
    parser.add_argument("--animation", action="store_true", help="Also enter actual Rog combat, verify facing and pause an attack presentation")
    parser.add_argument("--product", action="store_true", help="Also verify real hydration entry, settings goals and persistence across a process restart")
    parser.add_argument("--haven", action="store_true", help="Also verify the actual 0.11 Haven residents, pause, dialogue and stream/bridge navigation")
    parser.add_argument("--expected-version-code", type=int, default=None)
    parser.add_argument("--expected-version-name", default=None)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Native launch, normal default onboarding, home, Rog entry, survivor entry and pause. No physical integrations or gameplay balance coverage."}
    if args.village:
        report["scope"] += " Live village: walking screenshots, hero displacement, cancellation by destinations sheet, Forge sheet on a later arrival, return and ground-tap movement; no purchase or upgrade is performed."
    if args.animation:
        report["scope"] += " Animation: normal Rog skill/dice navigation into combat, opposing sprite facing, paused event freeze, attack/cast presentation and optional native recording. No frame-rate or AAA-quality certification."
    if args.product or args.haven:
        report["scope"] += " Product: actual version " + (str(args.expected_version_code) + " / " + args.expected_version_name if args.expected_version_code is not None and args.expected_version_name is not None else ("110 / 0.11.0-haven" if args.haven else "100 / 0.10.0-product")) + ", manual +250 ml water entry, editable daily hydration goal, Home update and persistence after force-stop/restart; no health provider data is fabricated. With --animation, the same paused Rog combat event and actors must also restore after normal Home re-entry following process death."
    if args.haven:
        report["scope"] += " Haven: actual NPC displacement, world freeze in destinations, resident conversation, blocked water tap and safe bank-to-bank bridge walking; optional original Android village clip, no FPS claim."
    smoke = None
    try:
        if not args.apk.is_file():
            raise FileNotFoundError(args.apk)
        smoke = Smoke(args.output)
        smoke.run(args.apk, village=args.village, animation=args.animation, product=args.product, haven=args.haven, expected_code=args.expected_version_code, expected_name=args.expected_version_name)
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
