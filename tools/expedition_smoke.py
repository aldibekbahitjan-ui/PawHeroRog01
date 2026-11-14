#!/usr/bin/env python3
"""Observe the real expedition through ordinary Android controls on an emulator.

No saved state is written, no private Activity is launched and no combat fixture
is enabled. Complete campaign outcomes belong to domain unit tests; this suite
requires actual public navigation, a discovered entrance, movement, pause and an
interrupted process followed by a fresh map rather than mid-map restoration.
"""
from __future__ import annotations

import argparse
import json
import math
import re
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

from android_smoke import PACKAGE, PORTAL, adb
from portal_collision_smoke import (PortalCollisionSmoke, capture_device_frame_and_pause,
                                    finite, read_tag, touch_center)
from storybook_smoke import saved_state
from survivor_world_smoke import snapshot_digest

CAMPAIGN_FIELDS = ("unlockedLevelId", "selectedLevelId", "completedLevelIds", "latestEcho")


def expedition_state(root: ET.Element) -> dict[str, str]:
    fields = read_tag(root, "expedition_state:")
    if fields.get("paused") != "true" or finite(fields.get("hp", "")) <= 0:
        raise RuntimeError("Expedition proof requires an actual alive, paused hero")
    for key in ("level", "seals", "quota", "discovered", "zones", "clock", "wave", "upgradeChoices"):
        value = finite(fields.get(key, ""))
        if value < 0 or value != int(value):
            raise RuntimeError("Invalid actual expedition counter: " + key)
    for key in ("heroX", "heroY", "nearZoneX", "nearZoneY"):
        finite(fields.get(key, ""))
    if (fields.get("phase") not in ("OVERWORLD", "ROOM", "BOSS")
            or fields.get("pursued") not in ("true", "false")
            or fields.get("entryInRange") not in ("true", "false")
            or fields.get("entryAllowed") not in ("true", "false")
            or fields.get("bossDefeated") not in ("true", "false")
            or fields.get("portalOpen") not in ("true", "false")
            or not 1 <= int(fields["level"]) <= 10
            or not 0 < int(fields["quota"]) <= int(fields["zones"])
            or int(fields["seals"]) > int(fields["zones"])
            or int(fields["discovered"]) > int(fields["zones"])):
        raise RuntimeError("Actual expedition objectives are inconsistent")
    discovered = fields.get("discoveredIds", "").split(",") if fields.get("discoveredIds") else []
    if (len(discovered) != int(fields["discovered"]) or len(discovered) != len(set(discovered))
            or any(not item.isdecimal() for item in discovered)):
        raise RuntimeError("Actual discovered entrance IDs do not match their count")
    return fields


def pursuit_admission_observation(fields: dict[str, str]) -> bool:
    if fields["phase"] != "OVERWORLD" or fields["pursued"] != "true" or fields["entryInRange"] != "true":
        return False
    if fields["entryAllowed"] != "false":
        raise RuntimeError("Actual in-range expedition interaction admits entry during pursuit")
    return True


def survey_map_observation(root: ET.Element, fields: dict[str, str]) -> dict:
    """Compare ordinary map text with this actual paused map's discoveries."""
    maps = [node for node in root.iter("node") if node.get("resource-id") == "expedition_survey_map"]
    if len(maps) != 1:
        raise RuntimeError("Expected one actual paused expedition survey map")
    labels = [node.get("text", "") or node.get("content-desc", "") for node in maps[0].iter("node")]
    counts = set()
    legends = []
    for label in labels:
        for line in label.splitlines():
            count = re.fullmatch(r"\s*Входы:\s*(\d+)\s*/\s*(\d+)\s*", line)
            if count:
                counts.add((int(count[1]), int(count[2])))
            legend = re.match(r"\s*(\d+)\s*·\s*", line)
            if legend:
                legends.append(int(legend[1]) - 1)  # ordinary UI numbers begin at one
    expected = (int(fields["discovered"]), int(fields["zones"]))
    if counts != {expected}:
        raise RuntimeError("Displayed survey entrance count differs from actual paused discoveries")
    known = {int(value) for value in fields.get("discoveredIds", "").split(",") if value}
    if len(legends) != len(set(legends)) or set(legends) != known:
        raise RuntimeError("Displayed survey legend hides a known entrance or exposes an undiscovered one")
    return {"displayed_count": expected[0], "displayed_total": expected[1],
            "displayed_known_ids": sorted(legends)}


def point(fields: dict[str, str]) -> tuple[float, float]:
    return finite(fields["heroX"]), finite(fields["heroY"])


def eastern_exploration_route(fields: dict[str, str]) -> list[tuple[float, float]]:
    """Follow the visible eastern road, avoiding the river to the west.

    Road bends are stable authored map geometry; the actual entrance position
    comes from this live map's paused metadata and varies between attempts.
    Every segment is traversed with the normal joystick and real collisions.
    """
    entries = []
    for raw in fields.get("entries", "").split("|"):
        parts = raw.split(",")
        if len(parts) != 4 or not parts[0].isdecimal() or parts[3] not in ("true", "false"):
            raise RuntimeError("Actual expedition entrance geometry is malformed")
        x, y = finite(parts[1]), finite(parts[2])
        if x > 2200 and y > 3000 and parts[3] == "false":
            entries.append((x, y))
    if not entries:
        raise RuntimeError("This actual first map has no undiscovered eastern entrance")
    destination = min(entries, key=lambda p: math.dist(p, point(fields)))
    return [(2940., 4050.), destination]


def assert_frozen(before: dict[str, str], after: dict[str, str]):
    for key in ("clock", "heroX", "heroY", "hp", "seals", "discovered", "wave", "phase"):
        if before[key] != after[key]:
            raise RuntimeError("Actual expedition advanced while paused: " + key)


def assert_fresh_map(fields: dict[str, str]):
    if (fields["level"] != "1" or fields["phase"] != "OVERWORLD" or fields["seals"] != "0"
            or fields["quota"] != "3" or fields["zones"] != "6"
            or fields["bossDefeated"] != "false" or fields["portalOpen"] != "false"):
        raise RuntimeError("The first public expedition is not a fresh level-one map")


def durable_snapshot(state: dict) -> dict:
    """Read permanent rewards and campaign only; preparation receipts may expire."""
    campaign = state.get("expedition")
    meta = state.get("rpgMeta")
    if not isinstance(campaign, dict) or not isinstance(meta, dict):
        raise RuntimeError("Actual saved expedition/economy state is missing")
    # Serialization can omit defaults. These are schema defaults, never injected
    # state: preserve every other permanent RPG field, including all materials.
    normalized = dict(unlockedLevelId=1, selectedLevelId=1, completedLevelIds=[], latestEcho=None)
    normalized.update({key: campaign[key] for key in CAMPAIGN_FIELDS if key in campaign})
    permanent = {key: value for key, value in meta.items() if key != "workshopRunPreparations"}
    return {"campaign": normalized, "rpgMeta": permanent}


def level_node_details(node: ET.Element | None) -> dict:
    details = {key: node.get(key) if node is not None else None
               for key in ("resource-id", "enabled", "content-desc", "bounds")}
    # Compose can expose the disabled selectable wrapper separately from its
    # label. Keep the control's enabled state; read labels only inside that row.
    details["row_labels"] = [] if node is None else [
        label for child in node.iter("node")
        for label in (child.get("text", ""), child.get("content-desc", "")) if label]
    return details


def assert_locked_level(node: ET.Element | None, before: dict, after: dict):
    details = level_node_details(node)
    diagnostic = json.dumps(details, ensure_ascii=False, sort_keys=True)
    label = " ".join(details["row_labels"]).casefold()
    if (details["resource-id"] != "expedition_level_2" or details["enabled"] != "false"
            or not any(word in label for word in ("закрыт", "locked"))):
        raise RuntimeError("The future level must be explicitly locked and disabled; actual_node=" + diagnostic)
    if before != after or before["campaign"]["selectedLevelId"] != 1:
        raise RuntimeError("Tapping a locked level changed actual selection or permanent rewards; actual_node=" + diagnostic)


def movement_evidence(before: dict[str, str], after: dict[str, str]) -> dict:
    distance = math.dist(point(before), point(after))
    elapsed = finite(after["clock"]) - finite(before["clock"])
    if distance < 20 or elapsed <= 0:
        raise RuntimeError("Ordinary joystick input did not move the real expedition hero")
    old = set(filter(None, before.get("discoveredIds", "").split(",")))
    new = set(filter(None, after.get("discoveredIds", "").split(",")))
    if not old < new:
        raise RuntimeError("Exploration did not reveal a new actual entrance")
    return {"displacement": distance, "elapsed_game_ms": elapsed,
            "new_entrance_ids": sorted(new - old), "before": before, "after": after}


def expedition_entry_ready(root: ET.Element, *, allow_interrupted: bool = False) -> bool:
    # A Dialog can be the sole active Android window, hiding its underlying page.
    ids = {node.get("resource-id") for node in root.iter("node")}
    return "expedition_lobby" in ids or allow_interrupted and "expedition_interrupted_ack" in ids


class ExpeditionSmoke(PortalCollisionSmoke):
    def __init__(self, output: Path):
        super().__init__(output)
        self.combat_may_be_live = False

    def open_lobby(self, *, allow_interrupted: bool = False):
        self.home()
        self.nav(("мир", "world"))
        self.portal_selector(actual_portal=False)
        self.tap_id("portal_mode_survivor")
        self.wait_foreground(PORTAL)
        deadline = time.monotonic() + 25
        while True:
            root = self.tree()
            if expedition_entry_ready(root, allow_interrupted=allow_interrupted):
                self.combat_may_be_live = False
                return root
            if time.monotonic() >= deadline:
                raise RuntimeError("Actual expedition lobby or expected interruption notice did not appear")
            time.sleep(.35)

    def sample_expedition(self, name: str, *, actions: list[str] | None = None):
        # Back precedes screencap on the device. No hierarchy/PNG transfer runs
        # during live combat, including slow screen compression on CI runners.
        capture_device_frame_and_pause(self.output, name, actions or [])
        time.sleep(.15)
        root = self.tree()
        ET.ElementTree(root).write(self.output / (name + ".xml"), encoding="utf-8", xml_declaration=True)
        fields = read_tag(root, "expedition_state:")
        choices = int(fields.get("upgradeChoices", "0"))
        if choices:
            # An earned level-up freezes combat independently. Choose only an
            # actual visible card, then immediately pause through ordinary Back.
            candidates = [node for node in root.iter("node")
                          if node.get("resource-id", "").startswith("expedition_upgrade_")
                          and node.get("enabled", "true") == "true" and self.visible(node)]
            if not candidates:
                raise RuntimeError("Actual earned upgrade modal has no public choice")
            x, y = touch_center(candidates[0], self.width, self.height)
            capture_device_frame_and_pause(self.output, name + "-upgrade", [f"input tap {x} {y}"])
            root = self.tree()
            ET.ElementTree(root).write(self.output / (name + "-upgrade.xml"), encoding="utf-8", xml_declaration=True)
            self.step("earned-ability-choice", "Selected a naturally earned public upgrade; no XP or ability state injected")
        if self.exact_id("survivor_resume", root) is None:
            raise RuntimeError("Ordinary Back did not pause the actual expedition")
        state = expedition_state(root)
        if self.exact_id("expedition_survey_map", root) is None:
            raise RuntimeError("The actual paused survey map is not visible")
        survey = survey_map_observation(root, state)
        # Input Back is asynchronous. Capture the settled, verified paused view
        # too, so its PNG and XML describe the same visible pause/survey screen.
        ET.ElementTree(root).write(self.output / (name + ".xml"), encoding="utf-8", xml_declaration=True)
        self.capture(name, hierarchy=False)
        self.activity(PORTAL)
        self.assert_no_crash()
        self.step(name, json.dumps({"ordinary_actions": actions or [], "actual_state": state,
                                   "actual_visible_survey": survey,
                                   "pause_before_capture": True, "state_written_by_test": False}))
        return root, state

    def initial_start(self, name: str):
        # Start through the public control, wait for the real game view, then
        # Back before any screenshot compression.
        start = self.find_id("expedition_start", top=True)
        x, y = touch_center(start, self.width, self.height)
        # Wait for the actual public game view: journal reservation and atlas
        # loading are asynchronous. Fresh arrival has no nearby pursuers, so a
        # hierarchy read here cannot accidentally dismiss the still-open lobby.
        self.combat_may_be_live = True
        adb("shell", "input", "tap", str(x), str(y))
        deadline = time.monotonic() + 45
        while True:
            root = self.tree()
            if any(node.get("resource-id", "").startswith("expedition_state:") for node in root.iter("node")):
                # Live metadata intentionally omits HP/coordinates. The strict
                # alive check runs on complete paused metadata in sample_expedition.
                break
            if time.monotonic() >= deadline:
                raise RuntimeError("The public expedition did not enter its real map after preparation")
            time.sleep(.25)
        return self.sample_expedition(name)

    def verify_entry_and_locks(self):
        self.open_lobby()
        self.no_legacy_gate(self.tree())
        initial = durable_snapshot(saved_state())
        if initial["campaign"] != dict(unlockedLevelId=1, selectedLevelId=1, completedLevelIds=[], latestEcho=None):
            raise RuntimeError("Fresh ordinary onboarding did not create the initial campaign")
        self.capture("expedition-01-public-lobby")
        self.find_id("expedition_level_2", enabled=False)
        self.capture("expedition-02-locked-before-tap")
        before_tree = ET.parse(self.output / "expedition-02-locked-before-tap.xml").getroot()
        locked = self.exact_id("expedition_level_2", before_tree, enabled=False)
        assert_locked_level(locked, initial, durable_snapshot(saved_state()))
        self.click(locked, settle=.3)  # physical disabled-row tap, never invoke its handler
        self.capture("expedition-02-locked-after-tap")
        after_tree = ET.parse(self.output / "expedition-02-locked-after-tap.xml").getroot()
        after_locked = self.exact_id("expedition_level_2", after_tree, enabled=False)
        assert_locked_level(after_locked, initial, durable_snapshot(saved_state()))
        self.step("locked-level-actual-row", json.dumps({"before_touch": level_node_details(locked),
                  "after_touch": level_node_details(after_locked)}, ensure_ascii=False))
        self.tap_id("expedition_back", top=True)
        self.wait_foreground("com.example.activitypet.phone.MainActivity")
        self.wait_village()
        if durable_snapshot(saved_state()) != initial:
            raise RuntimeError("Opening and cancelling the actual expedition lobby changed rewards")
        self.step("locked-level-and-back", "Future level disabled and physically inert; actual Back returned to World with unchanged permanent economy/campaign")
        self.open_lobby()

    def verify_exploration(self):
        root, start = self.initial_start("expedition-03-start-paused")
        assert_fresh_map(start)
        if start["upgradeChoices"] != "0":
            raise RuntimeError("A fresh map unexpectedly starts with earned ability choices")
        again = expedition_state(self.tree())
        assert_frozen(start, again)
        self.step("pause-freezes-runtime", "Actual clock, position, HP, waves, seals and discoveries remained frozen across fresh Android hierarchy captures")
        self.observations = {"pursuit_blocked_entry": False, "collision_observed": False,
                             "earned_ability_choice": False, "manual_controls_visible": False}
        labels = " ".join(node.get("text", "") + " " + node.get("content-desc", "") for node in root.iter("node")).casefold()
        self.observations["manual_controls_visible"] = "рывок" in labels and ("щит" in labels or "защит" in labels)
        initial_solids = next((node for node in root.iter("node") if node.get("resource-id", "").startswith("survivor_arena_objects:")), None)
        collision_before = read_tag(root, "survivor_arena_objects:") if initial_solids is not None else None
        current = start
        stalled = 0
        route = eastern_exploration_route(start)
        self.step("ordinary-exploration-road", json.dumps({"authored_road_bends_and_actual_entrance": route,
                  "ordinary_touchscreen_only": True, "state_written_by_test": False}))
        for attempt in range(22):
            if len(route) > 1 and math.dist(point(current), route[0]) < 130:
                route.pop(0)
            dx = route[0][0] - finite(current["heroX"])
            dy = route[0][1] - finite(current["heroY"])
            if math.hypot(dx, dy) < 2:
                raise RuntimeError("No undiscovered entrance is reachable in actual map metadata")
            if stalled:
                # A normal sideways gesture goes around scenery. It does not
                # teleport through a collider or mutate the route/hero state.
                dx, dy = (-dy, dx) if stalled % 2 else (dy, -dx)
            duration = 800 if stalled else max(250, min(1200, round(math.hypot(dx, dy) / 185 * 1000)))
            old = current
            actions = self.ordinary_actions(root, (dx, dy), duration=duration)
            root, current = self.sample_expedition(f"expedition-04-walk-{attempt + 1}", actions=actions)
            stalled = stalled + 1 if math.dist(point(old), point(current)) < 12 else 0
            self.observations["pursuit_blocked_entry"] |= pursuit_admission_observation(current)
            if collision_before is not None:
                candidate = read_tag(root, "survivor_arena_objects:")
                self.observations["collision_observed"] |= finite(candidate.get("walkBlocks", "0")) > finite(collision_before.get("walkBlocks", "0"))
            if int(current["discovered"]) > int(start["discovered"]):
                evidence = movement_evidence(start, current)
                self.step("ordinary-exploration-discovers-entry", json.dumps(evidence))
                return start, current
        raise RuntimeError("Bounded ordinary exploration did not discover an entrance; no substitute proof accepted")

    def verify_interrupted_restart(self, initial: dict, walked: dict):
        before = durable_snapshot(saved_state())
        adb("shell", "am", "force-stop", PACKAGE)
        self.combat_may_be_live = False
        root = self.open_lobby(allow_interrupted=True)
        ack = self.exact_id("expedition_interrupted_ack", root)
        if ack is None:
            root = self.wait_id("expedition_interrupted_ack")
            ack = self.exact_id("expedition_interrupted_ack", root)
        if any(node.get("resource-id", "").startswith("expedition_state:") for node in root.iter("node")):
            raise RuntimeError("Killed expedition unexpectedly resumed mid-map")
        self.capture("expedition-05-process-restart-notice")
        self.click(ack, settle=.7)
        self.wait_id("expedition_start")
        if durable_snapshot(saved_state()) != before:
            raise RuntimeError("Interrupting a live map awarded rewards or changed durable campaign")
        _, fresh = self.initial_start("expedition-06-fresh-map-after-interruption")
        assert_fresh_map(fresh)
        # Static arrival geometry is shared by fresh maps. The actually moved
        # position must not be restored; mutable objectives begin anew.
        if math.dist(point(initial), point(fresh)) > 35 or math.dist(point(walked), point(fresh)) < 20:
            raise RuntimeError("Actual interrupted map position was restored instead of fresh arrival")
        if fresh["discoveredIds"] != initial["discoveredIds"]:
            raise RuntimeError("A fresh expedition retained the interrupted map's discoveries")
        if durable_snapshot(saved_state()) != before:
            raise RuntimeError("Restarting an unfinished level granted permanent rewards")
        self.step("process-interruption-fresh-level", json.dumps({"notice_observed": True,
                  "mid_map_resume": False, "permanent_before_sha256": snapshot_digest(before),
                  "permanent_after_sha256": snapshot_digest(durable_snapshot(saved_state())),
                  "actual_initial": initial, "actual_walked": walked, "actual_fresh": fresh}))
        adb("shell", "am", "force-stop", PACKAGE)
        self.combat_may_be_live = False


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    result = {"success": False, "package": PACKAGE, "steps": [], "state_written_by_test": False,
              "scope": "Actual public expedition lobby, disabled future level, ordinary exploration/discovery, alive pause and interrupted-process fresh-map restart. Collision/pursuit/earned-upgrade observations are reported only when naturally observed. No native full boss victory, complete ten-level playthrough, physical health/camera/Wear/AI/FPS or combat balance certification."}
    smoke = None
    try:
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("This destructive process-lifecycle check is restricted to the isolated emulator")
        smoke = ExpeditionSmoke(args.output)
        smoke.verify_entry_and_locks()
        initial, walked = smoke.verify_exploration()
        smoke.verify_interrupted_restart(initial, walked)
        smoke.assert_no_crash()
        result["success"] = True
    except Exception as error:
        result["error"] = str(error)
        result["traceback"] = traceback.format_exc()
        print(result["traceback"], flush=True)
        if smoke is not None:
            try:
                if smoke.combat_may_be_live:
                    # An actual arena may be live: pause before compression.
                    capture_device_frame_and_pause(args.output, "failure", [])
                else:
                    # Lobby diagnostics must preserve the actual failed row.
                    # Back here would close the Activity and hide the evidence.
                    smoke.capture("failure")
            except Exception:
                pass
    finally:
        if smoke is not None:
            result["steps"] = smoke.steps
            result["observations"] = getattr(smoke, "observations", {})
            result["observations"]["earned_ability_choice"] = any(step["step"] == "earned-ability-choice" for step in smoke.steps)
            smoke.diagnostics()
        (args.output / "report.json").write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n")
    return 0 if result["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
