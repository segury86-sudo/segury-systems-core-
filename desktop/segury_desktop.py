#!/usr/bin/env python3
"""segury systems_core desktop edition — Windows and Linux."""
from __future__ import annotations
import tkinter as tk
from tkinter import messagebox, ttk
from pathlib import Path

from segury_store import data_path, load_notes, save_notes
from segury_tasks import load_tasks, save_tasks, create_task, update_task_status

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

class SeguryDesktop:
    def __init__(self, root: tk.Tk):
        self.root = root
        self.root.title("segury systems_core · desktop")
        self.root.geometry("980x700")
        self.root.minsize(760, 560)
        self.root.configure(bg=BG)
        self.store = data_path()
        self.notes = load_notes(self.store)
        self.tasks_store = self.store.with_name("tasks.json")
        self.tasks = load_tasks(self.tasks_store)
        self.signal = False
        self.build()

    def save_notes(self):
        save_notes(self.store, self.notes)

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
        footer = tk.Frame(self.body, bg=BG)
        footer.pack(fill="x", pady=8)
        tk.Button(footer, text="centro de trabajo", command=self.show_tasks, bg=CYAN, fg=BG, relief="flat", padx=16, pady=8).pack(side="left")
        tk.Button(footer, text="abrir kernel", command=self.kernel, bg=PANEL, fg=CYAN, relief="flat", padx=16, pady=8).pack(side="right")


    def show_tasks(self):
        self.clear()
        self.label(self.body, "centro de trabajo", 22, WHITE, True).pack(anchor="w")
        self.label(self.body, "organiza tareas, prioridades y fechas. los datos permanecen en este equipo.", 11, MUTED).pack(anchor="w", pady=(3, 12))
        pending = sum(1 for task in self.tasks if task["status"] == "pendiente")
        in_progress = sum(1 for task in self.tasks if task["status"] == "en curso")
        done = sum(1 for task in self.tasks if task["status"] == "completada")
        summary = tk.Frame(self.body, bg=PANEL, padx=12, pady=10)
        summary.pack(fill="x", pady=(0, 12))
        self.label(summary, f"pendientes: {pending}     en curso: {in_progress}     completadas: {done}     total: {len(self.tasks)}", 12, CYAN, True).pack(anchor="w")
        filterbar = tk.Frame(self.body, bg=BG)
        filterbar.pack(fill="x", pady=(0, 8))
        query_var = tk.StringVar(value=getattr(self, "task_query", ""))
        status_var = tk.StringVar(value=getattr(self, "task_status", "todas"))
        search_entry = tk.Entry(filterbar, textvariable=query_var, bg=PANEL, fg=WHITE,
                                 insertbackground=WHITE, relief="flat")
        search_entry.pack(side="left", fill="x", expand=True, ipady=6, padx=(0, 8))
        search_entry.insert(0, "") if not query_var.get() else None
        status_box = ttk.Combobox(filterbar, textvariable=status_var,
                                  values=["todas", "pendiente", "en curso", "completada"],
                                  state="readonly", width=13)
        status_box.pack(side="left", padx=(0, 8))
        def apply_task_filter():
            self.task_query = query_var.get().strip()
            self.task_status = status_var.get()
            self.show_tasks()
        tk.Button(filterbar, text="filtrar", command=apply_task_filter,
                  bg=CYAN, fg=BG, relief="flat", padx=12).pack(side="left")

        form = tk.Frame(self.body, bg=BG)
        form.pack(fill="x", pady=6)
        self.label(form, "nueva tarea", 13, CYAN, True).pack(anchor="w")
        title = tk.Entry(form, bg=PANEL, fg=WHITE, insertbackground=WHITE, relief="flat")
        title.pack(fill="x", ipady=7, pady=5)
        controls = tk.Frame(form, bg=BG)
        controls.pack(fill="x")
        priority = ttk.Combobox(controls, values=["normal", "alta", "urgente"], state="readonly", width=12)
        priority.set("normal")
        priority.pack(side="left", padx=(0, 8))
        due = tk.Entry(controls, bg=PANEL, fg=WHITE, insertbackground=WHITE, relief="flat", width=16)
        due.insert(0, "aaaa-mm-dd")
        due.pack(side="left", ipady=5)
        def add_task():
            try:
                task = create_task(title.get(), priority.get(), due.get())
            except ValueError as exc:
                messagebox.showwarning("segury", str(exc))
                return
            self.tasks.append(task)
            self.tasks.sort(key=lambda item: (item["status"] == "completada", item["due_date"] or "9999-99-99"))
            save_tasks(self.tasks_store, self.tasks)
            self.show_tasks()
        tk.Button(controls, text="añadir tarea", command=add_task, bg=CYAN, fg=BG, relief="flat", padx=12).pack(side="left", padx=8)
        self.label(self.body, "lista de trabajo", 13, CYAN, True).pack(anchor="w", pady=(12, 4))
        frame = tk.Frame(self.body, bg=PANEL, padx=8, pady=8)
        frame.pack(fill="both", expand=True)
        listing = tk.Listbox(frame, bg=PANEL, fg=WHITE, selectbackground="#15506a", relief="flat", font=("Segoe UI", 10), height=10)
        listing.pack(fill="both", expand=True)
        query = getattr(self, "task_query", "").casefold()
        status_filter = getattr(self, "task_status", "todas")
        visible_tasks = [
            task for task in self.tasks
            if (not query or query in task["title"].casefold())
            and (status_filter == "todas" or task["status"] == status_filter)
        ]
        priority_order = {"urgente": 0, "alta": 1, "normal": 2}
        visible_tasks.sort(key=lambda task: (
            priority_order.get(task["priority"], 3),
            task["due_date"] or "9999-99-99"
        ))
        from datetime import date
        for task in visible_tasks:
            due_text = f" · vence {task['due_date']}" if task["due_date"] else ""
            overdue = False
            if task["status"] != "completada" and task["due_date"]:
                try:
                    overdue = date.fromisoformat(task["due_date"]) < date.today()
                except ValueError:
                    pass
            marker = " · vencida" if overdue else ""
            listing.insert("end", f"[{task['status']}] [{task['priority']}] {task['title']}{due_text}{marker}")
        if not visible_tasks:
            listing.insert("end", "no hay tareas que coincidan con el filtro.")
        actions = tk.Frame(self.body, bg=BG)
        actions.pack(fill="x", pady=8)
        def selected():
            indexes = listing.curselection()
            if not indexes or indexes[0] >= len(visible_tasks):
                return None
            return visible_tasks[indexes[0]]

        def selected_index():
            task = selected()
            if task is None:
                return None
            return next((i for i, item in enumerate(self.tasks) if item["id"] == task["id"]), None)
        def finish():
            index = selected_index()
            if index is None:
                messagebox.showinfo("segury", "selecciona una tarea primero.")
                return
            self.tasks[index] = update_task_status(self.tasks[index], "completada")
            save_tasks(self.tasks_store, self.tasks)
            self.show_tasks()
        def start():
            index = selected_index()
            if index is None:
                messagebox.showinfo("segury", "selecciona una tarea primero.")
                return
            self.tasks[index] = update_task_status(self.tasks[index], "en curso")
            save_tasks(self.tasks_store, self.tasks)
            self.show_tasks()
        def reopen():
            index = selected_index()
            if index is None:
                messagebox.showinfo("segury", "selecciona una tarea primero.")
                return
            self.tasks[index] = update_task_status(self.tasks[index], "pendiente")
            save_tasks(self.tasks_store, self.tasks)
            self.show_tasks()
        def remove():
            index = selected_index()
            if index is None:
                messagebox.showinfo("segury", "selecciona una tarea primero.")
                return
            del self.tasks[index]
            save_tasks(self.tasks_store, self.tasks)
            self.show_tasks()
        tk.Button(actions, text="iniciar tarea", command=start, bg=PANEL, fg=CYAN, relief="flat").pack(side="left")
        tk.Button(actions, text="marcar completada", command=finish, bg=CYAN, fg=BG, relief="flat").pack(side="left", padx=6)
        tk.Button(actions, text="volver a pendiente", command=reopen, bg=PANEL, fg=WHITE, relief="flat").pack(side="left")
        tk.Button(actions, text="eliminar", command=remove, bg=PANEL, fg=WHITE, relief="flat").pack(side="left", padx=6)
        tk.Button(actions, text="volver al núcleo", command=self.show_home, bg=PANEL, fg=CYAN, relief="flat").pack(side="right")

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
