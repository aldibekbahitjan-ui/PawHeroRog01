"""Fail-closed checks for interpreting real native expedition observations."""
import copy
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

from expedition_smoke import (assert_fresh_map, assert_frozen, assert_locked_level,
                               durable_snapshot, eastern_exploration_route, expedition_entry_ready, expedition_state, movement_evidence,
                               pursuit_admission_observation, survey_map_observation)
from portal_collision_smoke import capture_device_frame_and_pause


def runtime(**changes):
    state = dict(level="1", phase="OVERWORLD", paused="true", seals="0", quota="3", discovered="0", zones="6",
                 pursued="false", bossDefeated="false", portalOpen="false", upgradeChoices="0", heroX="1800",
                 heroY="4330", hp="100", clock="100", wave="0", room="-1", zone="-1", discoveredIds="",
                 nearZoneX="760", nearZoneY="3480", entryInRange="false", entryAllowed="false", entryAction="")
    state.update(changes)
    return state


def tree(state):
    root = ET.Element("hierarchy")
    ET.SubElement(root, "node", {"resource-id": "expedition_state:" + ";".join(f"{k}={v}" for k, v in state.items())})
    return root


class ExpeditionObservationTests(unittest.TestCase):
    def test_restart_can_observe_the_actual_interruption_dialog_without_the_underlying_window(self):
        dialog = ET.fromstring('<hierarchy><node><node text="Карта прервана"/>'
                               '<node resource-id="expedition_interrupted_ack" enabled="true"/></node></hierarchy>')
        self.assertFalse(expedition_entry_ready(dialog))
        self.assertTrue(expedition_entry_ready(dialog, allow_interrupted=True))
        lobby = ET.fromstring('<hierarchy><node resource-id="expedition_lobby"/></hierarchy>')
        self.assertTrue(expedition_entry_ready(lobby))
        unrelated = ET.fromstring('<hierarchy><node text="Карта прервана"/><node resource-id="android:id/button1"/></hierarchy>')
        self.assertFalse(expedition_entry_ready(unrelated, allow_interrupted=True))

    def test_actual_paused_initial_state(self):
        actual = expedition_state(tree(runtime()))
        assert_fresh_map(actual)
        assert_frozen(actual, dict(actual))

    def test_live_dead_nonfinite_and_inconsistent_metadata_rejected(self):
        for change in (dict(paused="false"), dict(hp="0"), dict(hp=""), dict(heroX="NaN"), dict(clock="Infinity"),
                       dict(seals="7"), dict(discovered="7"), dict(quota="0"), dict(level="11"),
                       dict(discovered="2", discoveredIds="1,1"), dict(discovered="1", discoveredIds="")):
            with self.subTest(change=change), self.assertRaises(RuntimeError):
                expedition_state(tree(runtime(**change)))

    def test_duplicate_runtime_cannot_be_accepted(self):
        root = tree(runtime())
        root.append(copy.deepcopy(root[0]))
        with self.assertRaises(RuntimeError):
            expedition_state(root)

    def test_route_uses_actual_eastern_entry_and_preserves_river_road(self):
        route = eastern_exploration_route(runtime(entries="0,760,3480,false|1,2827,3502,false|2,2850,1040,false"))
        self.assertEqual(route, [(2940., 4050.), (2827., 3502.)])
        with self.assertRaises(RuntimeError):
            eastern_exploration_route(runtime(entries="1,NaN,3500,false"))
        with self.assertRaises(RuntimeError):
            eastern_exploration_route(runtime(entries="0,760,3480,false|1,2827,3502,true"))

    def test_pause_cannot_advance_clock_health_or_position(self):
        for key, value in (("clock", "101"), ("hp", "99"), ("heroX", "1801"), ("discovered", "1")):
            with self.subTest(key=key), self.assertRaises(RuntimeError):
                assert_frozen(runtime(), runtime(**{key: value}))

    def test_pursuit_entry_evidence_requires_actual_in_range_block(self):
        self.assertFalse(pursuit_admission_observation(runtime(pursued="true")))
        self.assertTrue(pursuit_admission_observation(runtime(pursued="true", entryInRange="true")))
        with self.assertRaises(RuntimeError):
            pursuit_admission_observation(runtime(pursued="true", entryInRange="true", entryAllowed="true"))

    def test_survey_text_agrees_with_runtime_and_never_exposes_unknown_entrances(self):
        # Realistic UIAutomator text is scoped to the tagged survey. Unrelated
        # screen text must not supply its count or accidentally enter its legend.
        root = ET.fromstring('''<hierarchy><node resource-id="expedition_survey_map">
            <node text="Входы: 1/6"/><node text="2 · без печати · Корневое логово 2"/>
            <node text="● ты  ·  ○ вход  ·  ◉ страж"/></node>
            <node text="6 · unrelated lobby title"/></hierarchy>''')
        state = runtime(discovered="1", discoveredIds="1")
        self.assertEqual(survey_map_observation(root, state)["displayed_known_ids"], [1])
        with self.assertRaises(RuntimeError):
            survey_map_observation(root, runtime(discovered="0", discoveredIds=""))
        root[0][0].set("text", "Входы: 0/6")
        with self.assertRaises(RuntimeError):
            survey_map_observation(root, state)
        root[0][0].set("text", "Входы: 1/6")
        root[0][1].set("text", "3 · без печати · Неоткрытая пещера")
        with self.assertRaises(RuntimeError):
            survey_map_observation(root, state)
        with self.assertRaises(RuntimeError):
            survey_map_observation(ET.Element("hierarchy"), state)

    def test_fresh_map_rejects_restored_objectives_and_unlocked_return(self):
        for change in (dict(seals="1"), dict(level="2"), dict(phase="ROOM"), dict(portalOpen="true")):
            with self.subTest(change=change), self.assertRaises(RuntimeError):
                assert_fresh_map(runtime(**change))

    def test_movement_requires_real_displacement_elapsed_time_and_discovery(self):
        after = runtime(heroX="900", clock="1200", discovered="1", discoveredIds="2")
        self.assertEqual(movement_evidence(runtime(), after)["new_entrance_ids"], ["2"])
        for change in (dict(heroX="1800"), dict(clock="100"), dict(discovered="0", discoveredIds="")):
            with self.subTest(change=change), self.assertRaises(RuntimeError):
                movement_evidence(runtime(), dict(after, **change))

    def test_locked_row_requires_disabled_control_and_unchanged_saved_selection(self):
        state = durable_snapshot({"expedition": {}, "rpgMeta": {"wood": 3}})
        node = ET.Element("node", {"resource-id": "expedition_level_2", "enabled": "false",
                                  "content-desc": "Уровень 2 · закрыт", "bounds": "[16,500][400,620]"})
        assert_locked_level(node, state, copy.deepcopy(state))
        changed = copy.deepcopy(state)
        changed["campaign"]["selectedLevelId"] = 2
        with self.assertRaises(RuntimeError):
            assert_locked_level(node, state, changed)
        node.set("enabled", "true")
        with self.assertRaises(RuntimeError) as failed:
            assert_locked_level(node, state, state)
        for actual in ('"resource-id": "expedition_level_2"', '"enabled": "true"',
                       '"content-desc": "Уровень 2 · закрыт"', '"bounds": "[16,500][400,620]"'):
            self.assertIn(actual, str(failed.exception))
        with self.assertRaises(RuntimeError) as missing:
            assert_locked_level(None, state, state)
        self.assertIn('"resource-id": null', str(missing.exception))

    def test_actual_compose_locked_row_can_label_a_child_but_cannot_borrow_an_outside_label(self):
        # Captured from CI3 on Android29; the tagged selectable is disabled,
        # while Compose puts its accessible label on a non-clickable child.
        path = Path(__file__).parent / "fixtures/expedition-locked-row-ci3.xml"
        row = ET.parse(path).getroot()
        state = durable_snapshot({"expedition": {}, "rpgMeta": {"wood": 3}})
        self.assertEqual(row.get("content-desc"), "")
        assert_locked_level(row, state, copy.deepcopy(state))
        enabled_row = copy.deepcopy(row)
        enabled_row.set("enabled", "true")
        with self.assertRaises(RuntimeError):
            assert_locked_level(enabled_row, state, state)
        for child in row.iter("node"):
            if "закрыт" in child.get("content-desc", ""):
                child.set("content-desc", "")
        outside = ET.Element("hierarchy")
        outside.append(row)
        ET.SubElement(outside, "node", {"content-desc": "Уровень 2 · закрыт"})
        with self.assertRaises(RuntimeError):
            assert_locked_level(row, state, state)

    def test_durable_snapshot_preserves_material_and_echo_changes(self):
        state = {"expedition": {}, "rpgMeta": {"wood": 3, "workshopRunPreparations": ["receipt"]}}
        before = durable_snapshot(state)
        state["rpgMeta"]["workshopRunPreparations"] = []
        self.assertEqual(before, durable_snapshot(state))
        state["rpgMeta"]["wood"] = 4
        self.assertNotEqual(before, durable_snapshot(state))
        state["expedition"]["latestEcho"] = {"id": "actual-death"}
        self.assertNotEqual(before["campaign"], durable_snapshot(state)["campaign"])

    def test_back_precedes_device_compression_and_transfer(self):
        calls = []
        def fake_adb(*args, **kwargs):
            calls.append((args, kwargs))
            return b"\x89PNG\r\n\x1a\nactual" if args[0] == "exec-out" else ""
        with tempfile.TemporaryDirectory() as directory, patch("portal_collision_smoke.adb", side_effect=fake_adb):
            capture_device_frame_and_pause(Path(directory), "actual-exploration", ["input tap 1 2", "input swipe 1 2 3 4 800"])
            commands = calls[0][0][1].splitlines()
            self.assertEqual(commands[-2], "input keyevent KEYCODE_BACK")
            self.assertTrue(commands[-1].startswith("screencap -p /sdcard/pawhero-collision-"))
            self.assertEqual(calls[1][0][:2], ("exec-out", "cat"))
            self.assertEqual(calls[-1][0][:3], ("shell", "rm", "-f"))
            self.assertEqual(calls[1][0][-1], calls[-1][0][-1])

    def test_capture_rejects_non_touch_commands_and_invalid_png(self):
        with tempfile.TemporaryDirectory() as directory, patch("portal_collision_smoke.adb", return_value=b"bad") as adb_mock:
            for name, actions in (("../escape", []), ("safe", ["run-as com.pawhero.rog cat state"]),
                                  ("safe", ["input tap 1 2; input keyevent BACK"])):
                with self.assertRaises(RuntimeError):
                    capture_device_frame_and_pause(Path(directory), name, actions)
            adb_mock.assert_not_called()
            with self.assertRaises(RuntimeError):
                capture_device_frame_and_pause(Path(directory), "safe", [])
            self.assertFalse((Path(directory) / "safe.png").exists())
            self.assertEqual(adb_mock.call_args.args[:3], ("shell", "rm", "-f"))


if __name__ == "__main__":
    unittest.main()
