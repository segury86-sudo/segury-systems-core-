"""Local, dependency-free storage for SEGURY desktop editions."""
from __future__ import annotations

import json
import os
from pathlib import Path
from typing import Any


def data_path(platform: str | None = None) -> Path:
    """Return the platform-appropriate per-user data file path."""
    platform = platform or os.name
    if platform == "nt":
        base = Path(os.environ.get("LOCALAPPDATA") or os.environ.get("APPDATA") or Path.home())
    else:
        base = Path(os.environ.get("XDG_DATA_HOME") or (Path.home() / ".local" / "share"))
    folder = base / "segury-systems-core"
    folder.mkdir(parents=True, exist_ok=True)
    return folder / "bitacora.json"


def load_notes(path: Path) -> dict[str, list[str]]:
    """Load valid notes; recover safely from missing or malformed files."""
    try:
        raw: Any = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError):
        return {}
    if not isinstance(raw, dict):
        return {}
    cleaned: dict[str, list[str]] = {}
    for key, value in raw.items():
        if isinstance(key, str) and isinstance(value, list):
            notes = [item.strip() for item in value if isinstance(item, str) and item.strip()]
            if notes:
                cleaned[key] = notes
    return cleaned


def save_notes(path: Path, notes: dict[str, list[str]]) -> None:
    """Write notes atomically so an interrupted save won't truncate the log."""
    path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_suffix(path.suffix + ".tmp")
    payload = json.dumps(notes, ensure_ascii=False, indent=2)
    try:
        temp.write_text(payload, encoding="utf-8")
        os.replace(temp, path)
    finally:
        try:
            temp.unlink(missing_ok=True)
        except OSError:
            pass
