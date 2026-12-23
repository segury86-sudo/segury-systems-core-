"""Task management primitives for the SEGURY work center."""
from __future__ import annotations

import json
import os
from datetime import date, datetime, timezone
from pathlib import Path
from uuid import uuid4

PRIORITIES = {"normal", "alta", "urgente"}
STATUSES = {"pendiente", "en curso", "completada"}


def create_task(title: str, priority: str = "normal", due_date: str = "") -> dict:
    title = title.strip()
    if not title:
        raise ValueError("escribe el nombre de la tarea.")
    if priority not in PRIORITIES:
        raise ValueError("selecciona una prioridad válida.")
    due_date = due_date.strip()
    if due_date and due_date != "aaaa-mm-dd":
        try:
            parsed = date.fromisoformat(due_date)
            if parsed.isoformat() != due_date:
                raise ValueError
        except ValueError as exc:
            raise ValueError("la fecha debe tener formato aaaa-mm-dd.") from exc
    else:
        due_date = ""
    return {
        "id": uuid4().hex,
        "title": title,
        "priority": priority,
        "status": "pendiente",
        "due_date": due_date,
        "created_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
    }


def update_task_status(task: dict, status: str) -> dict:
    if status not in STATUSES:
        raise ValueError("estado de tarea no válido.")
    updated = dict(task)
    updated["status"] = status
    return updated


def complete_task(task: dict) -> dict:
    """Backward-compatible helper for callers that only need completion."""
    return update_task_status(task, "completada")


def load_tasks(path: Path) -> list[dict]:
    try:
        raw = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError):
        return []
    if not isinstance(raw, list):
        return []
    valid = []
    for item in raw:
        if not isinstance(item, dict):
            continue
        if not all(isinstance(item.get(key), str) for key in ("id", "title", "priority", "status")):
            continue
        if not item["id"].strip() or not item["title"].strip():
            continue
        if item["priority"] not in PRIORITIES or item["status"] not in STATUSES:
            continue
        due = item.get("due_date", "")
        if not isinstance(due, str):
            continue
        if due:
            try:
                if date.fromisoformat(due).isoformat() != due:
                    continue
            except ValueError:
                continue
        valid.append({
            "id": item["id"], "title": item["title"], "priority": item["priority"],
            "status": item["status"], "due_date": due,
            "created_at": item.get("created_at", ""),
        })
    return valid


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
