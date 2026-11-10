#!/usr/bin/env python3
"""Real 0.13 coach/journal UI actions after a fresh baseline, without state fixtures.

Runs only on an isolated emulator. It never substitutes profile, health or AI
records and never sends a paid/network AI request. Manual water/meal input is
ordinary app UI input; private progress is read only to verify durability.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import subprocess
import sys
import time
import traceback
import xml.etree.ElementTree as ET
from pathlib import Path

from android_smoke import MAIN, PACKAGE, Smoke, adb
from workshop_smoke import center_in_scroll_viewport, scroll_gesture


def saved_state() -> dict:
    value = json.loads(adb("exec-out", "run-as", PACKAGE, "cat", "no_backup/progress_v1.json"))
    return value["state"]


def eventually(check, message: str, seconds: float = 12):
    deadline = time.monotonic() + seconds
    while True:
        value = check()
        if value:
            return value
        if time.monotonic() >= deadline:
            raise RuntimeError(message)
        time.sleep(.4)


def text_of(node: ET.Element) -> str:
    return " ".join(filter(None, (child.get("text", "") for child in node.iter("node")))).strip()


class StorybookSmoke(Smoke):
    def exact_id(self, name: str, root: ET.Element | None = None, *, enabled: bool = True):
        tree = root if root is not None else self.tree()
        return next((n for n in tree.iter("node") if n.get("resource-id") == name and self.visible(n)
                     and center_in_scroll_viewport(tree, n, self.width, self.height)
                     and (not enabled or n.get("enabled", "true") == "true")), None)

    def scroll(self, *, top: bool = False, root: ET.Element | None = None):
        gesture = scroll_gesture(root if root is not None else self.tree(), self.width, self.height, top)
        adb("shell", "input", "swipe", *(str(v) for v in gesture["from"] + gesture["to"]), "350")
        time.sleep(.4)

    def find_id(self, name: str, *, top: bool = False, attempts: int = 9, enabled: bool = True):
        for i in range(attempts + 1):
            root = self.tree()
            node = self.exact_id(name, root, enabled=enabled)
            if node is not None:
                return node
            if i < attempts:
                self.scroll(top=top, root=root)
        raise RuntimeError("Storybook UI action is not reachable: " + name)

    def tap_id(self, name: str, *, top: bool = False):
        self.click(self.find_id(name, top=top), settle=.6)

    def nav(self, labels: tuple[str, ...]):
        root = self.tree()
        node = self.exact_label(labels, root)
        if node is None:
            raise RuntimeError("Bottom navigation is missing: " + labels[0])
        self.click(node, settle=.8)

    def page(self, name: str):
        root = self.tree()
        if not any(n.get("resource-id") == name for n in root.iter("node")):
            raise RuntimeError("Expected actual page missing: " + name)
        return root

    def type_id(self, name: str, text: str):
        self.tap_id(name)
        adb("shell", "input", "keyevent", "KEYCODE_MOVE_END", *("KEYCODE_DEL",) * 80)
        if text:
            adb("shell", "input", "text", text)
        time.sleep(.35)

    def require_text(self, text: str, *, attempts: int = 7):
        for i in range(attempts + 1):
            root = self.tree()
            node = self.find((text,), root)
            if node is not None and center_in_scroll_viewport(root, node, self.width, self.height):
                return node
            if i < attempts:
                self.scroll(root=root)
        raise RuntimeError("Saved journal text is not visible: " + text)

    def return_to_app(self):
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.5)
        self.home()

    def coach(self):
        self.home()
        self.nav(("тренер", "coach", "trainer"))
        self.page("coach_page")
        self.capture("coach-01-lumi-chat")
        before = saved_state()
        self.type_id("coach_input", "Recovery")
        self.hide_keyboard()
        field = self.find_id("coach_input", enabled=False)
        if "Recovery" not in text_of(field):
            raise RuntimeError("Actual coach input did not retain the user's draft")
        send = self.find_id("coach_send", enabled=False)
        if send.get("enabled", "true") != "true":
            raise RuntimeError("Coach send remains disabled for a non-empty draft")
        self.capture("coach-02-draft-input")
        self.type_id("coach_input", "")
        self.hide_keyboard()
        send = self.find_id("coach_send", enabled=False)
        if send.get("enabled", "true") != "false":
            raise RuntimeError("Empty coach input must not submit a request")
        after = saved_state()
        if after.get("chatHistory", []) != before.get("chatHistory", []):
            raise RuntimeError("A draft created a fabricated AI conversation")
        self.step("coach-draft-only", "Typed and cleared a real draft; send availability changed; no request sent and chat history unchanged")

        self.tap_id("coach_technique", top=True)
        self.deny_permissions()
        self.capture("coach-03-technique-training")
        self.tap_id("coach_chat", top=True)
        self.page("coach_page")
        self.tap_id("coach_workout")
        self.deny_permissions()
        self.capture("coach-04-workout-entry")
        self.tap_id("coach_chat", top=True)
        self.tap_id("coach_food_photo", top=True)
        self.deny_permissions()
        # A device without a camera app may show only the app's explicit error;
        # a device with one may open its capture UI. Both return through Android.
        if "com.example.activitypet.phone.MainActivity" not in adb("shell", "dumpsys", "activity", "activities"):
            raise RuntimeError("Camera action unexpectedly lost the application's activity")
        self.return_to_app()
        self.nav(("тренер", "coach", "trainer"))
        self.page("coach_page")
        self.capture("coach-05-camera-return")
        self.step("coach-actions", "Technique/workout controls opened real training; photo action returned without granting camera or starting an AI request")

    def journal(self):
        self.nav(("дневник", "journal", "diary", "stats"))
        self.page("journal_page")
        self.capture("journal-01-overview")
        before = saved_state()
        before_water = before["stats"]["waterMl"]
        visible_before = text_of(self.find_id("journal_water_value"))
        self.tap_id("journal_water")
        eventually(lambda: saved_state()["stats"]["waterMl"] == before_water + 250,
                   "Journal +250 ml did not persist exactly one real manual water entry")
        self.scroll(top=True)
        visible_after = text_of(self.find_id("journal_water_value", top=True))
        if visible_after == visible_before:
            raise RuntimeError("Journal hydration display did not update after the real water entry")
        self.capture("journal-02-water-added")

        self.tap_id("journal_add_record")
        self.page("storybook_meal_entry")
        self.type_id("storybook_meal_name", "Oatmeal")
        self.hide_keyboard()
        self.type_id("storybook_meal_calories", "420")
        self.hide_keyboard()
        self.capture("journal-03-manual-meal")
        self.tap_id("storybook_meal_save")
        def recorded_meal():
            state = saved_state()
            matches = [m for m in state.get("mealDiary", [])
                       if m.get("dishName") == "Oatmeal" and m.get("calories") == 420]
            return matches[-1] if matches else None
        meal = eventually(recorded_meal, "Manual journal meal did not persist its real name and calories")
        after = saved_state()
        if (after["stats"].get("caloriesEaten", 0) != before["stats"].get("caloriesEaten", 0) + 420
                or after["stats"]["waterMl"] != before_water + 250):
            raise RuntimeError("Saving a manual meal changed unrelated water or the wrong calories")
        # Require the saved text in the actual list, without opening its details.
        self.find_id("journal_meal_" + meal["id"])
        self.require_text("Oatmeal")
        self.capture("journal-04-saved-record")

        today = saved_state()["stats"]["date"]
        # Select a real historical calendar day, even on Mondays. Missing records
        # remain missing; selection must not fabricate data or mutate progress.
        self.tap_id("journal_previous_week", top=True)
        prior = (dt.date.fromisoformat(today) - dt.timedelta(days=7)).isoformat()
        root = self.tree()
        if not any("journal_selected_date:" + prior in n.get("content-desc", "") for n in root.iter("node")):
            raise RuntimeError("Previous-week action did not select the corresponding historical day")
        self.find_id("journal_date_" + prior, top=True)
        self.capture("journal-05-historical-selection")
        if saved_state()["stats"] != after["stats"]:
            raise RuntimeError("Browsing a historical journal day altered today's records")
        self.tap_id("journal_today", top=True)
        self.tap_id("journal_date_" + today, top=True)
        self.capture("journal-05b-back-to-today")
        adb("shell", "am", "force-stop", PACKAGE)
        self.home()
        self.nav(("дневник", "journal", "diary", "stats"))
        self.page("journal_page")
        state = saved_state()
        if (state["stats"]["waterMl"] != before_water + 250
                or state["stats"].get("caloriesEaten", 0) != before["stats"].get("caloriesEaten", 0) + 420
                or not any(m.get("id") == meal["id"] and m.get("calories") == 420 for m in state.get("mealDiary", []))):
            raise RuntimeError("The real journal entry or hydration failed to survive process death")
        restored = text_of(self.find_id("journal_water_value"))
        if restored != visible_after:
            raise RuntimeError("Restarted journal hydration does not match its saved visible value")
        self.capture("journal-06-restored")
        self.step("journal-real-persistence", json.dumps({"water_before_ml": before_water,
                  "water_after_ml": state["stats"]["waterMl"], "meal_name": "Oatmeal", "added_calories": 420,
                  "same_saved_meal_id_after_restart": True, "fixture": False}))

    def run(self):
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("Storybook smoke may run only on its isolated emulator")
        self.coach()
        self.journal()
        self.assert_no_crash()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Actual UI only: coach draft/input, training entry and photo return; journal +250ml, manual 420kcal meal, previous-week/date selection, return to today and persistence after force-stop. No substituted state, live AI request, camera pose quality, physical integrations, frame-rate or gameplay-balance coverage."}
    smoke = None
    try:
        smoke = StorybookSmoke(args.output)
        smoke.run()
        report["success"] = True
    except Exception as error:
        report["error"] = str(error)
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
        (args.output / "report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    return 0 if report["success"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
