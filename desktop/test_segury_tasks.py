"""Regression tests for SEGURY work-center task handling."""
import json
import tempfile
import unittest
from pathlib import Path

from segury_tasks import (
    complete_task, create_task, load_tasks, save_tasks, update_task_status,
)


class TaskTests(unittest.TestCase):
    def test_create_and_validate(self):
        task = create_task(" preparar informe ", "alta", "2026-12-30")
        self.assertEqual(task["title"], "preparar informe")
        self.assertEqual(task["priority"], "alta")
        self.assertEqual(task["status"], "pendiente")
        with self.assertRaises(ValueError):
            create_task(" ")
        with self.assertRaises(ValueError):
            create_task("tarea", priority="critica")
        for invalid in ("30/12/2026", "20261230", "2026-02-30"):
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                create_task("tarea", due_date=invalid)

    def test_status_transitions_do_not_mutate_original(self):
        original = create_task("revisar módulo")
        in_progress = update_task_status(original, "en curso")
        finished = complete_task(in_progress)
        self.assertEqual(original["status"], "pendiente")
        self.assertEqual(in_progress["status"], "en curso")
        self.assertEqual(finished["status"], "completada")
        with self.assertRaises(ValueError):
            update_task_status(original, "pausada")

    def test_persistence_and_atomic_temp_cleanup(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "tasks.json"
            tasks = [create_task("entregar versión", "urgente")]
            save_tasks(path, tasks)
            self.assertEqual(load_tasks(path), tasks)
            self.assertFalse(path.with_suffix(".json.tmp").exists())

    def test_malformed_json_recovers_empty(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "broken.json"
            path.write_text("{not json", encoding="utf-8")
            self.assertEqual(load_tasks(path), [])

    def test_invalid_records_are_filtered(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "mixed.json"
            path.write_text(json.dumps([
                {"id": "1", "title": "ok", "priority": "normal", "status": "en curso", "due_date": ""},
                {"id": "2", "title": "bad", "priority": "low", "status": "pendiente", "due_date": ""},
                {"id": "3", "title": "bad date", "priority": "alta", "status": "pendiente", "due_date": "20261230"},
            ]), encoding="utf-8")
            self.assertEqual([task["id"] for task in load_tasks(path)], ["1"])


if __name__ == "__main__":
    unittest.main()
