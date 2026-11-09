"""Fixture-only tests. No ADB device, account, network or personal records are used."""
from __future__ import annotations

import copy
import importlib.util
import json
import os
import stat
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parent))
import export_debug_progress as export


def state_fixture():
    return {"profile": {"name": "Fixture", "age": 25, "heightCm": 170, "weightKg": 60},
            "stats": {"waterMl": 750, "steps": 1200, "date": "2026-11-08"},
            "progress": {"level": 3, "experience": 60}, "rpgMeta": {"wood": 7},
            "history": [{"date": "2026-11-07", "score": 70}],
            "lastLat": 45.25, "lastLng": 65.5, "territories": [{"id": "location"}],
            "avatarCloud": {"pawId": "private-device", "manifest": {"url": "https://private.invalid"}},
            "chatHistory": [{"text": "Fixture meal", "isUser": True, "timestamp": 1,
                             "imageDataBase64": "PRIVATE-IMAGE", "access_token": "PRIVATE-TOKEN"}],
            "mealDiary": [{"id": "fixture", "date": "2026-11-08", "savedAt": 1,
                           "photoFileName": "private-photo.jpg"}],
            "providerSecret": "unknown-root-private"}


def preference_fixture(**values):
    root = ET.Element("map")
    for name, value in values.items():
        if isinstance(value, bool):
            ET.SubElement(root, "boolean", name=name, value=str(value).lower())
        else:
            ET.SubElement(root, "string", name=name).text = value
    return ET.tostring(root, encoding="utf-8", xml_declaration=True)


def hero_fixture():
    return {"id": "fallen-fixture", "name": "Previous fixture", "level": 3, "hp": 140,
            "damage": 14, "speed": 155, "blade": 2, "fireball": 1, "rift": 3, "seconds": 78}


class FixtureAdb:
    def __init__(self, files):
        self.files = files
        self.commands = []

    def __call__(self, command, limit):
        self.commands.append(command)
        assert command[:6] == ["adb", "-s", "fixture-device", "exec-out", "run-as", export.PACKAGE]
        operation, path = command[6:]
        assert operation in ("ls", "cat") and path in export.ALLOWED_PATHS
        if operation == "ls":
            if path in self.files:
                return export.CommandResult(0, path.encode() + b"\n", b"")
            # Older exec-out may report zero despite the remote ls failure.
            return export.CommandResult(0, b"ls: " + path.encode() + b": No such file or directory\n", b"")
        return export.CommandResult(0, self.files[path], b"")


class ExportProgressTest(unittest.TestCase):
    def test_workshop_equipment_stock_and_selection_transfer_without_run_reservations(self):
        source = state_fixture()
        source["rpgMeta"].update(
            workshopSchemaVersion=1, craftedForgeItemIds=["iron_sword"],
            forgeItemLevels={"iron_sword": 2}, equippedForgeItemIds=["iron_sword"],
            brewedPotionIds=["bloodroot_tonic"], selectedPotionId="bloodroot_tonic",
            workshopRunPreparations=[{"runId": "local-active-run", "potionId": "focus_potion"}],
        )
        before = copy.deepcopy(source)
        actual = json.loads(export.portable_backup(source, now_millis=1))["state"]["rpgMeta"]
        self.assertEqual(actual["workshopRunPreparations"], [])
        self.assertEqual(actual["forgeItemLevels"], {"iron_sword": 2})
        self.assertEqual(actual["equippedForgeItemIds"], ["iron_sword"])
        self.assertEqual(actual["selectedPotionId"], "bloodroot_tonic")
        self.assertEqual(actual["brewedPotionIds"], ["bloodroot_tonic"])
        self.assertEqual(source, before)

    def reader(self, files):
        runner = FixtureAdb(files)
        return export.AdbReader("fixture-device", runner), runner

    def test_legacy_roundtrip_preserves_progress_and_fallen_build(self):
        source, hero = state_fixture(), hero_fixture()
        reader, runner = self.reader({
            export.LEGACY_PATH: preference_fixture(full_state=json.dumps(source)),
            export.ECHO_PATH: preference_fixture(fallen=json.dumps(hero)),
        })
        envelope = json.loads(export.export_progress(reader, now_millis=1000))
        self.assertEqual((envelope["format"], envelope["version"], envelope["exportedAtEpochMillis"]),
                         ("PawHero.progress", 1, 1000))
        state = envelope["state"]
        self.assertEqual(state["stats"], source["stats"])
        self.assertEqual(state["progress"], source["progress"])
        self.assertEqual(state["rpgMeta"], source["rpgMeta"])
        self.assertEqual(state["fallenHero"]["maxHp"], hero["hp"])
        self.assertEqual(state["fallenHero"]["moveSpeed"], hero["speed"])
        self.assertEqual(state["fallenHero"]["bladeLevel"], hero["blade"])
        self.assertTrue(all(c[6] in ("ls", "cat") for c in runner.commands))

    def test_atomic_wrapper_drops_receipts_and_never_reads_legacy(self):
        source = state_fixture()
        source["fallenHero"] = {"id": "existing", "name": "Kept", "maxHp": 123}
        reader, runner = self.reader({export.ATOMIC_PATH: json.dumps({
            "version": 1, "generation": 8, "receipts": ["private-receipt"], "state": source}).encode()})
        output = export.export_progress(reader, now_millis=1000)
        parsed = json.loads(output)
        self.assertEqual(parsed["state"]["fallenHero"], source["fallenHero"])
        self.assertNotIn("receipts", parsed)
        self.assertNotIn("generation", parsed)
        self.assertTrue(all(c[-1] == export.ATOMIC_PATH for c in runner.commands))

    def test_completed_survivor_receipts_and_numeric_preferences_do_not_block_export(self):
        source, hero = state_fixture(), hero_fixture()
        phone = ET.fromstring(preference_fixture(full_state=json.dumps(source)))
        ET.SubElement(phone, "int", name="revision", value="3")
        ET.SubElement(phone, "long", name="last_sync", value="1762600000000")
        ET.SubElement(phone, "float", name="display_scale", value="1.25")
        echo = ET.fromstring(preference_fixture(fallen=json.dumps(hero)))
        receipts = ET.SubElement(echo, "set", name="rewarded_runs")
        ET.SubElement(receipts, "string").text = "already-rewarded-run-1"
        ET.SubElement(receipts, "string").text = "already-rewarded-run-2"
        ET.SubElement(echo, "int", name="revision", value="1")
        reader, _ = self.reader({export.LEGACY_PATH: ET.tostring(phone),
                                 export.ECHO_PATH: ET.tostring(echo)})
        output = export.export_progress(reader, now_millis=1000)
        state = json.loads(output)["state"]
        self.assertEqual(state["stats"], source["stats"])
        self.assertEqual(state["progress"], source["progress"])
        self.assertEqual(state["fallenHero"]["id"], hero["id"])
        self.assertEqual(state["fallenHero"]["riftLevel"], hero["rift"])
        for value in (b"already-rewarded-run", b"revision", b"last_sync", b"display_scale"):
            self.assertNotIn(value, output)

    def test_ignored_preference_types_remain_strict_and_duplicate_names_are_rejected(self):
        samples = (
            b'<map><int name="same" value="1"/><set name="same"><string>x</string></set></map>',
            b'<map><int name="number" value="2147483648"/></map>',
            b'<map><long name="number" value="9223372036854775808"/></map>',
            b'<map><float name="number" value="NaN"/></map>',
            b'<map><set name="receipts"><int value="1"/></set></map>',
            b'<map><set name="receipts"><string><string>x</string></string></set></map>',
            b'<map><object name="unsupported"/></map>',
        )
        for raw in samples:
            with self.subTest(raw=raw), self.assertRaises(export.ExportError):
                export.preferences(raw)

    def test_private_fields_images_identity_and_location_are_removed(self):
        source = state_fixture()
        source["profile"]["apiKey"] = "PRIVATE-KEY"
        original = copy.deepcopy(source)
        encoded = export.portable_backup(source, now_millis=0)
        state = json.loads(encoded)["state"]
        self.assertEqual((state["lastLat"], state["lastLng"], state["territories"], state["avatarCloud"]),
                         (0.0, 0.0, [], {}))
        self.assertIsNone(state["chatHistory"][0]["imageDataBase64"])
        self.assertIsNone(state["mealDiary"][0]["photoFileName"])
        for text in (b"PRIVATE-IMAGE", b"PRIVATE-TOKEN", b"PRIVATE-KEY", b"private-device", b"private-photo", b"unknown-root-private"):
            self.assertNotIn(text, encoded)
        self.assertEqual(source, original)

    def test_retired_legacy_echo_is_not_resurrected(self):
        hero = hero_fixture()
        reader, _ = self.reader({export.LEGACY_PATH: preference_fixture(full_state=json.dumps(state_fixture())),
                               export.ECHO_PATH: preference_fixture(fallen=json.dumps(hero), defeated=hero["id"])})
        state = json.loads(export.export_progress(reader, now_millis=1))["state"]
        self.assertIsNone(state.get("fallenHero"))
        self.assertEqual(state["defeatedEchoId"], hero["id"])

    def test_existing_state_echo_is_not_replaced_with_old_preference(self):
        state = state_fixture()
        state["fallenHero"] = {"id": "current", "name": "Keep this"}
        reader, _ = self.reader({export.LEGACY_PATH: preference_fixture(full_state=json.dumps(state)),
                               export.ECHO_PATH: preference_fixture(fallen=json.dumps(hero_fixture()))})
        result = json.loads(export.export_progress(reader, now_millis=1))["state"]
        self.assertEqual(result["fallenHero"], state["fallenHero"])

    def test_corrupt_atomic_never_falls_back_to_old_preferences(self):
        for raw in (b"{broken", b'{"version":2,"state":{}}', b'{"version":1,"generation":-1,"state":{}}'):
            reader, runner = self.reader({export.ATOMIC_PATH: raw,
                                         export.LEGACY_PATH: preference_fixture(full_state=json.dumps(state_fixture()))})
            with self.subTest(raw=raw), self.assertRaises(export.ExportError):
                export.export_progress(reader, now_millis=1)
            self.assertTrue(all(c[-1] == export.ATOMIC_PATH for c in runner.commands))

    def test_missing_atomic_after_migration_refuses_legacy_resurrection(self):
        reader, runner = self.reader({export.LEGACY_PATH: preference_fixture(
            atomic_migrated=True, full_state=json.dumps(state_fixture()))})
        with self.assertRaises(export.ExportError):
            export.export_progress(reader, now_millis=1)
        self.assertTrue(all(c[-1] != export.ECHO_PATH for c in runner.commands))

    def test_permission_failure_is_not_a_missing_file(self):
        def runner(command, maximum):
            return export.CommandResult(1, b"", b"run-as: package not debuggable")
        with self.assertRaises(export.ExportError):
            export.export_progress(export.AdbReader("fixture-device", runner))

    def test_source_json_rejects_duplicate_nonfinite_nesting_and_bad_utf8(self):
        samples = [b'{"x":1,"x":2}', b'{"x":NaN}', b'{"x":1e999}', b'"text"',
                   b'{"x":"\xff"}', b"[" * 41 + b"]" * 41]
        for raw in samples:
            with self.subTest(raw=raw), self.assertRaises(export.ExportError):
                export.decode_json(raw)
        self.assertEqual(export.decode_json(b'{"x":"{[\\\"escaped\\\"]}"}')["x"], '{["escaped"]}')

    def test_xml_rejects_entity_documents_and_nonutf8(self):
        for raw in (b'<!DOCTYPE map [<!ENTITY x "expansion">]><map/>', b'<map><string name="x">&missing;</string></map>',
                    '<map/>'.encode("utf-16"), b'<map><string name="x">1</string><string name="x">2</string></map>'):
            with self.subTest(raw=raw), self.assertRaises(export.ExportError):
                export.preferences(raw)

    def test_oversize_portable_backup_is_rejected(self):
        state = state_fixture()
        state["chatHistory"][0]["text"] = "x" * export.MAX_BACKUP_BYTES
        with self.assertRaises(export.ExportError):
            export.portable_backup(state, now_millis=1)
        with self.assertRaises(export.ExportError):
            export.decode_json(b'{}', maximum=1)

    def test_missing_core_state_is_not_exported_as_empty_defaults(self):
        with self.assertRaises(export.ExportError):
            export.portable_backup({}, now_millis=1)

    def test_exclusive_private_output_and_existing_file_are_preserved(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "backup.json"
            export.write_exclusive(path, b"fixture-copy")
            self.assertEqual(path.read_bytes(), b"fixture-copy")
            if os.name == "posix":
                self.assertEqual(stat.S_IMODE(path.stat().st_mode), 0o600)
            with self.assertRaises(export.ExportError):
                export.write_exclusive(path, b"replacement")
            self.assertEqual(path.read_bytes(), b"fixture-copy")

    @unittest.skipUnless(os.name == "posix", "symlink permissions vary by host")
    def test_output_symlink_is_never_followed(self):
        with tempfile.TemporaryDirectory() as directory:
            target, link = Path(directory) / "original", Path(directory) / "backup.json"
            target.write_bytes(b"original")
            link.symlink_to(target)
            with self.assertRaises(export.ExportError):
                export.write_exclusive(link, b"replacement")
            self.assertEqual(target.read_bytes(), b"original")

    def test_bounded_subprocess_rejects_oversize_and_timeout(self):
        with self.assertRaises(export.ExportError):
            export.bounded_command([sys.executable, "-c", "import sys;sys.stdout.buffer.write(b'x'*65536)"], 1024)
        with patch.object(export, "COMMAND_TIMEOUT_SECONDS", 0.05):
            with self.assertRaises(export.ExportError):
                export.bounded_command([sys.executable, "-c", "import time;time.sleep(1)"], 1024)

    def test_explicit_device_and_fixed_paths_are_required(self):
        for serial in ("", "device;command", "device with spaces"):
            with self.subTest(serial=serial), self.assertRaises(export.ExportError):
                export.AdbReader(serial)
        reader, runner = self.reader({})
        with self.assertRaises(export.ExportError):
            reader.read_file("shared_prefs/unrelated.xml")
        self.assertEqual(runner.commands, [])


if __name__ == "__main__":
    unittest.main()
