"""Captured native outcome regressions; no device or saved app state is used."""
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import Mock, patch
import xml.etree.ElementTree as ET

from survivor_world_smoke import SurvivorWorldSmoke, guardian_evasion_controls, resumed_practice_defeat


class GuardianEvasionTest(unittest.TestCase):
    def setUp(self):
        # Actual controls from retry 42956612017 survivor/failure.xml. The dash
        # Surface is clipped by the pause sheet; its ordinary label is complete.
        self.root = ET.fromstring('''<hierarchy><node bounds="[0,63][1080,1794]">
          <node content-desc="Джойстик движения" bounds="[32,1442][316,1726]" />
          <node content-desc="Рывок, восстанавливается" clickable="true" enabled="false" bounds="[581,1593][728,1650]" />
          <node text="Рывок" bounds="[610,1663][700,1726]" />
        </node></hierarchy>''')

    def controls(self):
        return guardian_evasion_controls(self.root, 1080, 1920)

    def test_captured_control_uses_full_joystick_and_dash_label_not_clipped_button(self):
        action = self.controls()
        self.assertEqual([174, 1584], action["joystick_from"])
        self.assertEqual([768, 1584], action["joystick_to"])
        self.assertEqual([655, 1576], action["dash_tap"])
        self.assertNotEqual([654, 1621], action["dash_tap"])

    def test_missing_or_ambiguous_joystick_cannot_produce_blind_swipe(self):
        stick = next(n for n in self.root.iter("node") if n.get("content-desc") == "Джойстик движения")
        stick.set("content-desc", "Другое")
        with self.assertRaisesRegex(RuntimeError, "unique actual joystick"):
            self.controls()
        stick.set("content-desc", "Джойстик движения")
        ET.SubElement(self.root, "node", dict(stick.attrib))
        with self.assertRaisesRegex(RuntimeError, "unique actual joystick"):
            self.controls()

    def test_clipped_or_partial_joystick_cannot_use_stale_geometry(self):
        stick = next(n for n in self.root.iter("node") if n.get("content-desc") == "Джойстик движения")
        stick.set("bounds", "[-10,1442][316,1726]")
        with self.assertRaisesRegex(RuntimeError, "clipped outside"):
            self.controls()
        stick.set("bounds", "[32,1600][316,1726]")
        with self.assertRaisesRegex(RuntimeError, "complete square"):
            self.controls()

    def test_unrelated_dash_label_cannot_derive_tap_outside_actual_hud(self):
        label = next(n for n in self.root.iter("node") if n.get("text") == "Рывок")
        label.set("bounds", "[610,500][700,563]")
        with self.assertRaisesRegex(RuntimeError, "does not align"):
            self.controls()

    def test_evasion_replaces_stationary_wait_and_only_uses_normal_touch_controls(self):
        smoke = SurvivorWorldSmoke.__new__(SurvivorWorldSmoke)
        smoke.capture, smoke.pause, smoke.step = Mock(), Mock(), Mock()
        smoke.activity, smoke.assert_no_crash = Mock(), Mock()
        with TemporaryDirectory() as output, patch("survivor_world_smoke.adb") as device, patch("survivor_world_smoke.time.sleep") as wait:
            smoke.output = Path(output)
            device.return_value = b"\x89PNG\r\n\x1a\nnative pixels"
            smoke.live_sample("attack", evasion=self.controls())
            self.assertEqual(device.return_value, (smoke.output / "attack.png").read_bytes())
        self.assertEqual([("shell", "input", "tap", "655", "1576"),
                          ("shell", "input", "swipe", "174", "1584", "768", "1584", "1100"),
                          ("exec-out", "screencap", "-p")],
                         [call.args for call in device.call_args_list])
        wait.assert_not_called()
        smoke.capture.assert_not_called()
        smoke.pause.assert_called_once_with()


class LiveCaptureOrderTest(unittest.TestCase):
    def sample(self, output, png):
        smoke = SurvivorWorldSmoke.__new__(SurvivorWorldSmoke)
        smoke.output = Path(output)
        self.events = []
        paused = ET.fromstring('<hierarchy><node resource-id="survivor_resume" /></hierarchy>')
        smoke.tree = Mock(side_effect=lambda: self.events.append(("paused-tree",)) or paused)
        smoke.exact_id = Mock(return_value=object())
        smoke.activity = Mock(side_effect=lambda *args: self.events.append(("diagnostic-dumpsys",)))
        smoke.assert_no_crash = Mock(side_effect=lambda: self.events.append(("diagnostic-logcat",)))
        smoke.step = Mock()

        def device(*args, **kwargs):
            self.events.append(args)
            return png if args == ("exec-out", "screencap", "-p") else ""

        with patch("survivor_world_smoke.adb", side_effect=device), patch("survivor_world_smoke.time.sleep"):
            smoke.live_sample("live")
        return smoke

    def test_back_freezes_live_pixels_before_any_slow_diagnostic_and_never_resumes(self):
        png = b"\x89PNG\r\n\x1a\nnative pixels"
        with TemporaryDirectory() as output:
            self.sample(output, png)
            self.assertEqual(png, (Path(output) / "live.png").read_bytes())
        self.assertEqual([("exec-out", "screencap", "-p"),
                          ("shell", "input", "keyevent", "KEYCODE_BACK"), ("paused-tree",),
                          ("diagnostic-dumpsys",), ("diagnostic-logcat",)], self.events)

    def test_invalid_pixels_still_pause_then_fail_without_fake_image_or_diagnostics(self):
        with TemporaryDirectory() as output:
            with self.assertRaisesRegex(RuntimeError, "not a PNG"):
                self.sample(output, b"not an image")
            self.assertFalse((Path(output) / "live.png").exists())
        self.assertEqual([("exec-out", "screencap", "-p"),
                          ("shell", "input", "keyevent", "KEYCODE_BACK"), ("paused-tree",)], self.events)


class PracticeResumeTest(unittest.TestCase):
    def setUp(self):
        # Reduced from retry 42953605360 survivor/failure.xml: the pause back
        # action remains in semantics underneath the foreground defeat card.
        self.root = ET.fromstring('''<hierarchy><node bounds="[0,63][1080,1794]">
          <node text="0 / 93" bounds="[652,113][733,176]" />
          <node text="ЛУННАЯ ПЕРЕДЫШКА" bounds="[350,322][731,385]" />
          <node resource-id="survivor_practice_back" clickable="true" enabled="true" bounds="[165,1301][915,1438]">
            <node text="Вернуться к порталу" bounds="[202,1338][878,1401]" />
          </node>
          <node text="Поражение" bounds="[129,742][508,826]" />
          <node text="Болотная матриархиня" bounds="[129,826][666,889]" />
          <node text="Тренировочный Бой завершён. Прогресс и инвентарь не изменены." bounds="[129,889][951,985]" />
          <node resource-id="survivor_practice_back" clickable="true" enabled="true" bounds="[129,985][951,1116]">
            <node text="К стражам" bounds="[420,1024][660,1077]" />
          </node>
        </node></hierarchy>''')
        self.previous = {"heroHp": "7.6090274", "hp": "378.03992", "clock": "4703",
                         "practice": "true", "god": "false", "testLab": "false"}

    def detect(self):
        return resumed_practice_defeat(self.root, "SWAMP_MATRIARCH", self.previous, 1080, 1920)

    def text_node(self, text):
        return next(node for node in self.root.iter("node") if node.get("text") == text)

    def test_actual_defeat_selects_foreground_labelled_return_not_paused_back(self):
        action = self.detect()
        self.assertEqual("[129,985][951,1116]", action.get("bounds"))
        self.assertEqual("К стражам", next(action.iter("node")).find("node").get("text"))

    def test_missing_or_ordinary_run_outcome_cannot_replace_clock_proof(self):
        self.text_node("Тренировочный Бой завершён. Прогресс и инвентарь не изменены.").set("text", "Забег завершён")
        with self.assertRaisesRegex(RuntimeError, "No unique defeat outcome"):
            self.detect()

    def test_living_hero_cannot_be_treated_as_defeat(self):
        self.text_node("0 / 93").set("text", "7 / 93")
        with self.assertRaisesRegex(RuntimeError, "actual zero hero HP"):
            self.detect()

    def test_defeat_must_follow_previously_alive_public_practice(self):
        for key, value in (("heroHp", "0"), ("hp", "0"), ("practice", "false"),
                           ("god", "true"), ("testLab", "true")):
            with self.subTest(key=key):
                previous = dict(self.previous, **{key: value})
                with self.assertRaisesRegex(RuntimeError, "previously alive public duel"):
                    resumed_practice_defeat(self.root, "SWAMP_MATRIARCH", previous, 1080, 1920)

    def test_wrong_selected_boss_is_rejected(self):
        self.text_node("Болотная матриархиня").set("text", "Могильный страж")
        with self.assertRaisesRegex(RuntimeError, "No unique defeat outcome"):
            self.detect()

    def test_present_boss_must_use_existing_clock_check(self):
        ET.SubElement(self.root, "node", {"resource-id": "survivor_boss:SWAMP_MATRIARCH;clock=4703"})
        with self.assertRaisesRegex(RuntimeError, "present boss clock"):
            self.detect()

    def test_disabled_or_clipped_foreground_action_is_rejected(self):
        action = self.detect()
        action.set("enabled", "false")
        with self.assertRaisesRegex(RuntimeError, "not actionable"):
            self.detect()
        action.set("enabled", "true")
        action.set("bounds", "[129,1800][951,2000]")
        with self.assertRaisesRegex(RuntimeError, "outside the viewport"):
            self.detect()

    def test_unrelated_or_duplicate_back_actions_cannot_be_selected(self):
        action = self.detect()
        extra = ET.SubElement(self.root, "node", dict(action.attrib))
        ET.SubElement(extra, "node", {"text": "К стражам"})
        with self.assertRaisesRegex(RuntimeError, "unique foreground return action"):
            self.detect()


if __name__ == "__main__":
    unittest.main()
