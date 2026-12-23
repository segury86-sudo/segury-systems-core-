"""Task management primitives for the SEGURY work center."""
from __future__ import annotations
import json
import os
from datetime import date, datetime, timezone
from pathlib import Path
from uuid import uuid4

PRIORITIES = {"normal", "alta", "urgente"}
STATUSES = {"pendiente", "completada"}

def create_task(title: str, priority: str = "normal", due_date: str = "") -> dict:
    title = title.strip()
    if not title:
        raise ValueError("escribe el nombre de la tarea.")
    if priority not in PRIORITIES:
        raise ValueError("selecciona una prioridad válida.")
    due_date = due_date.strip()
    if due_date and due_date != "aaaa-mm-dd":
        try:
            date.fromisoformat(due_date)
        except ValueError as exc:
            raise ValueError("la fecha debe tener formato aaaa-mm-dd.") from exc
    else:
        due_date = ""
    return {"id": uuid4().hex, "title": title, "priority": priority, "status": "pendiente",
            "due_date": due_date, "created_at": datetime.now(timezone.utc).isoformat(timespec="seconds")}

def complete_task(task: dict) -> dict:
    updated = dict(task)
    updated["status"] = "completada"
    return updated

def load_tasks(path: Path) -> list[dict]:
    try:
        raw = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError):
        return []
    if not isinstance(raw, list):
        return []
    return [item for item in raw if isinstance(item, dict) and isinstance(item.get("id"), str)
            and isinstance(item.get("title"), str) and item.get("priority") in PRIORITIES
            and item.get("status") in STATUSES and isinstance(item.get("due_date", ""), str)]

def save_tasks(path: Path, tasks: list[dict]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_suffix(path.suffix + ".tmp")
    try:
        temp.write_text(json.dumps(tasks, ensure_ascii=False, indent=2), encoding="utf-8")
        os.replace(temp, path)
    finally:
        try:
            temp.unlink(missing_ok=True)
        except OSError:
            pass
