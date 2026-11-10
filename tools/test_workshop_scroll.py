"""Native interaction geometry regressions; no Android device is accessed."""
import unittest
from unittest.mock import Mock, patch
import xml.etree.ElementTree as ET

from workshop_smoke import center_in_scroll_viewport, scroll_gesture
from android_smoke import Smoke


class WorkshopScrollTest(unittest.TestCase):
    def test_captured_settings_sliver_keeps_scrolling_until_the_button_is_revealed(self):
        # Reduced ancestor chain from run 42747236397 baseline/failure.xml.
        # UIAutomator clipped the 126px settings button to this 22px sliver.
        clipped = ET.fromstring('<hierarchy><node bounds="[0,0][1080,1794]"><node bounds="[0,63][1080,1794]"><node resource-id="storybook_home" scrollable="true" bounds="[0,63][1080,1558]"><node resource-id="product_settings_open" enabled="true" clickable="true" bounds="[918,63][1044,85]" /></node></node></node></hierarchy>')
        revealed = ET.fromstring(ET.tostring(clipped))
        button = next(n for n in revealed.iter('node') if n.get('resource-id') == 'product_settings_open')
        button.set('bounds', '[918,94][1044,220]')
        smoke = Smoke.__new__(Smoke)
        smoke.width, smoke.height = 1080, 1920
        # Existing callers keep their center-based behavior.
        smoke.tree = Mock(return_value=clipped)
        with patch('android_smoke.adb') as device, patch('android_smoke.time.sleep'):
            legacy, _ = smoke.scroll_find(('product_settings_open',), toward_top=True)
            self.assertEqual('[918,63][1044,85]', legacy.get('bounds'))
            device.assert_not_called()
        smoke.tree = Mock(side_effect=[clipped, revealed])
        with patch('android_smoke.adb') as device, patch('android_smoke.time.sleep'):
            ready, tree = smoke.scroll_find(('product_settings_open',), toward_top=True,
                                             require_scroll_clearance=True)
            self.assertIs(ready, button)
            self.assertIs(tree, revealed)
            self.assertEqual(2, smoke.tree.call_count)
            device.assert_called_once()
            self.assertEqual(('shell', 'input', 'swipe'), device.call_args.args[:3])

    def test_full_settings_control_requires_more_than_one_pixel_scroll_clearance(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[0,63][1080,1558]"><node bounds="[918,94][1044,220]" /></node></hierarchy>')
        button = next(n for n in tree.iter('node') if n.get('scrollable') is None)
        self.assertTrue(center_in_scroll_viewport(tree, button, 1080, 1920,
                                                  require_scroll_clearance=True))
        button.set('bounds', '[918,64][1044,190]')
        self.assertFalse(center_in_scroll_viewport(tree, button, 1080, 1920,
                                                   require_scroll_clearance=True))
        button.set('bounds', '[918,65][1044,191]')
        self.assertTrue(center_in_scroll_viewport(tree, button, 1080, 1920,
                                                  require_scroll_clearance=True))

    def test_baseline_does_not_tap_home_water_action_hidden_behind_navigation(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[0,63][1080,1558]"><node resource-id="product_water_value" bounds="[593,1482][772,1558]" /><node resource-id="product_water_add_250" bounds="[794,1577][807,1621]" /></node></hierarchy>')
        smoke = Smoke.__new__(Smoke)
        smoke.width, smoke.height = 1080, 1920
        self.assertIsNotNone(smoke.find(('product_water_value',), tree))
        self.assertIsNone(smoke.find(('product_water_add_250',), tree))
        action = scroll_gesture(tree, smoke.width, smoke.height)
        self.assertLess(action['from'][1], 1558)
        self.assertGreater(action['from'][1], 63)
        button = next(n for n in tree.iter('node') if n.get('resource-id') == 'product_water_add_250')
        button.set('bounds', '[600,1200][990,1326]')
        self.assertIs(smoke.find(('product_water_add_250',), tree), button)

    def test_forge_swipe_starts_inside_actual_list_instead_of_bottom_blank_area(self):
        tree = ET.fromstring('<hierarchy><node resource-id="workshop_forge" scrollable="true" bounds="[0,310][1080,1300]" /></hierarchy>')
        action = scroll_gesture(tree, 1080, 1920)
        self.assertEqual([540, 1102], action["from"])
        self.assertEqual([540, 508], action["to"])
        self.assertLess(action["from"][1], 1300)
        self.assertGreater(action["to"][1], 310)

    def test_searching_toward_header_reverses_the_same_safe_gesture(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[0,310][1080,1300]" /></hierarchy>')
        down = scroll_gesture(tree, 1080, 1920)
        up = scroll_gesture(tree, 1080, 1920, toward_top=True)
        self.assertEqual(down["from"], up["to"])
        self.assertEqual(down["to"], up["from"])

    def test_foreground_modal_wins_over_background_list_and_horizontal_strip(self):
        tree = ET.fromstring('<hierarchy><node resource-id="background" scrollable="true" bounds="[0,100][1080,1700]" /><node resource-id="dialog" scrollable="true" bounds="[60,500][1020,1400]" /><node resource-id="horizontal" scrollable="true" bounds="[60,500][1020,570]" /></hierarchy>')
        action = scroll_gesture(tree, 1080, 1920)
        self.assertEqual("dialog", action["resource_id"])
        self.assertTrue(500 < action["from"][1] < 1400)

    def test_clipped_list_uses_only_visible_screen_area(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[-20,-10][1100,2200]" /></hierarchy>')
        self.assertEqual([0, 0, 1080, 1920], scroll_gesture(tree, 1080, 1920)["bounds"])

    def test_missing_vertical_container_does_not_swipe_an_unrelated_screen(self):
        with self.assertRaises(RuntimeError):
            scroll_gesture(ET.fromstring('<hierarchy><node scrollable="false" bounds="[0,0][1080,1920]" /></hierarchy>'), 1080, 1920)

    def test_partly_clipped_button_is_found_only_after_its_tap_center_enters_the_list(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[0,310][1080,1300]"><node resource-id="button" bounds="[100,1260][500,1386]" /></node></hierarchy>')
        button = next(n for n in tree.iter('node') if n.get('resource-id') == 'button')
        self.assertFalse(center_in_scroll_viewport(tree, button, 1080, 1920))
        button.set('bounds', '[100,1060][500,1186]')
        self.assertTrue(center_in_scroll_viewport(tree, button, 1080, 1920))

    def test_nested_scroll_clip_is_respected(self):
        tree = ET.fromstring('<hierarchy><node scrollable="true" bounds="[0,100][1080,1500]"><node scrollable="true" bounds="[0,400][1080,900]"><node resource-id="button" bounds="[100,200][500,300]" /></node></node></hierarchy>')
        button = next(n for n in tree.iter('node') if n.get('resource-id') == 'button')
        self.assertFalse(center_in_scroll_viewport(tree, button, 1080, 1920))

    def test_visible_fixed_toolbar_action_needs_no_scroll_ancestor(self):
        tree = ET.fromstring('<hierarchy><node resource-id="back" bounds="[50,330][170,460]" /></hierarchy>')
        button = next(tree.iter('node'))
        self.assertTrue(center_in_scroll_viewport(tree, button, 1080, 1920))


if __name__ == "__main__":
    unittest.main()
