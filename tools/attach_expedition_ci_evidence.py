#!/usr/bin/env python3
"""Preserve actual native CI evidence in the existing private PawHero draft.

The temporary ZIP is never a product release file. This helper cannot create,
publish, delete or replace a release or asset. Diagnostics and failing reports
are retained as recorded; only the workflow's separate full gate allows delivery.
"""
from __future__ import annotations

import argparse
import contextlib
import hashlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import unittest
import zipfile
from dataclasses import dataclass
from pathlib import Path
from unittest.mock import patch

from attach_release_assets_expedition import (
    EXPECTED_FILES, REPOSITORY, TAG, DraftUploader,
    UploadError, digest_file, is_evidence_asset_name, upload_path, validate_asset,
)


@dataclass(frozen=True)
class EvidenceContext:
    source_commit: str
    workflow_run_id: str
    workflow_attempt: str
    phone_apk_sha256: str
    diagnostic_only: bool

    def validate(self):
        if (re.fullmatch(r"[0-9a-f]{40}", self.source_commit) is None
                or re.fullmatch(r"[1-9][0-9]*", self.workflow_run_id) is None
                or re.fullmatch(r"[1-9][0-9]*", self.workflow_attempt) is None
                or re.fullmatch(r"[0-9a-f]{64}", self.phone_apk_sha256) is None
                or type(self.diagnostic_only) is not bool):
            raise UploadError("Invalid current source/run/APK evidence context")

    @property
    def filename(self) -> str:
        self.validate()
        return (f"PawHero-expeditions-native-evidence-{self.workflow_run_id}"
                f"-a{self.workflow_attempt}.zip")


def read_object(path: Path) -> dict:
    try:
        result = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError):
        raise UploadError(f"Evidence JSON is missing or invalid: {path.name}") from None
    if not isinstance(result, dict):
        raise UploadError(f"Evidence JSON is not an object: {path.name}")
    return result


def validate_units(summary: dict, context: EvidenceContext):
    fields = ("tests", "failures", "errors", "skipped")
    if (summary.get("success") is not True
            or summary.get("source_commit") != context.source_commit
            or str(summary.get("workflow_run")) != context.workflow_run_id
            or not isinstance(summary.get("modules"), dict)
            or set(summary["modules"]) != {"shared", "mobile"}):
        raise UploadError("Unit summary must belong to this source and fresh workflow run")
    totals = dict.fromkeys(fields, 0)
    for module in summary["modules"].values():
        if (not isinstance(module, dict)
                or any(type(module.get(field)) is not int or module[field] < 0 for field in fields)
                or type(module.get("suites")) is not int or module["suites"] <= 0
                or module["tests"] <= 0 or any(module[field] for field in fields[1:])):
            raise UploadError("Unit summary requires actual passing, unskipped module results")
        for field in fields:
            totals[field] += module[field]
    if summary.get("totals") != totals:
        raise UploadError("Unit summary totals do not match its actual modules")


def validate_native_context(native: Path, context: EvidenceContext):
    report_names = ("combined-report.json", "diagnostic-report.json",
                    "baseline/report.json", "storybook/report.json",
                    "world/report.json", "expedition/report.json", "onboarding/report.json")
    reports = [native / name for name in report_names if (native / name).is_file()]
    if not reports:
        raise UploadError("No actual native report exists; no evidence ZIP can be created")
    for path in reports:
        value = read_object(path)
        # Suite reports need not contain provenance. The orchestration reports do.
        if path.parent == native:
            if (value.get("phone_apk_sha256") != context.phone_apk_sha256
                    or str(value.get("apk_build_run")) != context.workflow_run_id
                    or str(value.get("verification_run")) != context.workflow_run_id
                    or value.get("diagnostic_only", False) is not context.diagnostic_only):
                raise UploadError("Native report belongs to a different APK/run/mode")
            if path.name == "diagnostic-report.json" and not context.diagnostic_only:
                raise UploadError("Diagnostic report cannot become full delivery evidence")
            if path.name == "combined-report.json" and context.diagnostic_only:
                raise UploadError("Full report cannot be relabelled as diagnostics")


def build_evidence(native: Path, units: Path, output: Path, context: EvidenceContext) -> Path:
    context.validate()
    if native.is_symlink() or not native.is_dir() or units.is_symlink() or not units.is_file():
        raise UploadError("Expected regular native evidence and actual unit summary")
    summary = read_object(units)
    validate_units(summary, context)
    validate_native_context(native, context)
    reserved = {"unit-tests-summary.json", "evidence-metadata.json"}
    files = []
    for path in sorted(native.rglob("*")):
        relative = path.relative_to(native)
        name = relative.as_posix()
        if (path.is_symlink() or not name or "\\" in name or ":" in name
                or any(ord(character) < 32 or ord(character) == 127 for character in name)
                or any(part in ("", ".", "..") for part in relative.parts)
                or relative.parts[0] in reserved):
            raise UploadError("Unsafe or reserved native evidence path")
        if path.is_dir():
            continue
        if not path.is_file():
            raise UploadError("Native evidence must contain only regular files")
        files.append((path, name))
    if not files:
        raise UploadError("Native evidence is empty")
    if output.is_symlink():
        raise UploadError("Evidence output directory must not be a symbolic link")
    output.mkdir(parents=True, exist_ok=True)
    archive_path = output / context.filename
    if archive_path.exists() or archive_path.is_symlink():
        raise UploadError("Temporary evidence ZIP already exists; replacement is forbidden")
    metadata = dict(kind="private-draft-native-evidence", **context.__dict__, files={})
    # Exclusive creation prevents accidental replacement on local or CI retries.
    with archive_path.open("xb") as destination:
        with zipfile.ZipFile(destination, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            for path, name in files + [(units, "unit-tests-summary.json")]:
                before = path.stat()
                digest = hashlib.sha256()
                size = 0
                with path.open("rb") as source, archive.open(name, "w", force_zip64=True) as entry:
                    for block in iter(lambda: source.read(1024 * 1024), b""):
                        entry.write(block)
                        size += len(block)
                        digest.update(block)
                after = path.stat()
                if ((before.st_size, before.st_mtime_ns) != (after.st_size, after.st_mtime_ns)
                        or size != after.st_size):
                    raise UploadError("Evidence changed during ZIP creation")
                metadata["files"][name] = {"size": size, "sha256": digest.hexdigest()}
            archive.writestr("evidence-metadata.json", json.dumps(metadata, indent=2) + "\n")
    with zipfile.ZipFile(archive_path) as archive:
        if archive.testzip() is not None:
            raise UploadError("Temporary evidence ZIP failed CRC verification")
    digest_file(archive_path)
    return archive_path


def attach_evidence(uploader: DraftUploader, path: Path, context: EvidenceContext) -> dict:
    context.validate()
    if path.name != context.filename or path.is_symlink() or not path.is_file():
        raise UploadError("Expected the exact current run/attempt temporary evidence ZIP")
    size, digest = digest_file(path)
    release = uploader.verify_draft()
    if any(asset.get("name") == path.name for asset in release["assets"]):
        raise UploadError("Temporary evidence asset already exists; replacement is forbidden")
    asset = uploader.upload(path, size, digest, release["upload_url"])
    if type(asset.get("id")) is not int or asset["id"] <= 0:
        raise UploadError("Temporary evidence upload returned no valid asset ID")
    # Never trust only POST metadata; require SHA and size from a fresh release GET.
    confirmed = uploader.verify_draft()
    matches = [item for item in confirmed["assets"] if item.get("name") == path.name]
    if len(matches) != 1 or matches[0].get("id") != asset["id"]:
        raise UploadError("Temporary evidence asset could not be confirmed")
    validate_asset(matches[0], path.name, size, digest, require_digest=True)
    record = {"kind": "private-draft-native-evidence", "name": path.name,
              "asset_id": asset["id"], "size": size, "sha256": digest,
              **context.__dict__}
    print(json.dumps(record, separators=(",", ":")), flush=True)
    return record


class EvidenceSafetyTests(unittest.TestCase):
    """Pure filesystem and mocked API tests; never use credentials or network."""

    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.native = self.root / "native"
        (self.native / "expedition").mkdir(parents=True)
        self.context = EvidenceContext("a" * 40, "123", "2", "b" * 64, False)
        self.report = {"success": False, "baseline_reused": False,
                       "phone_apk_sha256": self.context.phone_apk_sha256,
                       "apk_build_run": "123", "verification_run": "123"}
        (self.native / "combined-report.json").write_text(json.dumps(self.report))
        (self.native / "expedition/report.json").write_text('{"success":false}')
        (self.native / "expedition/failure.png").write_bytes(b"actual screenshot bytes")
        self.units = self.root / "units.json"
        module = {"tests": 70, "failures": 0, "errors": 0, "skipped": 0, "suites": 1}
        self.summary = {"success": True, "source_commit": "a" * 40, "workflow_run": "123",
                        "modules": {"shared": dict(module), "mobile": dict(module)},
                        "totals": {"tests": 140, "failures": 0, "errors": 0, "skipped": 0}}
        self.units.write_text(json.dumps(self.summary))

    def archive(self):
        return build_evidence(self.native, self.units, self.root / "out", self.context)

    def uploader(self, assets=None):
        uploader = DraftUploader("unused-test-token", 42)
        release = {"id": 42, "tag_name": TAG, "draft": True, "assets": assets or [],
                   "upload_url": f"https://uploads.github.com/repos/{REPOSITORY}/releases/42/assets{{?name,label}}"}
        uploader.get = lambda suffix="": ({"full_name": REPOSITORY, "private": True}
                                          if not suffix else release)
        return uploader, release

    def test_only_exact_ascii_positive_run_attempt_names(self):
        good = self.context.filename
        self.assertTrue(is_evidence_asset_name(good))
        for name in (good.replace("123", "0"), good.replace("a2", "a0"),
                     good.replace("123", "1٢3"), "../" + good, good + ".zip", "other.zip"):
            self.assertFalse(is_evidence_asset_name(name))
        with self.assertRaises(UploadError):
            upload_path("https://attacker.example/assets", good, 42)

    def test_crc_actual_bytes_metadata_and_failure_remain_actual(self):
        path = self.archive()
        with zipfile.ZipFile(path) as archive:
            self.assertIsNone(archive.testzip())
            self.assertEqual(archive.read("expedition/failure.png"), b"actual screenshot bytes")
            self.assertFalse(json.loads(archive.read("combined-report.json"))["success"])
            self.assertEqual(json.loads(archive.read("unit-tests-summary.json")), self.summary)
            metadata = json.loads(archive.read("evidence-metadata.json"))
            for key, value in self.context.__dict__.items():
                self.assertEqual(metadata[key], value)
            for name, item in metadata["files"].items():
                self.assertEqual(hashlib.sha256(archive.read(name)).hexdigest(), item["sha256"])
        with self.assertRaises(UploadError):
            self.archive()

    def test_missing_report_symlink_and_reserved_paths_are_refused(self):
        (self.native / "combined-report.json").unlink()
        (self.native / "expedition/report.json").unlink()
        with self.assertRaises(UploadError):
            self.archive()
        (self.native / "expedition/report.json").write_text('{"success":false}')
        link = self.native / "unsafe"
        link.symlink_to(self.units)
        with self.assertRaises(UploadError):
            self.archive()
        link.unlink()
        (self.native / "unit-tests-summary.json").write_text("reserved")
        with self.assertRaises(UploadError):
            self.archive()

    def test_source_run_apk_mode_and_unit_totals_mismatch_refused(self):
        for key, value in (("phone_apk_sha256", "c" * 64), ("apk_build_run", "124"),
                           ("verification_run", "124"), ("diagnostic_only", True)):
            with self.subTest(key=key):
                (self.native / "combined-report.json").write_text(json.dumps(dict(self.report, **{key: value})))
                with self.assertRaises(UploadError):
                    self.archive()
        (self.native / "combined-report.json").write_text(json.dumps(self.report))
        for changed in (dict(self.summary, source_commit="c" * 40),
                        dict(self.summary, workflow_run="124"), dict(self.summary, totals={})):
            self.units.write_text(json.dumps(changed))
            with self.assertRaises(UploadError):
                self.archive()

    def test_private_exact_draft_and_only_verified_temp_extras(self):
        uploader, release = self.uploader()
        for key, value in (("draft", False), ("tag_name", "wrong"), ("id", 43)):
            original = release[key]
            release[key] = value
            with self.assertRaises(UploadError):
                uploader.verify_draft()
            release[key] = original
        with patch.object(uploader, "get", return_value={"full_name": REPOSITORY, "private": False}):
            with self.assertRaises(UploadError):
                uploader.verify_draft()
        for assets in ([{"name": "foreign.zip"}], [{"name": self.context.filename}],
                       [{"name": EXPECTED_FILES[0]}, {"name": EXPECTED_FILES[0]}]):
            release["assets"] = assets
            with self.assertRaises(UploadError):
                uploader.verify_draft()

    def test_upload_confirmed_digest_and_duplicate_never_overwritten(self):
        path = self.archive()
        size, digest = digest_file(path)
        uploader, release = self.uploader()
        asset = {"id": 9, "name": path.name, "state": "uploaded", "size": size,
                 "digest": f"sha256:{digest}"}
        def uploaded(*args):
            release["assets"].append(dict(asset))
            return dict(asset, digest=None)
        with patch.object(uploader, "upload", side_effect=uploaded) as mocked, contextlib.redirect_stdout(io.StringIO()):
            record = attach_evidence(uploader, path, self.context)
            self.assertEqual(record["sha256"], digest)
            self.assertEqual(mocked.call_count, 1)
            with self.assertRaises(UploadError):
                attach_evidence(uploader, path, self.context)
            self.assertEqual(mocked.call_count, 1)
        uploader, release = self.uploader()
        def wrong_digest(*args):
            release["assets"].append(dict(asset, digest="sha256:" + "0" * 64))
            return asset
        with patch.object(uploader, "upload", side_effect=wrong_digest):
            with self.assertRaises(UploadError):
                attach_evidence(uploader, path, self.context)

    def test_diagnostic_failure_proof_keeps_ineligible_report(self):
        (self.native / "combined-report.json").unlink()
        diagnostic = dict(self.report, diagnostic_only=True, delivery_eligible=False)
        (self.native / "diagnostic-report.json").write_text(json.dumps(diagnostic))
        self.context = EvidenceContext("a" * 40, "123", "2", "b" * 64, True)
        path = self.archive()
        with zipfile.ZipFile(path) as archive:
            self.assertFalse(json.loads(archive.read("diagnostic-report.json"))["delivery_eligible"])
            self.assertTrue(json.loads(archive.read("evidence-metadata.json"))["diagnostic_only"])

    def test_final_four_assets_allow_only_verified_temporary_proof(self):
        temporary = {"id": 9, "name": self.context.filename, "state": "uploaded", "size": 100,
                     "digest": "sha256:" + "b" * 64}
        uploader, release = self.uploader([temporary])
        delivery = self.root / "delivery"
        delivery.mkdir()
        for name in EXPECTED_FILES:
            (delivery / name).write_bytes(name.encode())
        def uploaded(path, size, digest, endpoint):
            asset = {"id": len(release["assets"]) + 10, "name": path.name,
                     "state": "uploaded", "size": size, "digest": "sha256:" + digest}
            release["assets"].append(asset)
            return asset
        with patch.object(uploader, "upload", side_effect=uploaded), contextlib.redirect_stdout(io.StringIO()):
            uploader.attach(delivery)
        self.assertEqual(len(release["assets"]), 5)
        self.assertEqual(release["assets"][0], temporary)
        release["assets"].append({"id": 99, "name": "foreign.zip"})
        with self.assertRaises(UploadError):
            uploader.attach(delivery)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--native", type=Path, default=Path("build/device-smoke-expeditions"))
    parser.add_argument("--unit-summary", type=Path, default=Path("build/unit-tests-summary.json"))
    parser.add_argument("--apk", type=Path, default=Path("native-apk/mobile-debug.apk"))
    parser.add_argument("--output-directory", type=Path, default=Path("build/private-native-evidence"))
    parser.add_argument("--record", type=Path, default=Path("build/native-evidence-upload.json"))
    parser.add_argument("--release-id", type=int)
    parser.add_argument("--prepare-only", action="store_true",
                        help="Build the actual local evidence ZIP without exporting to GitHub")
    parser.add_argument("--diagnostic-only", action="store_true")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        result = unittest.TextTestRunner(verbosity=2).run(unittest.defaultTestLoader.loadTestsFromTestCase(EvidenceSafetyTests))
        return 0 if result.wasSuccessful() else 1
    if args.prepare_only and args.release_id is not None:
        parser.error("--prepare-only cannot be combined with --release-id")
    if not args.prepare_only and (args.release_id is None or args.release_id <= 0):
        parser.error("--release-id must identify the existing positive private draft")
    token = os.environ.get("GH_TOKEN", "").strip()
    if not args.prepare_only and not token:
        parser.error("GH_TOKEN is required for the existing private draft")
    try:
        if os.environ.get("GITHUB_REPOSITORY") != REPOSITORY:
            raise UploadError("Evidence export requires the private PawHero CI repository")
        source = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
        run = os.environ.get("GITHUB_RUN_ID", "")
        if os.environ.get("SOURCE_RUN_ID") != run:
            raise UploadError("Only a fresh APK built in the current run can export evidence")
        if args.apk.is_symlink() or not args.apk.is_file():
            raise UploadError("The current raw phone APK is missing")
        _, phone_sha = digest_file(args.apk)
        context = EvidenceContext(source, run, os.environ.get("GITHUB_RUN_ATTEMPT", ""), phone_sha, args.diagnostic_only)
        uploader = None if args.prepare_only else DraftUploader(token, args.release_id)
        if uploader is not None:
            uploader.verify_draft()
        archive = build_evidence(args.native, args.unit_summary, args.output_directory, context)
        if uploader is None:
            size, digest = digest_file(archive)
            print(json.dumps({"kind": "local-native-evidence", "name": archive.name,
                              "size": size, "sha256": digest, **context.__dict__}), flush=True)
            return 0
        record = attach_evidence(uploader, archive, context)
        args.record.parent.mkdir(parents=True, exist_ok=True)
        with args.record.open("x", encoding="utf-8") as stream:
            stream.write(json.dumps(record, indent=2) + "\n")
    except (UploadError, OSError, subprocess.SubprocessError) as exc:
        print(str(exc) if isinstance(exc, UploadError) else "Evidence preparation failed", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
