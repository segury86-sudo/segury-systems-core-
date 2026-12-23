"""Tests for SEGURY work center task handling."""
import tempfile
import unittest
from pathlib import Path
from segury_tasks import create_task, complete_task, load_tasks, save_tasks

class TaskTests(unittest.TestCase):
    def test_create_and_validate(self):
        task = create_task(" preparar informe ", "alta", "2026-12-30")
        self.assertEqual(task["title"], "preparar informe")
        self.assertEqual(task["priority"], "alta")
        with self.assertRaises(ValueError):
            create_task(" ")
        with self.assertRaises(ValueError):
            create_task("tarea", due_date="30/12/2026")

    def test_complete_does_not_mutate_original(self):
        original = create_task("revisar módulo")
        self.assertEqual(complete_task(original)["status"], "completada")
        self.assertEqual(original["status"], "pendiente")

    def test_persistence(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "tasks.json"
            tasks = [create_task("entregar versión", "urgente")]
            save_tasks(path, tasks)
            self.assertEqual(load_tasks(path), tasks)

if __name__ == "__main__":
    unittest.main()
