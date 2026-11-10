#!/usr/bin/env python3
"""Exercise the new World chrome through real controls without changing world data."""
from __future__ import annotations

import argparse
import json
import sys
import time
import traceback
from pathlib import Path

from android_smoke import PACKAGE, adb, haven_view
from storybook_smoke import StorybookSmoke


class WorldUiSmoke(StorybookSmoke):
    def required_chrome(self, root):
        names = ("world_resources", "world_adventure", "world_title", "world_destinations", "world_zoom", "world_overview")
        missing = [name for name in names if self.exact_id(name, root) is None]
        if missing:
            raise RuntimeError("World chrome is not visible/actionable: " + ", ".join(missing))
        return names

    def run(self):
        if adb("shell", "getprop", "ro.kernel.qemu").strip() != "1":
            raise RuntimeError("World UI smoke may run only on its isolated emulator")
        self.home()
        self.nav(("мир", "world"))
        root = self.wait_village()
        names = self.required_chrome(root)
        hero = self.hero_status(root)
        self.capture("world-01-new-interface")
        self.step("world-chrome-present", json.dumps({"visible_controls": names, "fixture": False}))

        self.click(self.exact_id("world_overview", root), settle=.6)
        root = self.wait_village()
        overview = haven_view(root)
        if self.moved(hero, self.hero_status(root)):
            raise RuntimeError("World overview moved the hero instead of only the camera")
        self.capture("world-02-overview")

        self.click(self.exact_id("world_destinations", root), settle=.5)
        root = self.tree()
        if self.find(("места убежища", "village destinations"), root) is None:
            raise RuntimeError("New world destinations control did not open the actual list")
        self.capture("world-03-destinations")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(.5)
        root = self.wait_village()
        self.click(self.exact_id("world_zoom", root), settle=.6)
        root = self.wait_village()
        zoomed = haven_view(root)
        if zoomed[0] <= overview[0]:
            raise RuntimeError("The redesigned zoom control did not change the actual viewport scale")
        if self.moved(hero, self.hero_status(root)):
            raise RuntimeError("Zooming moved the hero")
        self.capture("world-04-zoom")
        self.step("world-camera-controls", json.dumps({"overview": overview, "zoomed": zoomed,
                  "hero_unchanged": True, "fixture": False}))
        self.assert_no_crash()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    result = {"success": False, "package": PACKAGE, "steps": [],
              "scope": "Actual redesigned world resources/title/adventure/controls and destinations list; overview and zoom operate on the unchanged map, without moving the hero. No state fixtures, purchases or resource grants. Full movement/NPC/bridge/Forge regressions run in the fresh baseline."}
    smoke = None
    try:
        smoke = WorldUiSmoke(args.output)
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
