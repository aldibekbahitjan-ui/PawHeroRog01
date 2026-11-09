"""Fixture-only gates for retaining successful native evidence of an identical APK."""
import copy
import hashlib
import json
import tempfile
import unittest
import zipfile
from pathlib import Path

from reuse_workshop_baseline import BRANCH, REPO, REQUIRED, verified_baseline


class BaselineReuseTest(unittest.TestCase):
    def fixture(self, directory, *, success=True, missing_step=False, unsafe=False):
        archive = Path(directory) / "native.zip"
        steps = sorted(REQUIRED - ({"rog-process-persistence"} if missing_step else set()))
        with zipfile.ZipFile(archive, "w") as zipped:
            zipped.writestr("baseline/report.json", json.dumps({"success": success, "package": "com.pawhero.rog",
                "steps": [{"step": name} for name in steps]}))
            if unsafe:
                zipped.writestr("../outside.txt", "bad")
        run = {"id": 17, "status": "completed", "head_branch": BRANCH, "head_sha": "a" * 40,
               "head_repository": {"full_name": REPO}, "path": ".github/workflows/android.yml"}
        source = {"id": 17, "head_sha": "a" * 40}
        native = {"id": 31, "name": "PawHero-workshop-native-17", "expired": False,
                  "workflow_run": source, "size_in_bytes": archive.stat().st_size,
                  "digest": "sha256:" + hashlib.sha256(archive.read_bytes()).hexdigest()}
        apk = {"id": 29, "name": "PawHero-workshop-debug", "expired": False,
               "workflow_run": copy.deepcopy(source), "digest": "sha256:" + "b" * 64}
        return archive, run, native, apk

    def test_complete_successful_suite_is_bound_to_both_source_artifacts(self):
        with tempfile.TemporaryDirectory() as directory:
            args = self.fixture(directory)
            proof = verified_baseline(*args)
            self.assertTrue(proof["baseline_success"])
            self.assertEqual(17, proof["source_run_id"])
            self.assertEqual(29, proof["apk_artifact_id"])
            self.assertEqual(31, proof["native_artifact_id"])

    def test_failed_suite_requires_a_full_fresh_baseline(self):
        with tempfile.TemporaryDirectory() as directory:
            self.assertIsNone(verified_baseline(*self.fixture(directory, success=False)))

    def test_missing_regression_scenario_cannot_be_reused(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaises(ValueError):
                verified_baseline(*self.fixture(directory, missing_step=True))

    def test_different_apk_run_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            args = list(self.fixture(directory)); args[3]["workflow_run"]["id"] = 18
            with self.assertRaises(ValueError):
                verified_baseline(*args)

    def test_different_native_commit_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            args = list(self.fixture(directory)); args[2]["workflow_run"]["head_sha"] = "c" * 40
            with self.assertRaises(ValueError):
                verified_baseline(*args)

    def test_changed_archive_cannot_retain_a_trusted_metadata_hash(self):
        with tempfile.TemporaryDirectory() as directory:
            args = self.fixture(directory); args[0].write_bytes(args[0].read_bytes() + b"changed")
            with self.assertRaises(ValueError):
                verified_baseline(*args)

    def test_unsafe_paths_are_rejected_before_extraction(self):
        with tempfile.TemporaryDirectory() as directory:
            with self.assertRaises(ValueError):
                verified_baseline(*self.fixture(directory, unsafe=True))

    def test_other_repository_and_missing_source_identity_are_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            for changed in ({"head_repository": {"full_name": "other/repository"}}, {"head_sha": ""}):
                args = list(self.fixture(directory)); args[1].update(changed)
                with self.assertRaises(ValueError):
                    verified_baseline(*args)


if __name__ == "__main__":
    unittest.main()
