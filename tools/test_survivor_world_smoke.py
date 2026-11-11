"""Captured native outcome regressions; no device or saved app state is used."""
import unittest
import xml.etree.ElementTree as ET

from survivor_world_smoke import resumed_practice_defeat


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
