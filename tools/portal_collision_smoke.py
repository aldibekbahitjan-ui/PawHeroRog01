#!/usr/bin/env python3
"""Exercise the real World portal chooser and normal Survivor solid movement.

Run after normal onboarding on an isolated emulator. The tool never writes app
state, grants health/resources, launches private activities or enables test mode.
Screenshots are captured on the device and Back is sent before transferring the
PNG, so slow diagnostics cannot leave a live duel advancing in the background.
"""
from __future__ import annotations

import argparse
import json
import math
import re
import sys
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

from android_smoke import PACKAGE, PORTAL, ROG, adb
from survivor_world_smoke import (SurvivorWorldSmoke, economic_snapshot,
                                  settled_economic_snapshot, snapshot_digest)
from ui_viewport import center_in_scroll_viewport


def finite(value: str) -> float:
    try:
        result = float(value)
    except (TypeError, ValueError) as error:
        raise RuntimeError("Actual collision metadata is not numeric") from error
    if not math.isfinite(result):
        raise RuntimeError("Actual collision metadata is not finite")
    return result


def read_tag(root: ET.Element, prefix: str) -> dict[str, str]:
    tags = [n.get("resource-id", "") for n in root.iter("node")
            if n.get("resource-id", "").startswith(prefix)]
    if len(tags) != 1:
        raise RuntimeError("Expected unique actual state: " + prefix)
    return dict(part.split("=", 1) for part in tags[0].removeprefix(prefix).split(";") if "=" in part)


def touch_center(node: ET.Element, width: int, height: int) -> tuple[int, int]:
    values = re.findall(r"-?\d+", node.get("bounds", ""))
    if len(values) != 4:
        raise RuntimeError("Actual control bounds are missing")
    left, top, right, bottom = map(int, values)
    if not (0 <= left < right <= width and 0 <= top < bottom <= height):
        raise RuntimeError("Actual control is clipped outside the viewport")
    return (left + right) // 2, (top + bottom) // 2


def arena_state(root: ET.Element) -> dict[str, str]:
    fields = read_tag(root, "survivor_arena_objects:")
    for key in ("heroX", "heroY", "hp", "clock", "walkBlocks", "dashBlocks", "actorRadius"):
        finite(fields.get(key, ""))
    if fields.get("paused") != "true" or finite(fields["hp"]) <= 0:
        raise RuntimeError("Collision proof requires an actual alive, paused hero")
    if finite(fields["actorRadius"]) <= 0 or min(finite(fields["walkBlocks"]), finite(fields["dashBlocks"])) < 0:
        raise RuntimeError("Actual collision body/counters are invalid")
    return fields


def solid_shapes(fields: dict[str, str]) -> list[dict]:
    result = []
    for raw in fields.get("solids", "").split("|"):
        if not raw:
            continue
        parts = raw.split(",")
        if len(parts) != 6 or not re.fullmatch(r"[od]\d+", parts[0]):
            raise RuntimeError("Actual solid footprint metadata is malformed")
        solid = dict(zip(("id", "kind", "cx", "cy", "rx", "ry"), parts))
        for key in ("cx", "cy", "rx", "ry"):
            solid[key] = finite(solid[key])
        if solid["rx"] <= 0 or solid["ry"] <= 0 or not re.fullmatch(r"[A-Z_0-9]+", solid["kind"]):
            raise RuntimeError("Actual solid footprint has invalid geometry/type")
        result.append(solid)
    if not result or len({x["id"] for x in result}) != len(result):
        raise RuntimeError("Actual nearby solid footprints are missing or duplicated")
    return result


def in_body_footprint(point: tuple[float, float], solid: dict, radius: float, tolerance: float = 0) -> bool:
    # The actor's 14 x 8.4 foot body inflates the same visible object ellipse.
    x = (point[0] - solid["cx"]) / (solid["rx"] + radius)
    y = (point[1] - solid["cy"]) / (solid["ry"] + radius * .6)
    return x * x + y * y < 1 - tolerance


def segment_hits_footprint(start: tuple[float, float], end: tuple[float, float], solid: dict, radius: float) -> bool:
    rx, ry = solid["rx"] + radius, solid["ry"] + radius * .6
    x, y = (start[0] - solid["cx"]) / rx, (start[1] - solid["cy"]) / ry
    dx, dy = (end[0] - start[0]) / rx, (end[1] - start[1]) / ry
    length2 = dx * dx + dy * dy
    fraction = max(0, min(1, -(x * dx + y * dy) / length2)) if length2 else 0
    return (x + fraction * dx) ** 2 + (y + fraction * dy) ** 2 < 1


def verify_dash_block(before: dict[str, str], after: dict[str, str], shapes: list[dict]) -> dict:
    if finite(after["dashBlocks"]) <= finite(before["dashBlocks"]):
        raise RuntimeError("Actual dash did not encounter a solid object")
    points = {}
    for label in ("From", "Desired", "Resolved"):
        points[label] = tuple(finite(after.get("last" + label + axis, "")) for axis in ("X", "Y"))
    radius = finite(after["actorRadius"])
    crossed = [solid for solid in shapes if solid["kind"] == after.get("lastKind")
               and segment_hits_footprint(points["From"], points["Desired"], solid, radius)
               and not in_body_footprint(points["Desired"], solid, radius)
               and math.dist(points["Resolved"], points["Desired"]) > 1
               and not in_body_footprint(points["Resolved"], solid, radius, tolerance=.002)]
    if not crossed:
        raise RuntimeError("No actual dash crossed a solid toward a free endpoint while resolving outside it")
    return {"solid": crossed[0], "from": points["From"], "requested_free_endpoint": points["Desired"],
            "resolved": points["Resolved"], "dash_blocks_before": finite(before["dashBlocks"]),
            "dash_blocks_after": finite(after["dashBlocks"])}


def capture_device_frame_and_pause(output: Path, name: str, actions: list[str]) -> bytes:
    """Perform ordinary input, capture, and Back as one ordered device action.

    Only controlled integer touch commands constructed by this tool are allowed.
    The remote path belongs to this capture and is never an app/private file.
    """
    if not re.fullmatch(r"[a-z0-9-]+", name):
        raise RuntimeError("Unsafe native evidence name")
    for action in actions:
        if not re.fullmatch(r"input (?:tap \d+ \d+|swipe \d+ \d+ \d+ \d+ \d+)", action):
            raise RuntimeError("Only ordinary touchscreen actions are allowed")
    remote = f"/sdcard/pawhero-collision-{time.monotonic_ns()}.png"
    command = "\n".join([*actions, f"screencap -p {remote}", "input keyevent KEYCODE_BACK"])
    try:
        # Keep Back beside screencap on Android, before any PNG transfer to the
        # host. A PC round trip while combat is live can take several seconds.
        adb("shell", command, timeout=40)
        png = adb("exec-out", "cat", remote, binary=True)
        if not png.startswith(b"\x89PNG\r\n\x1a\n"):
            raise RuntimeError("Android collision frame is not a PNG")
        (output / f"{name}.png").write_bytes(png)
        return png
    finally:
        adb("shell", "rm", "-f", remote, check=False)


class PortalCollisionSmoke(SurvivorWorldSmoke):
    def wait_foreground(self, expected: str, seconds: float = 18):
        deadline = time.monotonic() + seconds
        while True:
            try:
                return self.activity(expected)
            except RuntimeError:
                if time.monotonic() >= deadline:
                    raise
                time.sleep(.35)

    def wait_id(self, resource: str, seconds: float = 25):
        deadline = time.monotonic() + seconds
        while True:
            root = self.tree()
            if self.exact_id(resource, root) is not None:
                return root
            if time.monotonic() >= deadline:
                raise RuntimeError("Actual portal page/action did not appear: " + resource)
            time.sleep(.35)

    def no_legacy_gate(self, root):
        titles = {n.get("text", "").strip().casefold() for n in root.iter("node")}
        if titles.intersection({"врата разлома", "rift gate"}):
            raise RuntimeError("The removed legacy Rift Gate window is still visible")

    def portal_selector(self, *, actual_portal: bool):
        root = self.wait_village()
        if actual_portal:
            self.click(self.exact_id("world_destinations", root), settle=.35)
            self.tap_id("world_destination_list_gate")
        else:
            self.click(self.exact_id("world_begin", root), settle=.35)
        root = self.wait_id("portal_mode_selector", seconds=45)
        self.no_legacy_gate(root)
        for resource in ("portal_mode_roguelike", "portal_mode_survivor", "portal_mode_back"):
            if self.exact_id(resource, root) is None:
                raise RuntimeError("Mode chooser is missing its actual control: " + resource)
        return root

    def navigation(self):
        self.home()
        self.nav(("мир", "world"))
        self.wait_village()
        before = settled_economic_snapshot()
        self.portal_selector(actual_portal=True)
        self.capture("portal-01-mode-chooser")
        self.tap_id("portal_mode_back")
        self.wait_village()
        if economic_snapshot() != before:
            raise RuntimeError("Opening/cancelling the portal changed RPG inventory/progress")

        self.portal_selector(actual_portal=False)
        self.tap_id("portal_mode_roguelike")
        root = self.wait_id("rog_journey_preparation")
        self.no_legacy_gate(root)
        self.capture("portal-02-rog-preparation")
        self.tap_id("rog_journey_back")
        self.wait_id("portal_mode_selector")
        if economic_snapshot() != before:
            raise RuntimeError("Cancelling Rog preparation changed RPG inventory/progress")
        self.step("portal-cancel-no-economic-effects", json.dumps({
            "before_sha256": snapshot_digest(before), "after_sha256": snapshot_digest(economic_snapshot()),
            "actual_portal_and_quick_action": True, "state_written_by_test": False}))

        self.tap_id("portal_mode_roguelike")
        self.wait_id("rog_journey_preparation")
        self.tap_id("rog_map_DEAD_LAKE")
        self.tap_id("rog_journey_start")
        time.sleep(1)
        self.wait_foreground(ROG)
        self.capture("portal-03-rog-launched", hierarchy=False)
        self.step("portal-rog-route", "Actual public map selection and Rog activity opened; no legacy gate")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.4)
        self.home()
        self.nav(("мир", "world"))
        self.portal_selector(actual_portal=False)
        self.tap_id("portal_mode_survivor")
        self.wait_foreground(PORTAL)
        self.recover_portal_lobby()
        root = self.tree()
        self.no_legacy_gate(root)
        self.capture("portal-04-survivor-lobby")
        self.step("portal-survivor-route", "Actual public Survivor preparation lobby opened; no legacy gate")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        self.wait_foreground("com.example.activitypet.phone.MainActivity")
        self.wait_village()
        self.step("portal-survivor-back", "Native Back from Survivor preparation returned to the same World")
        self.portal_selector(actual_portal=False)
        self.tap_id("portal_mode_survivor")
        self.wait_foreground(PORTAL)
        self.recover_portal_lobby()

    def sample(self, name: str, *, actions: list[str] | None = None):
        capture_device_frame_and_pause(self.output, name, actions or [])
        time.sleep(.15)
        root = self.tree()
        if self.exact_id("survivor_resume", root) is None:
            raise RuntimeError("Native Back did not pause the actual Survivor arena")
        ET.ElementTree(root).write(self.output / f"{name}.xml", encoding="utf-8", xml_declaration=True)
        self.activity(PORTAL)
        self.assert_no_crash()
        if actions:
            self.step(name + "-public-input", json.dumps({"actions": actions,
                      "ordinary_touchscreen": True, "state_written_by_test": False}))
        self.step(name, "Actual device-local screenshot then Back; PNG transfer and diagnostics only after pause")
        return root

    def ordinary_actions(self, root, direction: tuple[float, float], *, duration: int, dash: bool = False):
        resume = self.exact_id("survivor_resume", root)
        if resume is None:
            raise RuntimeError("Actual paused Survivor resume is missing")
        stick = self.find(("джойстик движения",), root)
        if stick is None:
            raise RuntimeError("Actual movement joystick is missing")
        sx, sy = touch_center(stick, self.width, self.height)
        values = list(map(int, re.findall(r"-?\d+", stick.get("bounds", ""))))
        density = (values[2] - values[0]) / 108
        dx, dy = direction
        length = math.hypot(dx, dy)
        if length <= .001:
            raise RuntimeError("Actual movement target is already beneath the hero")
        dx, dy = dx / length, dy / length
        reach = min(self.width, self.height) * .55
        for origin, component, low, high in ((sx, dx, 3, self.width - 4),
                                              (sy, dy, 3, min(self.height - 4, values[3] + 24 * density))):
            if abs(component) > .001:
                reach = min(reach, ((high if component > 0 else low) - origin) / component)
        if reach < (values[2] - values[0]) * .32:
            raise RuntimeError("Actual joystick cannot reach full movement in the target direction")
        ex, ey = round(sx + dx * reach), round(sy + dy * reach)
        rx, ry = touch_center(resume, self.width, self.height)
        actions = [f"input tap {rx} {ry}", f"input swipe {sx} {sy} {ex} {ey} {duration}"]
        if dash:
            label = self.exact_label(("рывок",), root)
            if label is None:
                raise RuntimeError("Actual dash label is missing")
            lx1, ly1, lx2, _ = map(int, re.findall(r"-?\d+", label.get("bounds", "")))
            x, y = (lx1 + lx2) // 2, round(ly1 - 33 * density)
            if not (0 < x < self.width and values[1] < y < values[3]):
                raise RuntimeError("Actual dash center does not align with the HUD")
            actions.append(f"input tap {x} {y}")
        return actions

    def collisions(self):
        self.tap_id("survivor_practice_open", top=True)
        self.wait_id("survivor_practice_roster")
        before_economy = settled_economic_snapshot()
        self.select_boss("BANSHI")
        self.start_practice()
        root = self.sample("collision-01-arena")
        self.boss(root, "BANSHI")
        fields = arena_state(root)
        initial_walk_blocks = finite(fields["walkBlocks"])
        radius = finite(fields["actorRadius"])
        shapes = solid_shapes(fields)
        hero = finite(fields["heroX"]), finite(fields["heroY"])
        candidates = [solid for solid in shapes if solid["kind"] != "SOUL"
                      and not in_body_footprint(hero, solid, radius)
                      and 30 < math.dist(hero, (solid["cx"], solid["cy"])) < 650]
        if not candidates:
            raise RuntimeError("No actual solid is reachable from the public training spawn")
        target = min(candidates, key=lambda solid: math.dist(hero, (solid["cx"], solid["cy"]))
                     - min(solid["rx"], solid["ry"]))
        for attempt in range(6):
            hero = finite(fields["heroX"]), finite(fields["heroY"])
            delta = target["cx"] - hero[0], target["cy"] - hero[1]
            # Longer only while still far away; all inspection happens paused.
            duration = 800 if math.hypot(*delta) > max(target["rx"], target["ry"]) + 150 else 300
            actions = self.ordinary_actions(root, delta, duration=duration)
            root = self.sample(f"collision-02-walk-{attempt + 1}", actions=actions)
            fields = arena_state(root)
            if finite(fields["walkBlocks"]) > initial_walk_blocks:
                break
        if finite(fields["walkBlocks"]) <= initial_walk_blocks:
            raise RuntimeError("Ordinary joystick movement did not reach an actual solid footprint")
        hero = finite(fields["heroX"]), finite(fields["heroY"])
        shapes = solid_shapes(fields)
        if any(in_body_footprint(hero, solid, radius, tolerance=.002) for solid in shapes):
            raise RuntimeError("Ordinary walking left the actual hero inside a solid object")
        self.step("survivor-walk-solid", json.dumps({"target": target, "hero_outside_solids": hero,
                  "walk_blocks_before": initial_walk_blocks, "walk_blocks_after": finite(fields["walkBlocks"]),
                  "actual_blocked_kind": fields.get("lastKind"), "fixture": False, "invulnerability": False}))

        # Use the touched object's actual base to aim a normal dash right through
        # it. A free destination must still stop/slide at the intervening object.
        touched = [solid for solid in shapes if solid["kind"] == fields.get("lastKind")]
        if not touched:
            raise RuntimeError("The actual contacted object is missing from nearby footprint metadata")
        target = min(touched, key=lambda solid: math.dist(hero, (solid["cx"], solid["cy"])))
        delta = target["cx"] - hero[0], target["cy"] - hero[1]
        actions = self.ordinary_actions(root, delta, duration=90, dash=True)
        before_dash = fields
        root = self.sample("collision-03-dash-solid", actions=actions)
        fields = arena_state(root)
        proof = verify_dash_block(before_dash, fields, shapes)
        self.step("survivor-dash-solid", json.dumps({**proof, "fixture": False, "invulnerability": False,
                  "input": "Actual joystick direction and ordinary dash button"}))
        back = self.exact_id("survivor_practice_back", root)
        if back is None:
            raise RuntimeError("Actual practice return action is missing")
        self.click(back, settle=.5)
        self.wait_id("survivor_practice_roster")
        if economic_snapshot() != before_economy:
            raise RuntimeError("Collision practice changed RPG rewards/inventory/progress")
        self.step("collision-practice-no-economic-effects", json.dumps({
            "before_sha256": snapshot_digest(before_economy), "after_sha256": snapshot_digest(economic_snapshot()),
            "no_rewards_or_potion_consumption": True, "state_written_by_test": False}))

    def run(self):
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Portal collision UI checks require their isolated emulator")
        self.navigation()
        self.collisions()
        self.assert_no_crash()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    result = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Real World portal chooser, cancel/Back, Rog and Survivor routes and actual solid movement. No app state, health or position fixtures, hidden activity launches or invulnerability. Altar passability is covered separately by pure physics tests; no physical integrations/FPS/balance proof."}
    smoke = None
    try:
        smoke = PortalCollisionSmoke(args.output)
        smoke.run()
        result["success"] = True
    except Exception as error:
        result["error"] = str(error)
        result["traceback"] = traceback.format_exc()
        print(result["traceback"], file=sys.stderr)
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
