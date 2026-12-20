"""Interactive, session-only key entry. No clipboard read until the user pastes."""
import queue
import threading
import tkinter as tk
from tkinter import ttk


class Window:
    def __init__(self, root, launch):
        self.root = root
        self.launch = launch
        self.app = None
        self.updates = queue.SimpleQueue()
        root.title("Lumen RTX  ·  Nemotron")
        root.resizable(False, False)
        root.configure(bg="#121917")
        body = tk.Frame(root, bg="#121917", padx=24, pady=22)
        body.pack()
        def label(text, size=10, fg="#e4eae7", bold=False):
            widget = tk.Label(body, text=text, bg="#121917", fg=fg, anchor="w",
                              font=("Segoe UI", size, "bold" if bold else "normal"))
            widget.pack(fill="x", pady=(0, 6))
            return widget
        label("LUMEN RTX   /   NEMOTRON", 15, "#b4f54a", True)
        label("Khóa API NVIDIA", 11, bold=True)
        line = tk.Frame(body, bg="#121917")
        line.pack(fill="x", pady=(1, 7))
        self.key = tk.StringVar(root)
        self.entry = ttk.Entry(line, textvariable=self.key, show="•", width=39,
                               font=("Segoe UI", 12), exportselection=False)
        self.entry.pack(side="left", fill="x", expand=True, ipady=4)
        self.button = ttk.Button(line, text="Dán", width=8, command=self.paste)
        self.button.pack(side="left", padx=(8, 0), ipady=3)
        self.entry.bind("<<Paste>>", self.paste)
        self.entry.bind("<Control-v>", self.paste)
        self.entry.bind("<Control-V>", self.paste)
        self.entry.bind("<Shift-Insert>", self.paste)
        self.entry.bind("<Return>", self.start)
        self.entry.bind("<<Copy>>", lambda event: "break")
        self.entry.bind("<<Cut>>", lambda event: "break")
        self.status = label("", fg="#b4f54a")
        self.key.trace_add("write", self.changed)
        self.changed()
        self.go = ttk.Button(body, text="Bật Nemotron", command=self.start)
        self.go.pack(fill="x", ipady=6, pady=(6, 13))
        label("Giữ cửa sổ mở khi chơi. Đóng để dừng dịch vụ.")
        label("Nhấn J gửi số liệu hiệu năng đến NVIDIA và có thể tốn hạn mức.", 9, "#b5c7bd")
        root.protocol("WM_DELETE_WINDOW", self.close)
        self.focus_task = root.after(120, self.entry.focus_set)
        self.refresh_task = root.after(250, self.refresh)

    def message(self, text, error=False):
        self.status.configure(text=text, fg="#ffbd92" if error else "#b4f54a")

    def changed(self, *_):
        n = len(self.key.get().strip())
        self.message(f"Đã nhập {n} ký tự" if n else "Gõ trực tiếp, nhấn Ctrl+V hoặc chọn Dán.")

    def paste(self, event=None):
        if self.app is not None:
            return "break"
        try:
            value = self.root.clipboard_get().strip()
        except tk.TclError:
            value = ""
        if value:
            self.key.set(value)
            self.entry.icursor("end")
            self.entry.xview_moveto(1)
            self.entry.focus_set()
        else:
            self.message("Bộ nhớ tạm chưa có văn bản. Hãy sao chép lại khóa.", True)
        return "break"

    def start(self, event=None):
        if self.app is not None:
            return "break"
        try:
            self.app = self.launch(self.key.get().strip(), self.updates.put)
        except ValueError:
            self.message("Khóa chưa hợp lệ. Chỉ dán khóa, không kèm dấu cách ở giữa.", True)
            return "break"
        except OSError:
            self.message("Cổng 8000 đang bận. Hãy đóng phiên Nemotron cũ rồi thử lại.", True)
            return "break"
        self.key.set("")
        self.entry.configure(state="disabled")
        self.button.configure(state="disabled")
        self.go.configure(text="Dừng và đóng", command=self.close)
        self.message("Đang chờ trên máy này. Bật F10, chờ 90 khung rồi nhấn J.")
        threading.Thread(target=self.app.serve_forever, args=(0.1,), daemon=True).start()
        return "break"

    def refresh(self):
        while not self.updates.empty():
            status, error = self.updates.get_nowait()
            self.message(status, error)
        self.refresh_task = self.root.after(250, self.refresh)

    def close(self):
        self.root.after_cancel(self.refresh_task)
        self.root.after_cancel(self.focus_task)
        self.key.set("")
        if self.app is not None:
            self.app.server_close()
        self.root.destroy()


def run(launch):
    root = tk.Tk()
    Window(root, launch)
    root.mainloop()
