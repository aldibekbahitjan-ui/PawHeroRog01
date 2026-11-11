#!/usr/bin/env python3
"""Exercise the six public, reward-free guardian practices through actual UI.

No app state is written by this tool. Inventory/progress files are read only to
prove that selecting and leaving practice neither grants loot nor spends potions.
Boss HP, phases, clocks and warnings are observations of the running game.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import math
import re
import sys
import time
import traceback
from pathlib import Path

from android_smoke import PACKAGE, PORTAL, adb
from storybook_smoke import StorybookSmoke, saved_state
from ui_viewport import center_in_scroll_viewport

BOSSES = ("BANSHI", "GRAVE_WARDEN", "SWAMP_MATRIARCH", "RAT_LORD", "RUNE_LICH", "MOONFANG_HUNTER")
BOSS_TITLES = dict(zip(BOSSES, ("Банши — хранительница душ", "Могильный страж",
                              "Болотная матриархиня", "Крысиный король",
                              "Рунический лич", "Лунный охотник")))


def number(value: str) -> float:
    match = re.match(r"-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?", value)
    if match is None:
        raise RuntimeError("Actual game metadata has a missing numeric value")
    result = float(match.group())
    if not math.isfinite(result):
        raise RuntimeError("Actual game metadata is not finite")
    return result


def tagged_state(root, prefix: str):
    matches = [n.get("resource-id", "") for n in root.iter("node")
               if n.get("resource-id", "").startswith(prefix)]
    if len(matches) != 1:
        raise RuntimeError("Expected one actual game state tag: " + prefix)
    tag = matches[0]
    parts = tag.split(";")
    head = parts[0].removeprefix(prefix)
    fields = dict(part.split("=", 1) for part in parts[1:] if "=" in part)
    if "=" in head:
        key, value = head.split("=", 1)
        fields[key] = value
    return tag, fields


def economic_snapshot() -> dict:
    state = saved_state()
    result = {key: state.get(key) for key in ("rpgMeta", "progress")}
    if not all(isinstance(value, dict) for value in result.values()):
        raise RuntimeError("Actual saved economy/progress record is missing")
    return result


def settled_economic_snapshot() -> dict:
    previous = economic_snapshot()
    for _ in range(6):
        time.sleep(.3)
        current = economic_snapshot()
        if current == previous:
            return current
        previous = current
    raise RuntimeError("Normal portal progress did not settle before practice")


def snapshot_digest(value: dict) -> str:
    return hashlib.sha256(json.dumps(value, sort_keys=True, separators=(",", ":")).encode()).hexdigest()


def interrupted_notice_action(root, width: int, height: int):
    """Recognize only the captured normal interrupted-run notice, never other errors."""
    nodes = list(root.iter("node"))
    if not any(n.get("text", "").strip().casefold() == "путешествие прервано" for n in nodes):
        return None
    labels = [n for n in nodes if n.get("text", "").strip().casefold() == "понятно"]
    if len(labels) != 1:
        raise RuntimeError("The interrupted normal-run notice has no unique acknowledgement")
    parents = {child: parent for parent in nodes for child in parent}
    action = labels[0]
    while action is not None:
        if action.get("clickable") == "true":
            bounds = re.findall(r"-?\d+", action.get("bounds", ""))
            if (action.get("enabled", "true") == "true" and len(bounds) == 4
                    and center_in_scroll_viewport(root, action, width, height)):
                left, top, right, bottom = map(int, bounds)
                if 0 <= left < right <= width and 0 <= top < bottom <= height:
                    return action
            break
        action = parents.get(action)
    raise RuntimeError("The interrupted normal-run acknowledgement is not actionable")


def resumed_practice_defeat(root, boss_id: str, previous: dict, width: int, height: int):
    """Recognize an actual positive-HP to practice-defeat transition after resume.

    Defeat clears combat entities, so there is legitimately no boss clock tag to
    sample. It still proves that the frozen simulation resumed. The ordinary
    pause menu can remain underneath the outcome; only its foreground labelled
    action may be used to return, never the first duplicate back resource ID.
    """
    if (previous.get("practice") != "true" or previous.get("god") != "false"
            or previous.get("testLab") != "false" or number(previous.get("heroHp", "")) <= 0
            or number(previous.get("hp", "")) <= 0):
        raise RuntimeError("Practice defeat needs a previously alive public duel")
    nodes = list(root.iter("node"))
    if any(n.get("resource-id", "").startswith("survivor_boss:") for n in nodes):
        raise RuntimeError("Practice defeat cannot substitute for a present boss clock")
    texts = [n.get("text", "").strip().casefold() for n in nodes]
    expected = ("поражение", BOSS_TITLES[boss_id].casefold(),
                "тренировочный бой завершён. прогресс и инвентарь не изменены.")
    if any(texts.count(text) != 1 for text in expected) or "победа" in texts:
        raise RuntimeError("No unique defeat outcome for the selected public practice")
    hp_values = [re.fullmatch(r"(\d+)\s*/\s*(\d+)", text) for text in texts]
    hp_values = [match for match in hp_values if match]
    if len(hp_values) != 1 or int(hp_values[0][1]) != 0 or int(hp_values[0][2]) <= 0:
        raise RuntimeError("Practice defeat did not show actual zero hero HP")
    actions = [n for n in nodes if n.get("resource-id") == "survivor_practice_back"
               and any(child.get("text", "").strip().casefold() == "к стражам"
                       for child in n.iter("node"))]
    if len(actions) != 1:
        raise RuntimeError("Practice defeat has no unique foreground return action")
    action = actions[0]
    bounds = re.findall(r"-?\d+", action.get("bounds", ""))
    if (action.get("clickable") != "true" or action.get("enabled", "true") != "true"
            or len(bounds) != 4 or not center_in_scroll_viewport(root, action, width, height)):
        raise RuntimeError("Practice defeat return action is not actionable")
    left, top, right, bottom = map(int, bounds)
    if not 0 <= left < right <= width or not 0 <= top < bottom <= height:
        raise RuntimeError("Practice defeat return action is outside the viewport")
    return action


def guardian_evasion_controls(root, width: int, height: int):
    """Cache ordinary HUD touch geometry while the actual fight is paused.

    This is the same 108dp joystick and 56dp dash/5dp label gap used by the
    existing real_survivor_loot smoke. The pause layer clips the dash Surface's
    semantics bounds, so derive its full center from the visible label instead.
    """
    nodes = list(root.iter("node"))
    sticks = [n for n in nodes if n.get("content-desc", "").strip().casefold() == "джойстик движения"]
    labels = [n for n in nodes if n.get("text", "").strip().casefold() == "рывок"]
    if len(sticks) != 1 or len(labels) != 1:
        raise RuntimeError("Paused guardian needs its unique actual joystick and dash label")

    def bounds(node):
        values = re.findall(r"-?\d+", node.get("bounds", ""))
        if len(values) != 4:
            raise RuntimeError("Actual guardian control bounds are missing")
        left, top, right, bottom = map(int, values)
        if not 0 <= left < right <= width or not 0 <= top < bottom <= height:
            raise RuntimeError("Actual guardian control is clipped outside the viewport")
        return left, top, right, bottom

    jx1, jy1, jx2, jy2 = bounds(sticks[0])
    if abs((jx2 - jx1) - (jy2 - jy1)) > 2 or jx2 - jx1 < 40:
        raise RuntimeError("Actual guardian joystick is not its complete square control")
    lx1, ly1, lx2, ly2 = bounds(labels[0])
    density = (jx2 - jx1) / 108
    if not jy1 < ly1 < ly2 <= jy2 + 2 * density:
        raise RuntimeError("Actual dash label does not align with the guardian HUD")
    start = [(jx1 + jx2) // 2, (jy1 + jy2) // 2]
    dash = [(lx1 + lx2) // 2, round(ly1 - 33 * density)]
    if not 0 < dash[0] < width or not jy1 < dash[1] < jy2:
        raise RuntimeError("Derived actual dash center is outside the guardian HUD")
    end = [round(min(width - 3, start[0] + width * .55)), start[1]]
    if end[0] - start[0] <= (jx2 - jx1) * .31:
        raise RuntimeError("Guardian joystick gesture cannot reach ordinary full movement")
    return {"joystick_bounds": [jx1, jy1, jx2, jy2], "joystick_from": start,
            "joystick_to": end, "dash_tap": dash, "duration_ms": 1100}


class SurvivorWorldSmoke(StorybookSmoke):
    def recover_portal_lobby(self):
        # The baseline deliberately leaves a normal run paused. After process
        # restart the public portal asks to close that unfinished run's marker.
        # Acknowledge this exact notice through UI before the practice boundary.
        deadline = time.monotonic() + 12
        acknowledged = False
        while True:
            root = self.tree()
            action = interrupted_notice_action(root, self.width, self.height)
            if action is not None and not acknowledged:
                self.capture("portal-interrupted-notice")
                self.click(action, settle=.5)
                acknowledged = True
                self.step("portal-normal-run-recovery", json.dumps({
                    "notice": "interrupted normal run", "action": "Actual Понятно button",
                    "before_practice": True, "fixture": False}))
                continue
            if action is None and any(n.get("resource-id") == "survivor_practice_open" for n in root.iter("node")):
                self.capture("portal-lobby-after-recovery")
                return
            if time.monotonic() >= deadline:
                raise RuntimeError("Portal lobby did not appear; unexpected recovery/errors were not dismissed")
            time.sleep(.4)

    def boss(self, root, boss_id: str):
        tag, fields = tagged_state(root, "survivor_boss:" + boss_id + ";")
        if number(fields.get("hp", "")) <= 0:
            raise RuntimeError("The selected practice boss is not alive: " + boss_id)
        if number(fields.get("maxHp", "")) < number(fields["hp"]):
            raise RuntimeError("Practice boss HP exceeds its actual maximum")
        if fields.get("phase") not in {"1", "2", "3"} or number(fields.get("clock", "")) < 0:
            raise RuntimeError("Actual boss phase/clock is missing")
        if (fields.get("practice") != "true" or fields.get("god") != "false"
                or fields.get("testLab") != "false"):
            raise RuntimeError("Boss proof must use public practice with invulnerability disabled")
        return tag, fields

    def pause(self):
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.25)
        root = self.tree()
        if self.exact_id("survivor_resume", root) is None:
            raise RuntimeError("Native Back did not pause the actual guardian practice")
        return root

    def live_sample(self, name: str, *, evasion: dict | None = None):
        # Avoid asking accessibility to wait for idle while live combat advances.
        if evasion is None:
            time.sleep(1.1)
        else:
            # A stationary level-one hero can legitimately die to the guardian
            # before a slow hierarchy dump returns. Use normal dash/movement,
            # never altered health, invulnerability, app state or a hidden lab.
            adb("shell", "input", "tap", *(str(value) for value in evasion["dash_tap"]))
            adb("shell", "input", "swipe",
                *(str(value) for value in evasion["joystick_from"] + evasion["joystick_to"]),
                str(evasion["duration_ms"]))
            self.step(name + "-public-evasion", json.dumps({**evasion,
                      "dash": "ordinary button tap; cooldown rules unchanged",
                      "movement": "ordinary touchscreen joystick drag", "fixture": False}))
        # Capture the live pixels, then freeze combat before slow diagnostics.
        # capture(hierarchy=False) still runs dumpsys/logcat; on a cold emulator
        # those can take seconds and legitimately kill a stationary hero.
        png = adb("exec-out", "screencap", "-p", binary=True)
        try:
            root = self.pause()
        finally:
            # Preserve the actual live image even when the pause guard fails.
            # All file I/O occurs after Back has been sent, never before it.
            if png.startswith(b"\x89PNG\r\n\x1a\n"):
                (self.output / f"{name}.png").write_bytes(png)
        if not png.startswith(b"\x89PNG\r\n\x1a\n"):
            raise RuntimeError("Android live guardian screenshot is not a PNG")
        self.activity(PORTAL)
        self.assert_no_crash()
        self.step(name, "Native PNG recorded before Back; activity/crash diagnostics ran after pausing; hierarchy inspected while paused")
        return root

    def select_boss(self, boss_id: str):
        resource = "survivor_practice_boss_" + boss_id
        root = self.tree()
        node = self.exact_id(resource, root)
        if node is not None and center_in_scroll_viewport(root, node, self.width, self.height,
                                                         require_scroll_clearance=True):
            self.click(node, settle=.4)
            return
        # The roster is recreated on return from a duel. Reset its real scroll
        # position before searching downward; do not assume the last row is visible.
        for _ in range(2):
            self.scroll(top=True)
        for attempt in range(9):
            root = self.tree()
            node = self.exact_id(resource, root)
            if node is not None and center_in_scroll_viewport(root, node, self.width, self.height,
                                                             require_scroll_clearance=True):
                self.click(node, settle=.4)
                return
            if attempt < 8:
                self.scroll(root=root)
        raise RuntimeError("The complete guardian choice is not reachable: " + boss_id)

    def start_practice(self):
        for attempt in range(10):
            root = self.tree()
            node = self.exact_id("survivor_practice_start", root)
            if node is not None and center_in_scroll_viewport(root, node, self.width, self.height,
                                                             require_scroll_clearance=True):
                self.click(node, settle=.2)
                return
            if attempt < 9:
                self.scroll(root=root)
        raise RuntimeError("The complete practice start action is not reachable")

    def practice(self, boss_id: str, ordinal: int, before: dict):
        self.select_boss(boss_id)
        self.start_practice()
        root = self.live_sample(f"guardian-{ordinal:02d}-{boss_id.lower()}-live")
        tag, fields = self.boss(root, boss_id)
        _, objects = tagged_state(root, "survivor_arena_objects:")
        if number(objects.get("count", "")) <= 0 or number(objects.get("visible", "")) <= 0:
            raise RuntimeError("Actual new arena objects are not visible in guardian practice")
        warnings = number(fields.get("telegraphs", "0"))
        casts = number(fields.get("casts", "0"))
        for attempt in range(3):
            if attempt > 0 and (warnings > 0 or casts > 0):
                break
            evasion = guardian_evasion_controls(root, self.width, self.height)
            self.click(self.exact_id("survivor_resume", root), settle=0)
            root = self.live_sample(f"guardian-{ordinal:02d}-{boss_id.lower()}-attack-{attempt + 1}",
                                    evasion=evasion)
            tag, fields = self.boss(root, boss_id)
            warnings = number(fields.get("telegraphs", "0"))
            casts = number(fields.get("casts", "0"))
        if warnings <= 0 and casts <= 0:
            raise RuntimeError("No actual warning/skill was observed for guardian " + boss_id)
        self.capture(f"guardian-{ordinal:02d}-{boss_id.lower()}-paused")
        time.sleep(1.2)
        frozen, _ = self.boss(self.tree(), boss_id)
        if frozen != tag:
            raise RuntimeError("Paused guardian HP/phase/clock continued to advance: " + boss_id)
        paused_clock = number(fields["clock"])
        root = self.tree()
        self.click(self.exact_id("survivor_resume", root), settle=0)
        time.sleep(.8)
        root = self.pause()
        if any(n.get("resource-id", "").startswith("survivor_boss:") for n in root.iter("node")):
            _, resumed = self.boss(root, boss_id)
            if number(resumed["clock"]) <= paused_clock:
                raise RuntimeError("Guardian practice did not resume its actual simulation clock")
            progression = {"resume_observation": "boss_clock_advanced",
                           "clock_resumed": number(resumed["clock"])}
            back = self.exact_id("survivor_practice_back", root)
        else:
            back = resumed_practice_defeat(root, boss_id, fields, self.width, self.height)
            self.capture(f"guardian-{ordinal:02d}-{boss_id.lower()}-resumed-defeat")
            progression = {"resume_observation": "positive_hero_hp_to_practice_defeat",
                           "hero_hp_paused": number(fields["heroHp"]), "hero_hp_after": 0}
        self.step("guardian-practice-" + boss_id.lower(), json.dumps({"boss": boss_id,
                  "hp": fields["hp"], "max_hp": fields["maxHp"], "phase": fields["phase"],
                  "clock_paused": paused_clock, **progression,
                  "warnings": warnings, "casts": casts, "objects": objects,
                  "invulnerability": False, "fixture": False}))
        if back is None:
            raise RuntimeError("The public guardian-practice return action is missing")
        self.click(back, settle=.6)
        self.page("survivor_practice_roster")
        after = economic_snapshot()
        if after != before:
            changed = [key for key in before if before[key] != after[key]]
            raise RuntimeError("Practice changed saved rewards/inventory/progress: " + ", ".join(changed))

    def run(self):
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Guardian UI smoke may run only on its isolated emulator")
        self.home()
        self.nav(("главная", "home"))
        entry_snapshot = economic_snapshot()
        if not self.click_label(("разлом эха", "echo rift"), scrolls=5):
            raise RuntimeError("Actual survivor portal entry is not reachable from Home")
        self.activity(PORTAL)
        self.recover_portal_lobby()
        self.tap_id("survivor_practice_open", top=True)
        self.capture("guardians-00-public-roster")
        # Portal entry may settle an earlier normal run. The no-reward boundary
        # starts at the public practice roster, before selecting or starting a duel.
        before = settled_economic_snapshot()
        self.step("practice-roster-economic-boundary", json.dumps({
            "home_sha256": snapshot_digest(entry_snapshot), "roster_sha256": snapshot_digest(before),
            "normal_portal_entry_settled_before_practice": True, "state_written_by_test": False}))
        for ordinal, boss_id in enumerate(BOSSES, 1):
            self.practice(boss_id, ordinal, before)
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.5)
        self.activity(PORTAL)
        self.find_id("survivor_practice_open", top=True)
        if economic_snapshot() != before:
            raise RuntimeError("Leaving the guardian roster changed saved inventory/progress")
        self.step("practice-no-economic-effects", json.dumps({"bosses": list(BOSSES),
                  "before_sha256": snapshot_digest(before), "after_sha256": snapshot_digest(economic_snapshot()),
                  "no_rewards_or_potion_consumption": True, "state_written_by_test": False}))
        self.assert_no_crash()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    result = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Actual public six-guardian practice, live art/objects, HP/phase/warnings, pause freeze and resume. Saved RPG economy/progress is read only to verify no rewards or potion consumption. No injected health/progress, hidden test lab, invulnerability, paid AI, physical integrations, FPS or long-run balance proof."}
    smoke = None
    try:
        smoke = SurvivorWorldSmoke(args.output)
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
