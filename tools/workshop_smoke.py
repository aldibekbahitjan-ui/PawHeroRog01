#!/usr/bin/env python3
"""Additional 0.12 native checks after android_smoke.py on an isolated emulator.

The first case earns loot through a real, unmodified Survivor fight. Later cases
use an explicitly labelled economy-only fixture to reach crafting/harvest UI in
reasonable CI time. They are integration tests, not proof of earning that fixture.
No production debug grants or fabricated device/health records are involved.
"""
from __future__ import annotations

import argparse
import copy
import json
import re
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

from android_smoke import MAIN, PACKAGE, PORTAL, ROG, Smoke, adb

MATERIALS = ("wood", "slime", "stone", "ironScrap", "runeDust", "spiritShard",
             "toxicSpores", "graveBone", "wardenSeal", "swampHeart", "lichSigil")
WARRIOR = {"iron_sword", "warden_breaker", "scout_armor", "guardian_plate"}
MAGE = {"ember_staff", "lunar_wand", "astral_robe", "frostweave_mantle"}
POTIONS = {"moonstep_potion", "bloodroot_tonic", "frostguard_elixir", "hunters_brew", "focus_potion"}
PROGRESS = "no_backup/progress_v1.json"
CHECKPOINT = "no_backup/rog_run_checkpoint_v1.json"


def private_json(path: str) -> dict:
    raw = adb("exec-out", "run-as", PACKAGE, "cat", path)
    value = json.loads(raw)
    if not isinstance(value, dict):
        raise RuntimeError("Unexpected private test record shape")
    return value


def meta() -> dict:
    return private_json(PROGRESS)["state"]["rpgMeta"]


def eventually(check, description: str, timeout: float = 15):
    deadline = time.monotonic() + timeout
    while True:
        try:
            value = check()
        except (subprocess.SubprocessError, json.JSONDecodeError, OSError):
            # An initial checkpoint may not have been created yet. Its absence
            # is transient only inside this bounded condition wait.
            value = None
        if value:
            return value
        if time.monotonic() >= deadline:
            raise RuntimeError(description)
        time.sleep(.4)


def center_in_scroll_viewport(tree: ET.Element, node: ET.Element, width: int, height: int) -> bool:
    values = re.findall(r"-?\d+", node.get("bounds", ""))
    if len(values) != 4:
        return False
    x1, y1, x2, y2 = map(int, values)
    cx, cy = (x1 + x2) / 2, (y1 + y2) / 2
    if not (0 < cx < width and 0 < cy < height):
        return False
    parents = {child: parent for parent in tree.iter("node") for child in parent}
    parent = parents.get(node)
    while parent is not None:
        if parent.get("scrollable") == "true":
            bounds = re.findall(r"-?\d+", parent.get("bounds", ""))
            if len(bounds) == 4:
                left, top, right, bottom = map(int, bounds)
                if not (left + 2 < cx < right - 2 and top + 2 < cy < bottom - 2):
                    return False
        parent = parents.get(parent)
    return True


def scroll_gesture(tree: ET.Element, width: int, height: int, toward_top: bool = False) -> dict:
    """Use the foreground vertical list's visible bounds, including modal lists."""
    candidates = []
    for node in tree.iter("node"):
        if node.get("scrollable") != "true" or node.get("enabled", "true") != "true":
            continue
        values = re.findall(r"-?\d+", node.get("bounds", ""))
        if len(values) != 4:
            continue
        left, top, right, bottom = map(int, values)
        left, top, right, bottom = max(0, left), max(0, top), min(width, right), min(height, bottom)
        if right - left > width * .45 and bottom - top > height * .12:
            candidates.append((node, left, top, right, bottom))
    if not candidates:
        raise RuntimeError("No visible vertical scroll container for the requested workshop action")
    # A foreground dialog is emitted after its underlying workshop list.
    node, left, top, right, bottom = candidates[-1]
    first, last = ((.20, .80) if toward_top else (.80, .20))
    return {"resource_id": node.get("resource-id", ""), "bounds": [left, top, right, bottom],
            "from": [(left + right) // 2, round(top + (bottom - top) * first)],
            "to": [(left + right) // 2, round(top + (bottom - top) * last)]}


class WorkshopSmoke(Smoke):
    def exact_id(self, resource: str, root: ET.Element | None = None, *, enabled: bool = True):
        tree = root if root is not None else self.tree()
        return next((node for node in tree.iter("node")
                     if node.get("resource-id") == resource and self.visible(node)
                     and center_in_scroll_viewport(tree, node, self.width, self.height)
                     and (not enabled or node.get("enabled", "true") == "true")), None)

    def find_id(self, resource: str, *, top: bool = False, attempts: int = 10):
        for attempt in range(attempts + 1):
            root = self.tree()
            node = self.exact_id(resource, root)
            if node is not None:
                return node
            if attempt < attempts:
                self.scroll(toward_top=top, root=root)
        raise RuntimeError("Workshop UI action is not reachable: " + resource)

    def scroll(self, *, toward_top: bool = False, root: ET.Element | None = None):
        gesture = scroll_gesture(root if root is not None else self.tree(), self.width, self.height, toward_top)
        target = (gesture["resource_id"], tuple(gesture["bounds"]))
        if getattr(self, "_last_scroll_target", None) != target:
            self.step("ui-scroll-container", json.dumps(gesture))
            self._last_scroll_target = target
        adb("shell", "input", "swipe", *(str(value) for value in gesture["from"] + gesture["to"]), "350")
        time.sleep(.3)

    def tap_id(self, resource: str, *, top: bool = False):
        self.click(self.find_id(resource, top=top), settle=.5)

    def back(self):
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.6)

    def restart(self):
        adb("shell", "am", "force-stop", PACKAGE)
        self.home()

    def home_tab(self):
        self.home()
        home = self.exact_label(("главная", "home"))
        if home is not None:
            self.click(home, settle=.6)

    def open_building(self, building: str):
        self.home_tab()
        world = self.exact_label(("мир", "world"))
        if world is None:
            raise RuntimeError("World navigation missing before workshop entry")
        self.click(world, settle=.5)
        root = self.wait_village()
        destinations = self.find(("все места деревни", "village destinations"), root)
        if destinations is None:
            raise RuntimeError("Village destinations missing before workshop entry")
        self.click(destinations, settle=.4)
        names = {"forge": ("кузница", "forge"), "alchemy": ("алхимия", "alchemy"),
                 "storage": ("хранилище", "storage")}[building]
        for _ in range(5):
            node = self.exact_label(names)
            if node is not None:
                self.click(node, settle=.5)
                break
            self.scroll()
        else:
            raise RuntimeError("Actual village destination missing: " + building)
        deadline = time.monotonic() + 25
        while self.exact_id("workshop_" + building) is None:
            if time.monotonic() >= deadline:
                raise RuntimeError("Walking to workshop building did not open its real catalogue: " + building)
            time.sleep(.6)

    def scan_catalogue(self, prefix: str, wanted: set[str], name: str):
        seen: set[str] = set()
        for _ in range(16):
            root = self.tree()
            seen.update(node.get("resource-id", "")[len(prefix):] for node in root.iter("node")
                        if node.get("resource-id", "").startswith(prefix) and self.visible(node)
                        and center_in_scroll_viewport(root, node, self.width, self.height))
            if wanted <= seen:
                self.step(name, "Actual scrollable catalogue exposed " + ", ".join(sorted(wanted)))
                return
            self.scroll(root=root)
        raise RuntimeError(f"Catalogue {name} missing actual cards: {sorted(wanted - seen)}")

    def real_survivor_loot(self):
        """Play ordinary controls, collect actual drops, then let combat finish."""
        self.activity(PORTAL)
        before = meta()
        root = self.tree()
        resume = self.find(("продолжить забег",), root)
        if resume is None:
            raise RuntimeError("Baseline did not leave the actual Survivor fight paused")

        def bounds(node):
            return tuple(map(int, re.findall(r"-?\d+", node.get("bounds", ""))))

        # Cache real HUD geometry while Back has paused combat. A hierarchy dump
        # after resume can take longer than the stationary hero's remaining life.
        joystick = self.find(("джойстик движения",), root)
        if joystick is None:
            raise RuntimeError("Paused Survivor movement joystick is missing")
        jx1, jy1, jx2, jy2 = bounds(joystick)
        stick = ((jx1 + jx2) // 2, (jy1 + jy2) // 2)
        density = (jx2 - jx1) / 108  # Actual 108dp joystick, same density as its HUD.
        abilities = {}
        for key, title in (("dash", "рывок"), ("fireball", "искра"), ("push", "волна")):
            label = self.exact_label((title,), root)
            if label is None:
                raise RuntimeError("Paused Survivor ordinary ability label is missing: " + title)
            x1, y1, x2, _ = bounds(label)
            # Each actual 56dp button sits 5dp above its label. The pause sheet
            # occludes its clickable semantics, but leaves these labels visible.
            abilities[key] = ((x1 + x2) // 2, round(y1 - 33 * density))
        arena_y = (jy2 + bounds(resume)[1]) // 2

        def tap(point):
            adb("shell", "input", "tap", str(point[0]), str(point[1]))

        directions = ((1, 0), (0, 1), (-1, 0), (0, -1))

        def move(direction, duration):
            dx, dy = direction
            # Drag beyond the stick radius to reach full movement early. These
            # remain normal touchscreen gestures owned by the actual joystick.
            end_x = max(2, min(self.width - 3, stick[0] + dx * self.width * .55))
            end_y = max(2, min(jy2 + 24 * density, stick[1] + dy * self.height * .45))
            adb("shell", "input", "swipe", str(stick[0]), str(stick[1]),
                str(round(end_x)), str(round(end_y)), str(duration))

        def play_burst(index):
            direction = directions[index % len(directions)]
            if index == 0:
                # The inherited fight has ranged kills and uncollected drops.
                # Its initial facing is right; dash there before any slow dump.
                tap(abilities["dash"])
                move(direction, 2200)
            else:
                # Set real lastMoveDir before an ordinary dash, then use the
                # real aim-and-cast and repulsion controls to survive collecting.
                move(direction, 180)
                tap(abilities["dash"])
                tap(abilities["fireball"])
                dx, dy = direction
                tap((round(self.width * (.5 + dx * .22)), round(arena_y + dy * self.height * .13)))
                tap(abilities["push"])
                move(direction, 1700)
            # A durable completion means GameOver is already stable. Otherwise
            # Back's idempotent pause also keeps any newly opened power choice
            # paused; a blind HUD toggle could accidentally resume that overlay.
            if meta().get("totalRuns", 0) <= attempt_before.get("totalRuns", 0):
                adb("shell", "input", "keyevent", "KEYCODE_BACK")
            time.sleep(.1)

        def pick_power(tree):
            nodes = list(tree.iter("node"))
            marker = next((i for i, node in enumerate(nodes)
                           if "выбери дар для этого путешествия" in node.get("text", "").casefold()), None)
            if marker is None:
                return False
            # Only cards following the actual level-up subtitle qualify. The
            # underlying pause sheet also has wide Continue/Return buttons.
            for node in nodes[marker + 1:]:
                if node.get("clickable") != "true" or not self.visible(node):
                    continue
                x1, y1, x2, y2 = bounds(node)
                if x2 - x1 > self.width * .65 and y2 - y1 > self.height * .045:
                    self.click(node, settle=.15)
                    return True
            raise RuntimeError("Real Survivor level-up has no reachable power card")

        def return_button(tree):
            # GameOver is drawn after the still-present pause sheet. Its own
            # return control must win over the obscured pause/abandon action.
            matches = [node for node in tree.iter("node") if self.visible(node)
                       and node.get("enabled", "true") == "true"
                       and node.get("text", "").strip().casefold() == "вернуться к порталу"]
            if not matches:
                raise RuntimeError("Saved Survivor GameOver return control is missing")
            return matches[-1]

        deadline = time.monotonic() + 240
        completed = []
        last_hud = []
        for attempt in range(1, 4):
            attempt_before = meta()
            self.step("earned-normal-run-start", json.dumps({"attempt": attempt, "fixture": False,
                      "inherited_paused_run": attempt == 1, "runs_before": attempt_before.get("totalRuns", 0),
                      "kills_before": attempt_before.get("totalKills", 0),
                      "materials_before": {key: attempt_before.get(key, 0) for key in MATERIALS},
                      "actual_joystick_center": stick, "actual_ability_centers": abilities}))
            if attempt == 1:
                self.click(resume, settle=.15)
            else:
                # A failed collection attempt is a real completed run, never a
                # reason to grant loot. Start another through the actual lobby.
                start, _ = self.scroll_find(("открыть портал",), attempts=5)
                self.click(start, settle=.4)
            burst = 0
            while time.monotonic() < deadline:
                play_burst(burst)
                burst += 1
                root = self.tree()
                if self.find(("память путешествия", "свет остаётся с тобой"), root) is not None:
                    def saved_result():
                        tree = self.tree()
                        if self.find(("твоя история и собранные награды сохранены",), tree) is None:
                            return None
                        stored = meta()
                        return (tree, stored) if stored.get("totalRuns", 0) > attempt_before.get("totalRuns", 0) else None

                    root, after = eventually(saved_result,
                        "Finished real Survivor GameOver did not confirm a durable saved result", timeout=25)
                    kills = after.get("totalKills", 0) - attempt_before.get("totalKills", 0)
                    delta = {key: after.get(key, 0) - attempt_before.get(key, 0) for key in MATERIALS
                             if after.get(key, 0) > attempt_before.get(key, 0)}
                    completed.append({"attempt": attempt, "actual_kills": kills, "collected_material_delta": delta,
                                      "runs_before": attempt_before.get("totalRuns", 0),
                                      "runs_after": after.get("totalRuns", 0), "movement_bursts": burst})
                    if kills > 0 and delta:
                        cumulative_kills = after.get("totalKills", 0) - before.get("totalKills", 0)
                        cumulative_delta = {key: after.get(key, 0) - before.get(key, 0) for key in MATERIALS
                                            if after.get(key, 0) > before.get(key, 0)}
                        if cumulative_kills <= 0 or not cumulative_delta:
                            raise RuntimeError("Completed Survivor loot did not increase actual cumulative inventory")
                        self.capture("earned-01-real-survivor-loot")
                        self.step("earned-monster-materials", json.dumps({"fixture": False,
                                  "actual_kills": cumulative_kills, "collected_material_delta": cumulative_delta,
                                  "saved_completed_run": True, "normal_combat_attempts": completed}))
                        self.click(return_button(root), settle=.8)
                        self.home_tab()
                        return
                    self.capture(f"earned-empty-survivor-attempt-{attempt}")
                    self.step("earned-empty-normal-run", json.dumps(completed[-1]))
                    self.click(return_button(root), settle=.5)
                    break
                last_hud = [node.get("text", "") for node in root.iter("node")
                            if self.visible(node) and node.get("text")][:12]
                if not pick_power(root):
                    resume = self.find(("продолжить забег",), root)
                    if resume is None:
                        raise RuntimeError("Normal Survivor control burst did not reach pause, power choice or GameOver: "
                                           + json.dumps({"attempt": attempt, "movement_bursts": burst,
                                                         "completed_runs": completed, "hud": last_hud}))
                    self.click(resume, settle=.15)
            else:
                raise RuntimeError("Normal Survivor combat exceeded four minutes: "
                                   + json.dumps({"completed_runs": completed, "attempt": attempt,
                                                 "movement_bursts": burst, "last_hud": last_hud}))
        raise RuntimeError("Three normally completed Survivor fights did not earn collected killed-monster loot: "
                           + json.dumps({"completed_runs": completed, "last_hud": last_hud}))

    def install_economy_fixture(self):
        stored = private_json(PROGRESS)
        original = copy.deepcopy(stored)
        state = stored["state"]
        economy = state["rpgMeta"]
        runs = economy.get("totalRuns", 0)
        changes = dict(storageBuilt=True, storageLevel=2, forgeBuilt=True, forgeLevel=2,
                       alchemyBuilt=True, alchemyLevel=1, workshopSchemaVersion=1,
                       craftedForgeItemIds=[], forgeItemLevels={}, equippedForgeItemIds=[],
                       activeCombatKit="SPIRIT_DEFAULT", brewedPotionIds=[], selectedPotionId="",
                       workshopRunPreparations=[], moonHerb=0, bloodHerb=4, frostHerb=4,
                       moonSeeds=2, bloodSeeds=2, frostSeeds=2,
                       gardenPlots=[{"seedId": "moon", "plantedAtRun": max(0, runs - 1), "readyAtRun": runs}]
                                   + [{"seedId": "", "plantedAtRun": 0, "readyAtRun": 0} for _ in range(5)])
        changes.update({key: 120 if key not in {"wardenSeal", "swampHeart", "lichSigil"} else 5
                        for key in MATERIALS})
        economy.update(changes)
        # This assertion intentionally excludes only the economy; no identity,
        # health, daily goals, history, training or diary fixture is created.
        assert {k: v for k, v in state.items() if k != "rpgMeta"} == {
            k: v for k, v in original["state"].items() if k != "rpgMeta"}
        raw = json.dumps(stored, ensure_ascii=False, separators=(",", ":")).encode()
        adb("shell", "am", "force-stop", PACKAGE)
        for path in (PROGRESS, "no_backup/progress_previous_v1.json"):
            subprocess.run(["adb", "shell", "-T", "run-as", PACKAGE, "tee", path], input=raw,
                           stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, timeout=30, check=True)
        adb("shell", "run-as", PACKAGE, "rm", "-f", CHECKPOINT, CHECKPOINT + ".bak")
        if private_json(PROGRESS) != stored:
            raise RuntimeError("Isolated economy fixture read-back mismatch")
        self.step("fixture-scope", "Economy-only fixture installed on isolated emulator: built workshops, materials and one ripe plot; all non-economy state preserved. Fixture materials are not earned-loot evidence.")
        self.home_tab()
        eventually(lambda: meta().get("wood") == 120, "Storage above 25 was truncated on startup")
        self.restart()
        if meta().get("wood") != 120:
            raise RuntimeError("Upgraded storage lost materials above 25 after process restart")
        self.step("fixture-storage-restart", "120 wood persisted with storage Lv.2; initialization did not truncate it to 25")

    def equipment(self):
        self.open_building("forge")
        self.tap_id("workshop_tab_warrior")
        self.scan_catalogue("workshop_gear:", WARRIOR, "fixture-warrior-four-items")
        self.tap_id("workshop_tab_mage", top=True)
        self.scan_catalogue("workshop_gear:", MAGE, "fixture-mage-four-items")
        self.capture("fixture-02-mage-catalogue")
        self.tap_id("workshop_tab_warrior", top=True)
        before = meta()
        self.tap_id("workshop_craft:iron_sword")
        eventually(lambda: meta().get("forgeItemLevels", {}).get("iron_sword") == 1,
                   "Actual Forge craft did not produce level-I sword")
        after_craft = meta()
        if after_craft["wood"] != before["wood"] - 6 or after_craft["ironScrap"] != before["ironScrap"] - 8:
            raise RuntimeError("Forge craft did not spend its exact recipe")
        self.tap_id("workshop_upgrade:iron_sword")
        eventually(lambda: meta().get("forgeItemLevels", {}).get("iron_sword") == 2,
                   "Actual Forge upgrade did not produce level-II sword")
        upgraded = meta()
        if upgraded["wood"] != after_craft["wood"] - 12 or upgraded["ironScrap"] != after_craft["ironScrap"] - 16:
            raise RuntimeError("Forge upgrade did not spend its exact level-II recipe")
        self.tap_id("workshop_equip:iron_sword")
        eventually(lambda: "iron_sword" not in meta().get("equippedForgeItemIds", []),
                   "Forge unequip did not remove weapon from actual loadout")
        self.tap_id("workshop_equip:iron_sword")
        eventually(lambda: "iron_sword" in meta().get("equippedForgeItemIds", []),
                   "Forge equip did not restore weapon to actual loadout")
        self.capture("fixture-03-crafted-upgraded-equipped")
        expected = {key: meta().get(key) for key in ("wood", "ironScrap", "forgeItemLevels", "equippedForgeItemIds")}
        self.restart()
        if {key: meta().get(key) for key in expected} != expected:
            raise RuntimeError("Forged item, upgrade, loadout or paid resources changed after restart")
        self.step("fixture-forge-transactions", "Actual UI crafted sword I, paid exact recipe, upgraded to II, unequipped/equipped and preserved loadout/materials after force-stop; materials came from labelled fixture")

    def storage_and_alchemy(self):
        self.open_building("storage")
        self.scan_catalogue("workshop_material:", set(MATERIALS), "fixture-storage-eleven-materials")
        self.capture("fixture-04-storage")
        self.open_building("alchemy")
        self.scan_catalogue("workshop_potion:", POTIONS, "fixture-alchemy-five-potions")
        self.tap_id("workshop_open_garden", top=True)
        if self.exact_id("workshop_garden") is None:
            raise RuntimeError("Actual garden did not open from Alchemy")
        before = meta()
        self.tap_id("garden_harvest:0")
        eventually(lambda: meta().get("moonHerb") == before.get("moonHerb", 0) + 2,
                   "Ripe fixture plot did not yield two actual herbs through harvest UI")
        if meta().get("gardenPlots", [{}])[0].get("seedId") != "":
            raise RuntimeError("Harvested plot did not become empty")
        self.capture("fixture-05-garden-harvest")
        self.tap_id("workshop_garden_alchemy")
        before = meta()
        self.tap_id("workshop_brew:moonstep_potion")
        eventually(lambda: meta().get("brewedPotionIds", []).count("moonstep_potion") == 1,
                   "Actual Alchemy brew did not put potion on shelf")
        if meta().get("moonHerb") != before["moonHerb"] - 2:
            raise RuntimeError("Actual Alchemy brew did not spend two harvested herbs")
        self.tap_id("workshop_prepare:moonstep_potion")
        eventually(lambda: meta().get("selectedPotionId") == "moonstep_potion",
                   "Actual prepare action did not select exactly one potion")
        self.capture("fixture-06-potion-prepared")
        self.step("fixture-garden-alchemy", "Actual UI harvested labelled ripe plot, brewed Moonstep from its two herbs and selected one bottle; no fabricated health or device activity")

    def potion_start_once(self):
        self.home_tab()
        if not self.click_label(("начать путь", "begin your journey", "в поход"), scrolls=3):
            raise RuntimeError("Normal Rog entry missing for potion consumption check")
        self.activity(ROG)
        def prepared():
            saved = private_json(CHECKPOINT)
            return saved if saved.get("workshopPrepared") and saved.get("workshopPreparation") else None
        checkpoint = eventually(prepared, "Rog start did not persist an immutable workshop snapshot", timeout=25)
        preparation = checkpoint["workshopPreparation"]
        if preparation.get("potionId") != "moonstep_potion" or "iron_sword" not in preparation.get("gearIds", []):
            raise RuntimeError("New Rog run did not snapshot selected potion and equipped sword")
        current = meta()
        if current.get("brewedPotionIds", []).count("moonstep_potion") != 0 or current.get("selectedPotionId"):
            raise RuntimeError("Rog run start did not consume exactly the selected bottle")
        if preparation.get("bonuses", {}).get("dodgePercent", 0) < 6 or preparation.get("bonuses", {}).get("attackBonus", 0) < 4:
            raise RuntimeError("Rog snapshot is missing actual potion or upgraded weapon bonuses")
        self.capture("fixture-07-rog-prepared", hierarchy=False)
        self.restart()
        self.home_tab()
        if not self.click_label(("начать путь", "begin your journey", "в поход"), scrolls=3):
            raise RuntimeError("Normal Rog re-entry missing after process restart")
        self.activity(ROG)
        restored = eventually(prepared, "Prepared Rog checkpoint did not restore after process death", timeout=20)
        if restored.get("runId") != checkpoint.get("runId") or restored.get("workshopPreparation") != preparation:
            raise RuntimeError("Rog process restart replaced its immutable workshop loadout/potion snapshot")
        if meta().get("brewedPotionIds", []).count("moonstep_potion") != 0:
            raise RuntimeError("Restored Rog run recreated a consumed bottle")
        preparations = [p for p in meta().get("workshopRunPreparations", []) if p.get("runId") == checkpoint.get("runId")]
        if len(preparations) != 1:
            raise RuntimeError("Run preparation receipt was duplicated during process restart")
        self.capture("fixture-08-rog-snapshot-restored", hierarchy=False)
        self.step("fixture-potion-once", "Normal Rog start consumed one selected bottle, snapshotted level-II weapon and real bonuses; same run/snapshot/one receipt survived force-stop without another charge")

    def run_workshop(self):
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Economy fixtures require an isolated Android emulator")
        package = adb("shell", "dumpsys", "package", PACKAGE)
        if not re.search(r"\bversionCode=120\b", package) or not re.search(r"(?m)^\s*versionName=0\.12\.0-workshop\s*$", package):
            raise RuntimeError("Workshop check requires the actual 120 / 0.12.0-workshop APK")
        self.real_survivor_loot()
        self.install_economy_fixture()
        self.equipment()
        self.storage_and_alchemy()
        self.potion_start_once()
        self.assert_no_crash()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=Path("build/device-smoke-workshop/workshop"))
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Additional native 0.12 tests. FIRST: real Survivor continuation and up to two ordinary lobby retries, actual joystick/dash/aimed-skill controls, natural combat/death, GameOver saved confirmation and collected monster materials saved to actual inventory without modifying state. Empty completed runs are reported and never count as earned-loot proof. THEN: labelled isolated economy fixture (built workshops/materials/one ripe plot) exercises catalogue counts, exact craft/upgrade costs, equip/unequip, restart, harvest/brew, one selected potion and same Rog preparation after process death. Non-economy/profile/health records are preserved. Fixture materials are not claimed as earned loot. No physical integrations, balance or FPS coverage."}
    smoke = None
    try:
        smoke = WorkshopSmoke(args.output)
        smoke.run_workshop()
        report["success"] = True
    except Exception as exc:
        report.update(error=str(exc), traceback=traceback.format_exc())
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
