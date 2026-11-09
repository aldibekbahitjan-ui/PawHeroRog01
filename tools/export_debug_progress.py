#!/usr/bin/env python3
"""Read-only export from an installed PawHero debug build to a portable backup.

Requires an explicitly selected ADB device. Does not install, uninstall, clear,
change or upload anything on that device. Personal records are never printed.
The receiving app performs the complete schema validation before import.
"""
from __future__ import annotations

import argparse
import json
import math
import os
import re
import subprocess
import sys
import threading
import time
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

PACKAGE = "com.pawhero.rog"
ATOMIC_PATH = "no_backup/progress_v1.json"
LEGACY_PATH = "shared_prefs/phone_state_v3.xml"
ECHO_PATH = "shared_prefs/pawhero_survivor_legacy_v1.xml"
ALLOWED_PATHS = frozenset((ATOMIC_PATH, LEGACY_PATH, ECHO_PATH))
MAX_SOURCE_BYTES = 32 * 1024 * 1024
MAX_BACKUP_BYTES = 2 * 1024 * 1024
MAX_DEPTH = 40
COMMAND_TIMEOUT_SECONDS = 20
STATE_KEYS = frozenset((
    "profile", "stats", "progress", "appearance", "history", "statHistory",
    "territories", "lastLat", "lastLng", "chatHistory", "mealDiary", "rpgMeta",
    "fallenHero", "defeatedEchoId", "dailyChallenge", "pawHealth", "pawHealthHistory",
    "avatar", "avatarCloud", "language", "onboardingCompleted",
))
PRIVATE_FIELD_NAMES = frozenset((
    "apikey", "geminiapikey", "accesstoken", "refreshtoken", "authorization",
    "password", "deviceid", "devicebinding", "devicebindings", "pawid", "avatarid",
    "grantedpermissions", "healthpermissions", "syncidentity",
))


class ExportError(RuntimeError):
    """A fixed, non-sensitive diagnostic suitable for the console."""


@dataclass(frozen=True)
class CommandResult:
    returncode: int
    stdout: bytes
    stderr: bytes


def bounded_command(command: list[str], limit: int) -> CommandResult:
    """Bound both pipes while reading, rather than after communicate allocated them."""
    try:
        process = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    except OSError:
        raise ExportError("Cannot start adb. Add Android SDK platform-tools to PATH.") from None
    buffers = [bytearray(), bytearray()]
    failed = threading.Event()

    def consume(index: int, stream, maximum: int):
        try:
            while True:
                chunk = stream.read(min(8192, maximum + 1 - len(buffers[index])))
                if not chunk:
                    return
                buffers[index].extend(chunk)
                if len(buffers[index]) > maximum:
                    failed.set()
                    process.kill()
                    return
        except (OSError, ValueError):
            failed.set()
        finally:
            stream.close()

    assert process.stdout is not None and process.stderr is not None
    threads = [threading.Thread(target=consume, args=(0, process.stdout, limit), daemon=True),
               threading.Thread(target=consume, args=(1, process.stderr, 16 * 1024), daemon=True)]
    for thread in threads:
        thread.start()
    try:
        try:
            code = process.wait(timeout=COMMAND_TIMEOUT_SECONDS)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=5)
            raise ExportError("ADB read timed out. The installed app and its data were not changed.") from None
        for thread in threads:
            thread.join(timeout=2)
        if failed.is_set() or any(thread.is_alive() for thread in threads):
            raise ExportError("ADB output exceeded its limit or could not be read safely.")
        return CommandResult(code, bytes(buffers[0]), bytes(buffers[1]))
    finally:
        if process.poll() is None:
            process.kill()
            process.wait(timeout=5)


class AdbReader:
    def __init__(self, serial: str, runner: Callable = bounded_command):
        if not re.fullmatch(r"[A-Za-z0-9_.:\[\]-]{1,255}", serial):
            raise ExportError("Choose one exact device serial from adb devices.")
        self.serial, self.runner = serial, runner

    def read_file(self, path: str, *, optional: bool = False) -> bytes | None:
        if path not in ALLOWED_PATHS:
            raise ExportError("Only the fixed PawHero progress files can be read.")
        prefix = ["adb", "-s", self.serial, "exec-out", "run-as", PACKAGE]
        # ls reads only a fixed file's existence, never its contents. exec-out may
        # not propagate remote exit codes on older ADB versions, so check its reply.
        probe = self.runner(prefix + ["ls", path], 4096)
        if probe.stdout.strip() != path.encode("ascii"):
            diagnostic = probe.stdout + b"\n" + probe.stderr
            missing = re.search(rb"(?:^|\n)ls: " + re.escape(path.encode("ascii"))
                                + rb": No such file or directory\r?(?:\n|$)", diagnostic)
            if missing and optional:
                return None
            if missing:
                raise ExportError("The selected debug app has no readable saved progress file.")
            raise ExportError("Cannot read this app with run-as. Check the selected device, USB authorization and that PawHero is a debug build.")
        maximum = 128 * 1024 if path == ECHO_PATH else MAX_SOURCE_BYTES
        result = self.runner(prefix + ["cat", path], maximum)
        if result.returncode != 0 or not result.stdout or len(result.stdout) > maximum:
            raise ExportError("Reading saved progress failed. The installed app and its data were not changed.")
        return result.stdout


def _check_depth(text: str):
    depth, quoted, escaped = 0, False, False
    for char in text:
        if quoted:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == '"':
                quoted = False
        elif char == '"':
            quoted = True
        elif char in "{[":
            depth += 1
            if depth > MAX_DEPTH:
                raise ExportError("Saved JSON nesting is too deep.")
        elif char in "}]":
            depth -= 1
            if depth < 0:
                raise ExportError("Saved JSON is incomplete or invalid.")
    if depth or quoted:
        raise ExportError("Saved JSON is incomplete or invalid.")


def decode_json(raw: bytes, *, maximum: int = MAX_SOURCE_BYTES) -> dict:
    if not 0 < len(raw) <= maximum:
        raise ExportError("Saved JSON exceeds the allowed size or is empty.")
    try:
        text = raw.decode("utf-8", errors="strict")
        _check_depth(text)

        def pairs(items):
            value = {}
            for key, item in items:
                if key in value:
                    raise ValueError("duplicate")
                value[key] = item
            return value

        value = json.loads(text, object_pairs_hook=pairs,
                           parse_constant=lambda _: (_ for _ in ()).throw(ValueError("constant")))

        def finite(node):
            if isinstance(node, float) and not math.isfinite(node):
                raise ValueError("nonfinite")
            if isinstance(node, dict):
                for item in node.values():
                    finite(item)
            elif isinstance(node, list):
                for item in node:
                    finite(item)

        finite(value)
        if not isinstance(value, dict):
            raise ValueError("object required")
        return value
    except (ValueError, UnicodeError, RecursionError):
        raise ExportError("Saved progress is not valid bounded UTF-8 JSON.") from None


def preferences(raw: bytes) -> dict[str, str | bool]:
    if not 0 < len(raw) <= MAX_SOURCE_BYTES:
        raise ExportError("Saved preferences are invalid or exceed the limit.")
    try:
        text = raw.decode("utf-8", errors="strict")
        if "\0" in text or "<!DOCTYPE" in text.upper() or "<!ENTITY" in text.upper():
            raise ValueError("unsupported XML")
        root = ET.fromstring(text)
        if root.tag != "map":
            raise ValueError("map required")
        values: dict[str, str | bool] = {}
        seen: set[str] = set()
        for element in root:
            name = element.get("name")
            if name is None or name in seen:
                raise ValueError("invalid preference")
            seen.add(name)
            if element.tag == "string":
                if list(element):
                    raise ValueError("invalid string")
                values[name] = element.text or ""
            elif element.tag == "boolean":
                if list(element) or element.get("value") not in ("true", "false"):
                    raise ValueError("invalid boolean")
                values[name] = element.get("value") == "true"
            elif element.tag in ("int", "long"):
                # Old survivor builds store receipt sets and unrelated numeric
                # preferences in this same file. Validate their XML types, then
                # ignore them rather than exporting private/local receipts.
                raw_value = element.get("value", "")
                if list(element) or not re.fullmatch(r"[+-]?[0-9]+", raw_value):
                    raise ValueError("invalid integer")
                bits = 32 if element.tag == "int" else 64
                if not -(1 << (bits - 1)) <= int(raw_value) < (1 << (bits - 1)):
                    raise ValueError("integer out of range")
            elif element.tag == "float":
                if list(element) or not math.isfinite(float(element.get("value", ""))):
                    raise ValueError("invalid float")
            elif element.tag == "set":
                if any(child.tag != "string" or child.attrib or list(child) for child in element):
                    raise ValueError("invalid string set")
            else:
                raise ValueError("unsupported preference type")
        return values
    except (ET.ParseError, ValueError, UnicodeError, RecursionError):
        raise ExportError("Saved preferences are invalid XML.") from None


def legacy_echo(raw: bytes | None) -> tuple[dict | None, str]:
    if raw is None:
        return None, ""
    prefs = preferences(raw)
    defeated = prefs.get("defeated", "")
    if not isinstance(defeated, str) or len(defeated) > 128:
        raise ExportError("Saved echo retirement record is invalid.")
    fallen = prefs.get("fallen")
    if fallen is None:
        return None, defeated
    if not isinstance(fallen, str):
        raise ExportError("Saved fallen hero is invalid.")
    hero = decode_json(fallen.encode("utf-8"), maximum=16 * 1024)
    try:
        identifier, name = hero["id"], hero["name"]
        if not isinstance(identifier, str) or not identifier.strip() or not isinstance(name, str) or not name.strip():
            raise ValueError("invalid name")

        def number(key, minimum, maximum, integer=False):
            value = hero[key]
            if isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value):
                raise ValueError("invalid number")
            if integer and not isinstance(value, int):
                raise ValueError("integer required")
            return min(maximum, max(minimum, value))

        snapshot = {"id": identifier[:128], "name": name[:80],
                    "level": number("level", 1, 1000, True),
                    "maxHp": number("hp", 1, 10000), "damage": number("damage", 1, 1000),
                    "moveSpeed": number("speed", 1, 1000),
                    "bladeLevel": number("blade", 1, 10, True),
                    "fireballLevel": number("fireball", 1, 10, True),
                    "riftLevel": number("rift", 1, 10, True),
                    "survivedSeconds": number("seconds", 0, 86400, True)}
        return (None if snapshot["id"] == defeated else snapshot), defeated
    except (KeyError, ValueError, OverflowError):
        raise ExportError("Saved fallen hero fields are invalid.") from None


def portable_backup(state: dict, *, now_millis: int) -> bytes:
    if any(not isinstance(state.get(key), dict) for key in ("profile", "stats", "progress", "rpgMeta")):
        raise ExportError("Saved progress is missing its profile, diary or game state.")
    portable = {key: value for key, value in state.items() if key in STATE_KEYS}
    portable.update(lastLat=0.0, lastLng=0.0, territories=[], avatarCloud={})
    if "workshopRunPreparations" in portable["rpgMeta"]:
        portable["rpgMeta"] = {**portable["rpgMeta"], "workshopRunPreparations": []}
    for key, erased in (("chatHistory", "imageDataBase64"), ("mealDiary", "photoFileName")):
        entries = portable.get(key, [])
        if not isinstance(entries, list) or any(not isinstance(entry, dict) for entry in entries):
            raise ExportError("Saved diary entries are invalid.")
        portable[key] = [{**entry, erased: None} for entry in entries]

    def without_private_fields(node):
        if isinstance(node, dict):
            return {key: without_private_fields(value) for key, value in node.items()
                    if re.sub(r"[^a-z0-9]", "", key.casefold()) not in PRIVATE_FIELD_NAMES}
        if isinstance(node, list):
            return [without_private_fields(value) for value in node]
        return node

    portable = without_private_fields(portable)
    if not isinstance(now_millis, int) or isinstance(now_millis, bool) or not 0 <= now_millis <= 9223372036854775807:
        raise ExportError("Export timestamp is invalid.")
    try:
        encoded = json.dumps({"format": "PawHero.progress", "version": 1,
                              "exportedAtEpochMillis": now_millis, "state": portable},
                             ensure_ascii=False, allow_nan=False, separators=(",", ":")).encode("utf-8")
    except (ValueError, TypeError, UnicodeError, RecursionError):
        raise ExportError("Saved progress cannot be exported safely.") from None
    if len(encoded) > MAX_BACKUP_BYTES:
        raise ExportError("Portable progress exceeds 2 MiB. Keep the installed app and use the same signing key for an update.")
    return encoded


def export_progress(reader: AdbReader, *, now_millis: int | None = None) -> bytes:
    atomic = reader.read_file(ATOMIC_PATH, optional=True)
    if atomic is not None:
        wrapper = decode_json(atomic)
        generation = wrapper.get("generation", 0)
        if (type(wrapper.get("version")) is not int or wrapper["version"] != 1
                or type(generation) is not int or not 0 <= generation <= 9223372036854775807
                or not isinstance(wrapper.get("state"), dict)):
            raise ExportError("Atomic progress format is unsupported or invalid; old preferences will not be used.")
        state = wrapper["state"]
    else:
        raw = reader.read_file(LEGACY_PATH)
        assert raw is not None
        prefs = preferences(raw)
        if prefs.get("atomic_migrated") is True:
            raise ExportError("This installation already migrated to atomic storage, but its primary file is missing. Keep the app; do not restore older preferences.")
        full_state = prefs.get("full_state")
        if not isinstance(full_state, str):
            raise ExportError("The selected debug app has no full saved state to export.")
        state = decode_json(full_state.encode("utf-8"))
        fallen, defeated = legacy_echo(reader.read_file(ECHO_PATH, optional=True))
        if state.get("fallenHero") is None and fallen is not None:
            state["fallenHero"] = fallen
        if not state.get("defeatedEchoId"):
            state["defeatedEchoId"] = defeated
    return portable_backup(state, now_millis=int(time.time() * 1000) if now_millis is None else now_millis)


def write_exclusive(path: Path, payload: bytes):
    """Never replace an existing backup or follow an output symlink."""
    flags = os.O_WRONLY | os.O_CREAT | os.O_EXCL | getattr(os, "O_NOFOLLOW", 0)
    descriptor = None
    created = False
    try:
        descriptor = os.open(path, flags, 0o600)
        created = True
        with os.fdopen(descriptor, "wb") as output:
            descriptor = None
            output.write(payload)
            output.flush()
            os.fsync(output.fileno())
    except FileExistsError:
        raise ExportError("Output already exists. Choose a new filename; nothing was overwritten.") from None
    except BaseException as exc:
        if descriptor is not None:
            os.close(descriptor)
        if created:
            try:
                path.unlink()
            except OSError:
                pass
        if isinstance(exc, (KeyboardInterrupt, SystemExit)):
            raise
        raise ExportError("Cannot write the backup file. No existing file was changed.") from None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="Exact serial from adb devices; no implicit/default device")
    parser.add_argument("--output", required=True, type=Path, help="New private JSON file; existing files are never replaced")
    args = parser.parse_args()
    try:
        if os.path.lexists(args.output):
            raise ExportError("Output already exists. Choose a new filename; nothing was overwritten.")
        reader = AdbReader(args.serial)
        payload = export_progress(reader)
        write_exclusive(args.output, payload)
    except ExportError as exc:
        print(str(exc), file=sys.stderr)
        return 1
    print(f"Portable backup created ({len(payload)} bytes). Import it in PawHero Settings to validate it before changing the installed app.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
