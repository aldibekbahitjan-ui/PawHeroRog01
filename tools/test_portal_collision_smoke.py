"""Fail-closed native evidence checks, without a device or app-state fixtures."""
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

from portal_collision_smoke import (arena_state, capture_device_frame_and_pause,
                                    solid_shapes, verify_dash_block)


class CollisionEvidenceTest(unittest.TestCase):
    def setUp(self):
        self.solid = {"id": "d4", "kind": "CRYSTAL_CLUSTER", "cx": 100.0, "cy": 100.0,
                      "rx": 20.0, "ry": 10.0}
        self.before = {"dashBlocks": "0", "actorRadius": "14"}
        self.after = {"dashBlocks": "1", "actorRadius": "14", "lastKind": "CRYSTAL_CLUSTER",
                      "lastFromX": "50", "lastFromY": "100", "lastDesiredX": "270",
                      "lastDesiredY": "100", "lastResolvedX": "65.9", "lastResolvedY": "100"}

    def test_actual_blocked_dash_must_cross_an_object_toward_a_free_destination(self):
        proof = verify_dash_block(self.before, self.after, [self.solid])
        self.assertEqual((270.0, 100.0), proof["requested_free_endpoint"])
        self.assertEqual("d4", proof["solid"]["id"])

    def test_counter_without_crossing_or_clear_resolution_cannot_prove_a_solid_dash(self):
        variants = ({"lastFromY": "200", "lastDesiredY": "200", "lastResolvedY": "200"},
                    {"lastDesiredX": "110"}, {"lastResolvedX": "100"},
                    {"lastKind": "RUINS"}, {"lastResolvedX": "270"})
        for fields in variants:
            with self.subTest(fields=fields), self.assertRaisesRegex(RuntimeError, "No actual dash crossed"):
                verify_dash_block(self.before, dict(self.after, **fields), [self.solid])

    def test_existing_counter_or_nonfinite_coordinates_are_not_new_runtime_proof(self):
        with self.assertRaisesRegex(RuntimeError, "did not encounter"):
            verify_dash_block(self.before, dict(self.after, dashBlocks="0"), [self.solid])
        with self.assertRaisesRegex(RuntimeError, "not finite"):
            verify_dash_block(self.before, dict(self.after, lastDesiredX="nan"), [self.solid])

    def test_only_unique_positive_actual_footprints_are_accepted(self):
        fields = {"solids": "d4,CRYSTAL_CLUSTER,100,100,20,10|o1,RUINS,250,400,50,15"}
        self.assertEqual(2, len(solid_shapes(fields)))
        for encoded in ("", "d4,CRYSTAL_CLUSTER,100,100,-20,10",
                        "d4,CRYSTAL_CLUSTER,100,100,20,10|d4,RUINS,250,400,50,15",
                        "d4,CRYSTAL_CLUSTER,nan,100,20,10"):
            with self.subTest(encoded=encoded), self.assertRaises(RuntimeError):
                solid_shapes({"solids": encoded})

    def test_live_dead_or_missing_actor_state_cannot_count_as_paused_movement_proof(self):
        def tree(paused="true", hp="93"):
            root = ET.Element("hierarchy")
            ET.SubElement(root, "node", {"resource-id": f"survivor_arena_objects:count=6;heroX=1408;heroY=2112;hp={hp};paused={paused};clock=1200;walkBlocks=0;dashBlocks=0;actorRadius=14"})
            return root
        self.assertEqual("true", arena_state(tree())["paused"])
        for root in (tree("false"), tree(hp="0"), ET.Element("hierarchy")):
            with self.assertRaises(RuntimeError):
                arena_state(root)
        duplicate = tree()
        duplicate.append(duplicate[0])
        with self.assertRaisesRegex(RuntimeError, "unique actual state"):
            arena_state(duplicate)


class DeviceCaptureOrderTest(unittest.TestCase):
    def run_capture(self, output, png):
        self.calls = []

        def device(*args, **kwargs):
            self.calls.append(args)
            return png if args[:2] == ("exec-out", "cat") else ""

        with patch("portal_collision_smoke.adb", side_effect=device), patch("portal_collision_smoke.time.monotonic_ns", return_value=123):
            return capture_device_frame_and_pause(Path(output), "collision-03-dash", ["input tap 973 189", "input swipe 174 1584 768 1584 90"])

    def test_native_back_precedes_slow_screenshot_capture_and_transfer_and_cleanup_is_owned(self):
        png = b"\x89PNG\r\n\x1a\nnative pixels"
        with tempfile.TemporaryDirectory() as output:
            self.assertEqual(png, self.run_capture(output, png))
            self.assertEqual(png, (Path(output) / "collision-03-dash.png").read_bytes())
        self.assertEqual(("shell", "input tap 973 189\ninput swipe 174 1584 768 1584 90\ninput keyevent KEYCODE_BACK\nscreencap -p /sdcard/pawhero-collision-123.png"), self.calls[0])
        self.assertEqual(("exec-out", "cat", "/sdcard/pawhero-collision-123.png"), self.calls[1])
        self.assertEqual(("shell", "rm", "-f", "/sdcard/pawhero-collision-123.png"), self.calls[2])

    def test_invalid_device_pixels_still_cleanup_and_never_create_fake_evidence(self):
        with tempfile.TemporaryDirectory() as output:
            with self.assertRaisesRegex(RuntimeError, "not a PNG"):
                self.run_capture(output, b"not an image")
            self.assertEqual([], list(Path(output).iterdir()))
        self.assertEqual(("shell", "rm", "-f", "/sdcard/pawhero-collision-123.png"), self.calls[-1])

    def test_remote_actions_cannot_include_private_files_or_arbitrary_shell_commands(self):
        with tempfile.TemporaryDirectory() as output, patch("portal_collision_smoke.adb") as device:
            with self.assertRaisesRegex(RuntimeError, "Unsafe native evidence name"):
                capture_device_frame_and_pause(Path(output), "../private", [])
            with self.assertRaisesRegex(RuntimeError, "ordinary touchscreen"):
                capture_device_frame_and_pause(Path(output), "collision-03", ["input tap 1 2\ncat /data/private"])
            device.assert_not_called()


if __name__ == "__main__":
    unittest.main()
