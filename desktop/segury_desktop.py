#!/usr/bin/env python3
"""segury systems_core desktop edition — Windows and Linux."""
from __future__ import annotations
import json
import os
import tkinter as tk
from tkinter import messagebox
from pathlib import Path

BG = "#050b16"
PANEL = "#0c1728"
CYAN = "#36d9ff"
WHITE = "#edf7ff"
MUTED = "#91a8bc"
MODULES = [
    ("01", "proyecto histórico: robot antiguo", "historia, fallas del prototipo y lecciones aprendidas."),
    ("02", "sistema de alerta inalámbrico", "simulación visual local; no transmite radiofrecuencia."),
    ("03", "3d totem by segury", "espacio reservado para integrar el modelo 3d."),
    ("04", "proyectos esp32", "documentación de automatización, sensores y pruebas."),
    ("05", "segury-ia", "kernel de comandos locales; no contiene un modelo generativo."),
    ("06", "bitácora completa", "registro persistente de ideas en este equipo."),
    ("07", "sistema de seguridad inteligente", "buenas prácticas; no realiza análisis antivirus."),
    ("08", "robot interactivo con visión", "diseño conceptual; no activa cámara ni visión artificial."),
]

def data_path() -> Path:
    root = Path(os.environ.get("APPDATA") or os.environ.get("XDG_DATA_HOME") or Path.home())
    folder = root / "segury-systems-core"
    folder.mkdir(parents=True, exist_ok=True)
    return folder / "bitacora.json"

class SeguryDesktop:
    def __init__(self, root: tk.Tk):
        self.root = root
        self.root.title("segury systems_core · desktop")
        self.root.geometry("980x700")
        self.root.minsize(760, 560)
        self.root.configure(bg=BG)
        self.store = data_path()
        self.notes = self.load_notes()
        self.signal = False
        self.build()

    def load_notes(self):
        try:
            data = json.loads(self.store.read_text(encoding="utf-8"))
            return data if isinstance(data, dict) else {}
        except (OSError, ValueError):
            return {}

    def save_notes(self):
        temp = self.store.with_suffix(".tmp")
        temp.write_text(json.dumps(self.notes, ensure_ascii=False, indent=2), encoding="utf-8")
        temp.replace(self.store)

    def label(self, parent, text, size=12, color=WHITE, bold=False):
        return tk.Label(parent, text=text, bg=parent.cget("bg"), fg=color,
                        font=("Segoe UI", size, "bold" if bold else "normal"),
                        justify="left", anchor="w", wraplength=850)

    def build(self):
        header = tk.Frame(self.root, bg=BG, padx=24, pady=18)
        header.pack(fill="x")
        self.label(header, "segury", 28, CYAN, True).pack(side="left")
        self.label(header, "systems_core  ·  desktop", 15).pack(side="left", padx=10, pady=(10, 0))
        self.label(self.root, "núcleo central · windows / linux", 10, MUTED).pack(anchor="w", padx=28)
        self.body = tk.Frame(self.root, bg=BG, padx=24, pady=18)
        self.body.pack(fill="both", expand=True)
        self.show_home()

    def clear(self):
        for child in self.body.winfo_children():
            child.destroy()

    def card(self, parent, title, detail, command):
        box = tk.Frame(parent, bg=PANEL, padx=16, pady=12, highlightthickness=1, highlightbackground="#17334b")
        box.pack(fill="x", pady=5)
        tk.Button(box, text=title, command=command, bg=PANEL, fg=CYAN, activebackground=PANEL,
                  activeforeground=WHITE, relief="flat", font=("Segoe UI", 12, "bold"),
                  anchor="w", cursor="hand2").pack(fill="x")
        self.label(box, detail, 10, MUTED).pack(fill="x", pady=(3, 0))

    def show_home(self):
        self.clear()
        self.label(self.body, "sistema de control", 22, WHITE, True).pack(anchor="w")
        self.label(self.body, "este fue el primer paso. el origen de todo.", 11, MUTED).pack(anchor="w", pady=(3, 12))
        self.label(self.body, "◉", 42, CYAN, True).pack(pady=4)
        area = tk.Frame(self.body, bg=BG)
        area.pack(fill="both", expand=True)
        left = tk.Frame(area, bg=BG)
        left.pack(side="left", fill="both", expand=True, padx=(0, 8))
        right = tk.Frame(area, bg=BG)
        right.pack(side="left", fill="both", expand=True, padx=(8, 0))
        for i, item in enumerate(MODULES):
            parent = left if i < 4 else right
            self.card(parent, f"módulo {item[0]} · {item[1]}", item[2], lambda m=item: self.show_module(m))
        tk.Button(self.body, text="abrir kernel", command=self.kernel, bg=CYAN, fg=BG,
                  relief="flat", padx=16, pady=8).pack(anchor="e", pady=8)

    def show_module(self, module):
        self.clear()
        number, title, detail = module
        self.label(self.body, f"módulo {number}", 11, CYAN, True).pack(anchor="w")
        self.label(self.body, title, 22, WHITE, True).pack(anchor="w", pady=(4, 4))
        self.label(self.body, detail, 11, MUTED).pack(anchor="w", pady=(0, 18))
        if number == "02":
            self.label(self.body, "transmisor xl1461rk  →  receptor xl1345tg", 13).pack(anchor="w", pady=8)
            state = self.label(self.body, "○ esperando señal · led virtual apagado", 12, MUTED)
            state.pack(anchor="w", pady=8)
            def toggle():
                self.signal = not self.signal
                state.config(text="● señal recibida · led virtual encendido" if self.signal else "○ esperando señal · led virtual apagado",
                             fg=CYAN if self.signal else MUTED)
            tk.Button(self.body, text="activar / desactivar señal virtual", command=toggle, bg=CYAN, fg=BG).pack(anchor="w")
            self.label(self.body, "demostración local: no controla hardware físico.", 10, MUTED).pack(anchor="w", pady=8)
        elif number == "06":
            self.show_notes()
        elif number == "01":
            for line in ["fallas identificadas:", "• inestabilidad al mantenerse en pie.",
                         "• piezas que se desprendían.", "• dificultad para interpretar órdenes.",
                         "lección: convertir cada error en un requisito verificable."]:
                self.label(self.body, line, 12, MUTED if line.startswith("•") else WHITE).pack(anchor="w", pady=5)
        else:
            self.label(self.body, "esta sección es informativa o conceptual en esta versión. sus funciones físicas aún no están integradas.", 12, MUTED).pack(anchor="w", pady=8)
        self.label(self.body, "bitácora de ideas de este módulo", 13, CYAN, True).pack(anchor="w", pady=(18, 5))
        entry = tk.Entry(self.body, bg=PANEL, fg=WHITE, insertbackground=WHITE, relief="flat")
        entry.pack(fill="x", ipady=8)
        def add():
            note = entry.get().strip()
            if not note:
                return
            self.notes.setdefault(number, [])
            if note not in self.notes[number]:
                self.notes[number].append(note)
                self.save_notes()
            entry.delete(0, "end")
            messagebox.showinfo("segury", "idea registrada correctamente en la bitácora.")
        tk.Button(self.body, text="guardar idea", command=add, bg=CYAN, fg=BG).pack(anchor="w", pady=7)
        tk.Button(self.body, text="volver al núcleo", command=self.show_home, bg=PANEL, fg=CYAN, relief="flat").pack(anchor="w", pady=8)

    def show_notes(self):
        for number, notes in self.notes.items():
            for note in notes:
                self.label(self.body, f"módulo {number} · {note}", 11, MUTED).pack(anchor="w", pady=3)
        if not self.notes:
            self.label(self.body, "todavía no hay ideas registradas.", 11, MUTED).pack(anchor="w")

    def kernel(self):
        from tkinter import simpledialog
        query = simpledialog.askstring("segury kernel", "escribe un comando:", parent=self.root)
        if query is None:
            return
        q = query.lower()
        if "estado" in q or "módulos" in q:
            answer = "revisando estado... ocho módulos registrados; algunas funciones siguen en fase conceptual."
        elif "robot antiguo" in q or "lección" in q:
            answer = "cada error del pasado construye el diseño sólido del futuro."
        elif "idea" in q:
            answer = "puedes registrar ideas desde cualquier módulo; se guardan localmente."
        else:
            answer = "comando recibido. kernel local de reglas; ia generativa todavía no integrada."
        messagebox.showinfo("segury kernel", answer)

if __name__ == "__main__":
    root = tk.Tk()
    SeguryDesktop(root)
    root.mainloop()
