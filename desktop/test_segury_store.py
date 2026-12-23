"""Regression tests for SEGURY desktop local storage."""
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from segury_store import data_path, load_notes, save_notes


class StorageTests(unittest.TestCase):
    def test_linux_path_uses_xdg_data_home(self):
        with tempfile.TemporaryDirectory() as tmp, patch("segury_store.os.name", "posix"), patch.dict(os.environ, {"XDG_DATA_HOME": tmp}, clear=False):
            self.assertEqual(data_path(), Path(tmp) / "segury-systems-core" / "bitacora.json")

    def test_windows_path_uses_local_app_data(self):
        with tempfile.TemporaryDirectory() as tmp, patch("segury_store.os.name", "nt"), patch.dict(os.environ, {"LOCALAPPDATA": tmp}, clear=False):
            self.assertEqual(data_path(), Path(tmp) / "segury-systems-core" / "bitacora.json")

    def test_round_trip_and_atomic_temp_cleanup(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "data" / "bitacora.json"
            expected = {"06": ["primera idea", "segunda idea"]}
            save_notes(path, expected)
            self.assertEqual(load_notes(path), expected)
            self.assertFalse(path.with_suffix(".json.tmp").exists())

    def test_malformed_json_recovers_as_empty(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "broken.json"
            path.write_text("{no es json", encoding="utf-8")
            self.assertEqual(load_notes(path), {})

    def test_invalid_entries_are_filtered(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "mixed.json"
            path.write_text(json.dumps({"06": [" idea ", 4, "", None], "bad": "not-a-list"}), encoding="utf-8")
            self.assertEqual(load_notes(path), {"06": ["idea"]})


if __name__ == "__main__":
    unittest.main()
