#!/usr/bin/env python3
"""Orange Cat Broadcaster — Linux / Steam Deck edition 0.02.
Portable: bundled PySide6 + static FFmpeg, data beside the app.
Scenes/layers (image, video, music, PNGtuber model, webcam, screen,
text, chat box), record MP4, stream RTMP (Twitch/YouTube/Custom),
Twitch chat read. Canvas 1920x1080 logical, output 720p default.
"""
import json, math, os, socket, subprocess, sys, threading, time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "data"
try:
    DATA.mkdir(parents=True, exist_ok=True)
    (DATA / ".w").write_text("x"); (DATA / ".w").unlink()
except Exception:
    DATA = Path.home() / ".local/share/OrangeCatBroadcaster"; DATA.mkdir(parents=True, exist_ok=True)
FFMPEG = str(ROOT / "ffmpeg" / "ffmpeg") if (ROOT / "ffmpeg" / "ffmpeg").exists() else "ffmpeg"
VERSION = "0.02"
CW, CH = 1920, 1080

from PySide6.QtCore import Qt, QTimer, QUrl, QRectF, QPointF, QSize, Signal, QObject
from PySide6.QtGui import (QImage, QPainter, QColor, QFont, QPixmap, QPen,
    QGuiApplication, QIcon, QBrush)
from PySide6.QtWidgets import (QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout,
    QPushButton, QListWidget, QListWidgetItem, QLabel, QSlider, QCheckBox, QComboBox,
    QLineEdit, QFileDialog, QInputDialog, QMessageBox, QDialog, QFormLayout, QSpinBox,
    QPlainTextEdit, QSplitter, QFrame)
from PySide6.QtMultimedia import (QMediaPlayer, QAudioOutput, QVideoSink, QCamera,
    QMediaCaptureSession, QMediaDevices, QAudioSource, QAudioFormat)

STYLE = """
QWidget{background:#17122b;color:#fff;font-size:15px}
QPushButton{background:#5b4bc4;border:0;border-radius:12px;padding:10px 14px;font-weight:600}
QPushButton:hover{background:#6d5ce0} QPushButton:checked{background:#f5821f}
QPushButton#orange{background:#f5821f} QPushButton#red{background:#c0392b}
QListWidget{background:#221a3f;border:1px solid #3a2f66;border-radius:10px}
QLineEdit,QComboBox,QSpinBox,QPlainTextEdit{background:#221a3f;border:1px solid #3a2f66;border-radius:8px;padding:7px}
QLabel#h{color:#f5821f;font-weight:700;font-size:16px}
"""

def default_state():
    return {"scenes": [{"name": "Scene 1", "bg": "#00b140", "layers": []}],
            "active": 0, "out": "1280x720", "fps": 30, "bitrate": 4500,
            "mic": True, "rtmp_url": "rtmp://live.twitch.tv/app", "rtmp_key": "",
            "twitch_channel": "", "record_dir": str(Path.home() / "Videos" / "Orange Cat Broadcaster")}

class LayerRT:
    """Runtime objects for a layer dict."""
    def __init__(self, layer):
        self.l = layer; self.img = None; self.frame = None
        self.player = None; self.audio = None; self.sink = None
        self.camera = None; self.session = None; self.states = {}
        k, p = layer["kind"], layer.get("path", "")
        if k == "image" and p and Path(p).exists():
            self.img = QImage(p)
        elif k == "video" and p and Path(p).exists():
            self.player = QMediaPlayer(); self.sink = QVideoSink()
            self.player.setVideoSink(self.sink)
            self.audio = QAudioOutput(); self.player.setAudioOutput(self.audio)
            self.audio.setVolume(layer.get("volume", 1.0))
            self.sink.videoFrameChanged.connect(self._vf)
            self.player.setSource(QUrl.fromLocalFile(p))
            if layer.get("loop", True): self.player.setLoops(QMediaPlayer.Infinite)
            self.player.play()
        elif k == "music" and p and Path(p).exists():
            self.player = QMediaPlayer(); self.audio = QAudioOutput()
            self.player.setAudioOutput(self.audio); self.audio.setVolume(layer.get("volume", 0.7))
            self.player.setSource(QUrl.fromLocalFile(p))
            if layer.get("loop", True): self.player.setLoops(QMediaPlayer.Infinite)
            self.player.play()
        elif k == "png" and p and Path(p).is_dir():
            pngs = sorted(Path(p).rglob("*.png"))
            def find(*keys):
                for f in pngs:
                    n = f.name.lower()
                    if all(x in n for x in keys): return QImage(str(f))
                return None
            self.states = {
                "closed": find("closed", "closed") or find("idle") or (QImage(str(pngs[0])) if pngs else None),
                "open": find("open", "open") or find("talk") or find("open"),
                "blink": find("blink") or find("closed"),
            }
            self.img = self.states["closed"]
        elif k == "webcam":
            cams = QMediaDevices.videoInputs()
            if cams:
                self.camera = QCamera(cams[0]); self.sink = QVideoSink()
                self.session = QMediaCaptureSession()
                self.session.setCamera(self.camera); self.session.setVideoSink(self.sink)
                self.sink.videoFrameChanged.connect(self._vf); self.camera.start()
    def _vf(self, fr):
        im = fr.toImage()
        if not im.isNull(): self.frame = im
    def current(self, mouth_open, blink):
        k = self.l["kind"]
        if k == "png":
            if blink and self.states.get("blink"): return self.states["blink"]
            if mouth_open and self.states.get("open"): return self.states["open"]
            return self.states.get("closed") or self.img
        if k in ("video", "webcam"): return self.frame
        return self.img
    def stop(self):
        for o in (self.player, self.camera):
            try:
                if o: o.stop()
            except Exception: pass

class Chat(QObject):
    msg = Signal(str)
    def __init__(self):
        super().__init__(); self.lines = []; self.sock = None; self.thread = None
    def connect_twitch(self, channel):
        self.stop(); channel = channel.strip().lstrip("#").lower()
        if not channel: return
        def run():
            try:
                s = socket.create_connection(("irc.chat.twitch.tv", 6667), timeout=15)
                self.sock = s
                s.sendall(b"NICK justinfan12345\r\n")
                s.sendall(f"JOIN #{channel}\r\n".encode())
                buf = b""
                while self.sock is s:
                    d = s.recv(4096)
                    if not d: break
                    buf += d
                    while b"\r\n" in buf:
                        line, buf = buf.split(b"\r\n", 1)
                        t = line.decode("utf-8", "ignore")
                        if t.startswith("PING"): s.sendall(b"PONG :tmi.twitch.tv\r\n")
                        elif " PRIVMSG " in t:
                            user = t.split("!", 1)[0].lstrip(":")
                            text = t.split(" PRIVMSG ", 1)[1].split(" :", 1)[-1]
                            self.lines.append(f"{user}: {text}"); self.lines = self.lines[-30:]
                            self.msg.emit(self.lines[-1])
            except Exception as e:
                self.msg.emit(f"[chat] {e}")
        self.thread = threading.Thread(target=run, daemon=True); self.thread.start()
    def stop(self):
        if self.sock:
            try: self.sock.close()
            except Exception: pass
            self.sock = None

class Canvas(QWidget):
    def __init__(self, app):
        super().__init__(); self.app = app; self.setMinimumSize(640, 360)
        self.drag = None; self.last = None
    def scale(self): return min(self.width() / CW, self.height() / CH)
    def to_canvas(self, pos):
        s = self.scale(); ox = (self.width() - CW * s) / 2; oy = (self.height() - CH * s) / 2
        return QPointF((pos.x() - ox) / s, (pos.y() - oy) / s)
    def paintEvent(self, _):
        p = QPainter(self); p.fillRect(self.rect(), QColor("#0d0a1a"))
        img = self.app.render_frame(CW, CH)
        s = self.scale(); w, h = int(CW * s), int(CH * s)
        p.drawImage((self.width() - w) // 2, (self.height() - h) // 2,
                    img.scaled(w, h, Qt.IgnoreAspectRatio, Qt.SmoothTransformation))
        sel = self.app.selected_layer()
        if sel and sel["kind"] != "music":
            ox = (self.width() - CW * s) / 2; oy = (self.height() - CH * s) / 2
            p.setPen(QPen(QColor("#f5821f"), 2))
            p.drawRect(QRectF(ox + sel["x"] * s, oy + sel["y"] * s, sel["w"] * s, sel["h"] * s))
        p.end()
    def mousePressEvent(self, e):
        c = self.to_canvas(e.position()); scene = self.app.scene()
        for layer in reversed(scene["layers"]):
            if layer["kind"] == "music" or not layer.get("visible", True): continue
            if layer["x"] <= c.x() <= layer["x"] + layer["w"] and layer["y"] <= c.y() <= layer["y"] + layer["h"]:
                self.app.select_layer(layer); self.drag = layer; self.last = c; return
        self.drag = None
    def mouseMoveEvent(self, e):
        if self.drag is not None and self.last is not None:
            c = self.to_canvas(e.position())
            self.drag["x"] += c.x() - self.last.x(); self.drag["y"] += c.y() - self.last.y()
            self.last = c; self.app.refresh_props()
    def mouseReleaseEvent(self, _): self.drag = None; self.app.save()
    def wheelEvent(self, e):
        sel = self.app.selected_layer()
        if sel and sel["kind"] != "music":
            f = 1.05 if e.angleDelta().y() > 0 else 0.95
            sel["w"] *= f; sel["h"] *= f; self.app.refresh_props(); self.app.save()

class GhostList(QListWidget):
    """Google-Drive-style drag reorder: a lifted semi-transparent copy
    of the row follows the cursor, the row itself stays as a dimmed
    placeholder, and the other rows shift live to open the drop slot.
    Emits reordered(from_row, to_row) on drop; Esc cancels."""
    reordered = Signal(int, int)
    def __init__(self, parent=None):
        super().__init__(parent)
        self._press_pos = None; self._press_row = -1
        self._drag_row = -1; self._ghost = None; self._offset = None
        self._saved = None
    def mousePressEvent(self, e):
        if e.button() == Qt.LeftButton:
            self._press_pos = e.position().toPoint()
            self._press_row = self.row(self.itemAt(self._press_pos))
        super().mousePressEvent(e)
    def mouseMoveEvent(self, e):
        if self._press_pos is not None and self.count() > 1:
            pos = e.position().toPoint()
            if self._drag_row < 0 and (pos - self._press_pos).manhattanLength() > 8 \
                    and 0 <= self._press_row < self.count():
                self._start_drag(pos)
            if self._drag_row >= 0:
                self._move_drag(pos)
                return
        super().mouseMoveEvent(e)
    def mouseReleaseEvent(self, e):
        if self._drag_row >= 0:
            start, final = self._press_row, self._drag_row
            self._end_drag()
            self._press_pos = None; self._press_row = -1
            if final != start:
                self.reordered.emit(start, final)
            return
        self._press_pos = None; self._press_row = -1
        super().mouseReleaseEvent(e)
    def keyPressEvent(self, e):
        if self._drag_row >= 0 and e.key() == Qt.Key_Escape:
            item = self.takeItem(self._drag_row)
            self.insertItem(self._press_row, item)
            self.setCurrentRow(self._press_row)
            self._end_drag()
            self._press_pos = None; self._press_row = -1
            return
        super().keyPressEvent(e)
    def _start_drag(self, pos):
        self._drag_row = self._press_row
        item = self.item(self._drag_row)
        rect = self.visualItemRect(item)
        self._offset = pos - rect.topLeft()
        # lifted semi-transparent copy of the row, orange outline
        src = self.viewport().grab(rect)
        ghost_pm = QPixmap(src.size()); ghost_pm.fill(Qt.transparent)
        painter = QPainter(ghost_pm); painter.setOpacity(0.8)
        painter.drawPixmap(0, 0, src); painter.setOpacity(1.0)
        painter.setPen(QPen(QColor("#f5821f"), 2))
        painter.drawRect(ghost_pm.rect().adjusted(1, 1, -2, -2))
        painter.end()
        self._ghost = QLabel(self.viewport())
        self._ghost.setPixmap(ghost_pm)
        self._ghost.setAttribute(Qt.WA_TransparentForMouseEvents)
        self._ghost.resize(ghost_pm.size())
        self._ghost.move(pos - self._offset); self._ghost.show(); self._ghost.raise_()
        # placeholder: dim the row left behind
        self._saved = (item.foreground(), item.background())
        item.setForeground(QBrush(QColor(150, 150, 160)))
        item.setBackground(QBrush(QColor(40, 34, 70)))
        self.blockSignals(True)  # no scene-switch/props churn mid-drag
    def _move_drag(self, pos):
        self._ghost.move(pos - self._offset); self._ghost.raise_()
        # edge auto-scroll for long lists
        bar = self.verticalScrollBar(); h = self.viewport().height()
        if pos.y() < 28: bar.setValue(bar.value() - bar.singleStep() * 2)
        elif pos.y() > h - 28: bar.setValue(bar.value() + bar.singleStep() * 2)
        row = self.row(self.itemAt(pos))
        if row < 0:  # above first / below last row
            row = 0 if pos.y() < self.visualItemRect(self.item(0)).center().y() \
                else self.count() - 1
        if row != self._drag_row:
            # live move: the other rows shift to open the slot
            item = self.takeItem(self._drag_row)
            self.insertItem(row, item)
            self._drag_row = row
            self.setCurrentRow(row)
    def _end_drag(self):
        if self._ghost is not None:
            self._ghost.hide(); self._ghost.deleteLater(); self._ghost = None
        if 0 <= self._drag_row < self.count() and self._saved is not None:
            item = self.item(self._drag_row)
            item.setForeground(self._saved[0]); item.setBackground(self._saved[1])
        self._saved = None; self._drag_row = -1
        self.blockSignals(False)

class Main(QMainWindow):
    def __init__(self):
        super().__init__(); self.setWindowTitle(f"Orange Cat Broadcaster {VERSION} — Linux")
        if (ROOT / "icon.png").exists(): self.setWindowIcon(QIcon(str(ROOT / "icon.png")))
        self.resize(1280, 800)
        self.state = default_state()
        f = DATA / "broadcaster.json"
        if f.exists():
            try: self.state.update(json.loads(f.read_text()))
            except Exception: pass
        self.rts = {}; self.chat = Chat(); self.chat.msg.connect(lambda m: self.status(m))
        self.proc = None; self.out_kind = None; self.out_start = 0
        self.mic_level = 0.0; self.blink_until = 0; self.next_blink = time.time() + 4
        self.screen_img = None; self.screen_t = 0
        self.build_ui(); self.rebuild_rts(); self.refresh_all(); self.start_mic()
        self.timer = QTimer(self); self.timer.timeout.connect(self.tick); self.timer.start(33)
        if self.state.get("twitch_channel"): self.chat.connect_twitch(self.state["twitch_channel"])

    # ---------- state ----------
    def scene(self): return self.state["scenes"][self.state["active"]]
    def save(self):
        try: (DATA / "broadcaster.json").write_text(json.dumps(self.state, indent=1))
        except Exception: pass
    def selected_layer(self):
        i = self.layer_list.currentRow(); layers = self.scene()["layers"]
        return layers[i] if 0 <= i < len(layers) else None
    def select_layer(self, layer):
        layers = self.scene()["layers"]
        if layer in layers: self.layer_list.setCurrentRow(layers.index(layer))
    def rebuild_rts(self):
        for rt in self.rts.values(): rt.stop()
        self.rts = {id(l): LayerRT(l) for l in self.scene()["layers"]}

    # ---------- UI ----------
    def build_ui(self):
        root = QWidget(); self.setCentralWidget(root); v = QVBoxLayout(root)
        top = QHBoxLayout()
        title = QLabel(f"Orange Cat Broadcaster {VERSION}"); title.setObjectName("h"); top.addWidget(title)
        top.addStretch()
        self.btn_record = QPushButton("● Record"); self.btn_record.setObjectName("red")
        self.btn_record.clicked.connect(lambda: self.toggle_output("record"))
        self.btn_stream = QPushButton("▶ Stream"); self.btn_stream.setObjectName("orange")
        self.btn_stream.clicked.connect(lambda: self.toggle_output("stream"))
        b_conn = QPushButton("Connection"); b_conn.clicked.connect(self.connection_dialog)
        b_set = QPushButton("Settings"); b_set.clicked.connect(self.settings_dialog)
        for b in (b_conn, b_set, self.btn_record, self.btn_stream): top.addWidget(b)
        v.addLayout(top)
        split = QSplitter()
        left = QWidget(); lv = QVBoxLayout(left)
        lv.addWidget(QLabel("Scenes (drag to reorder)"))
        self.scene_list = GhostList(); self.scene_list.currentRowChanged.connect(self.switch_scene)
        self.scene_list.itemDoubleClicked.connect(lambda _: self.rename_scene())
        self.scene_list.reordered.connect(self.scene_reordered)
        lv.addWidget(self.scene_list)
        for label, fn in [("+ Scene", self.add_scene), ("Duplicate", self.dup_scene),
                          ("Delete Scene", self.del_scene), ("Background Colour", self.bg_colour)]:
            b = QPushButton(label); b.clicked.connect(fn); lv.addWidget(b)
        self.chat_view = QPlainTextEdit(); self.chat_view.setReadOnly(True)
        self.chat_view.setPlaceholderText("Twitch chat (set channel in Connection)")
        lv.addWidget(QLabel("Chat")); lv.addWidget(self.chat_view)
        self.chat.msg.connect(lambda m: self.chat_view.appendPlainText(m))
        split.addWidget(left)
        self.canvas = Canvas(self); split.addWidget(self.canvas)
        right = QWidget(); rv = QVBoxLayout(right)
        rv.addWidget(QLabel("Layers (top = front, drag to reorder)"))
        self.layer_list = GhostList(); self.layer_list.currentRowChanged.connect(lambda _: self.refresh_props())
        self.layer_list.reordered.connect(self.layer_reordered)
        rv.addWidget(self.layer_list)
        grid = QHBoxLayout()
        for label, kind in [("Image", "image"), ("Video", "video"), ("Music", "music"),
                            ("PNG Model", "png"), ("Webcam", "webcam"), ("Screen", "screen"),
                            ("Text", "text"), ("Chat Box", "chat")]:
            b = QPushButton("+ " + label); b.clicked.connect(lambda _, k=kind: self.add_layer(k)); grid.addWidget(b)
        rv.addLayout(grid)
        row = QHBoxLayout()
        for label, fn in [("↑ Front", lambda: self.move_layer(-1)), ("↓ Back", lambda: self.move_layer(1)),
                          ("Duplicate", self.dup_layer), ("Delete", self.del_layer)]:
            b = QPushButton(label); b.clicked.connect(fn); row.addWidget(b)
        rv.addLayout(row)
        self.prop_name = QLabel("No layer selected"); rv.addWidget(self.prop_name)
        self.chk_visible = QCheckBox("Visible"); self.chk_visible.toggled.connect(self.prop_changed); rv.addWidget(self.chk_visible)
        rv.addWidget(QLabel("Opacity")); self.sld_opacity = QSlider(Qt.Horizontal)
        self.sld_opacity.setRange(0, 100); self.sld_opacity.valueChanged.connect(self.prop_changed); rv.addWidget(self.sld_opacity)
        rv.addWidget(QLabel("Size")); self.sld_size = QSlider(Qt.Horizontal)
        self.sld_size.setRange(5, 300); self.sld_size.valueChanged.connect(self.size_changed); rv.addWidget(self.sld_size)
        rv.addWidget(QLabel("Volume (video/music)")); self.sld_vol = QSlider(Qt.Horizontal)
        self.sld_vol.setRange(0, 100); self.sld_vol.valueChanged.connect(self.prop_changed); rv.addWidget(self.sld_vol)
        self.chk_loop = QCheckBox("Loop"); self.chk_loop.toggled.connect(self.prop_changed); rv.addWidget(self.chk_loop)
        b_fit = QPushButton("Fit to Screen"); b_fit.clicked.connect(self.fit_layer); rv.addWidget(b_fit)
        b_text = QPushButton("Edit Text"); b_text.clicked.connect(self.edit_text); rv.addWidget(b_text)
        split.addWidget(right)
        split.setSizes([240, 700, 340]); v.addWidget(split, 1)
        self.status_label = QLabel("Ready. Drag layers on the canvas, mouse-wheel scales the selected layer.")
        v.addWidget(self.status_label)
    def status(self, m): self.status_label.setText(str(m)[:220])

    def refresh_all(self):
        self.scene_list.blockSignals(True); self.scene_list.clear()
        for s in self.state["scenes"]: self.scene_list.addItem(s["name"])
        self.scene_list.setCurrentRow(self.state["active"]); self.scene_list.blockSignals(False)
        self.refresh_layers()
    def refresh_layers(self):
        cur = self.layer_list.currentRow(); self.layer_list.blockSignals(True); self.layer_list.clear()
        for l in self.scene()["layers"]:
            self.layer_list.addItem(f"{'👁' if l.get('visible', True) else '—'} {l['name']} [{l['kind']}]")
        if self.scene()["layers"]: self.layer_list.setCurrentRow(min(max(cur, 0), len(self.scene()["layers"]) - 1))
        self.layer_list.blockSignals(False); self.refresh_props()
    def refresh_props(self):
        l = self.selected_layer()
        for w in (self.chk_visible, self.sld_opacity, self.sld_size, self.sld_vol, self.chk_loop):
            w.blockSignals(True)
        if l:
            self.prop_name.setText(f"{l['name']} [{l['kind']}]  {int(l['w'])}×{int(l['h'])} @ {int(l['x'])},{int(l['y'])}")
            self.chk_visible.setChecked(l.get("visible", True))
            self.sld_opacity.setValue(int(l.get("opacity", 1) * 100))
            self.sld_vol.setValue(int(l.get("volume", 1) * 100))
            self.chk_loop.setChecked(l.get("loop", True))
            self.sld_size.setValue(max(5, min(300, int(l["w"] / CW * 100))))
        else:
            self.prop_name.setText("No layer selected")
        for w in (self.chk_visible, self.sld_opacity, self.sld_size, self.sld_vol, self.chk_loop):
            w.blockSignals(False)
    def prop_changed(self):
        l = self.selected_layer()
        if not l: return
        l["visible"] = self.chk_visible.isChecked(); l["opacity"] = self.sld_opacity.value() / 100
        l["volume"] = self.sld_vol.value() / 100; l["loop"] = self.chk_loop.isChecked()
        rt = self.rts.get(id(l))
        if rt and rt.audio: rt.audio.setVolume(l["volume"])
        self.refresh_layers(); self.save()
    def size_changed(self):
        l = self.selected_layer()
        if not l or l["h"] == 0: return
        ratio = l["h"] / l["w"]; l["w"] = CW * self.sld_size.value() / 100; l["h"] = l["w"] * ratio
        self.refresh_props(); self.save()

    # ---------- scenes / layers ----------
    def switch_scene(self, i):
        if 0 <= i < len(self.state["scenes"]) and i != self.state["active"]:
            self.state["active"] = i; self.rebuild_rts(); self.refresh_layers(); self.save()
    def add_scene(self):
        n = len(self.state["scenes"]) + 1
        self.state["scenes"].append({"name": f"Scene {n}", "bg": "#00b140", "layers": []})
        self.state["active"] = len(self.state["scenes"]) - 1
        self.rebuild_rts(); self.refresh_all(); self.save()
    def dup_scene(self):
        s = json.loads(json.dumps(self.scene())); s["name"] += " copy"
        self.state["scenes"].append(s); self.refresh_all(); self.save()
    def del_scene(self):
        if len(self.state["scenes"]) <= 1: return
        del self.state["scenes"][self.state["active"]]; self.state["active"] = 0
        self.rebuild_rts(); self.refresh_all(); self.save()
    def rename_scene(self):
        name, ok = QInputDialog.getText(self, "Rename Scene", "Name", text=self.scene()["name"])
        if ok and name.strip(): self.scene()["name"] = name.strip(); self.refresh_all(); self.save()
    def bg_colour(self):
        from PySide6.QtWidgets import QColorDialog
        c = QColorDialog.getColor(QColor(self.scene()["bg"]), self, "Background")
        if c.isValid(): self.scene()["bg"] = c.name(); self.save()
    def add_layer(self, kind):
        path, name = "", kind.title()
        if kind in ("image", "video", "music"):
            filt = {"image": "Images (*.png *.jpg *.jpeg *.webp *.bmp)",
                    "video": "Videos (*.mp4 *.mkv *.webm *.mov *.avi)",
                    "music": "Audio (*.mp3 *.wav *.ogg *.m4a *.flac)"}[kind]
            path, _ = QFileDialog.getOpenFileName(self, f"Add {kind}", str(Path.home()), filt)
            if not path: return
            name = Path(path).stem
        elif kind == "png":
            path = QFileDialog.getExistingDirectory(self, "PNGtuber model folder", str(Path.home()))
            if not path: return
            name = Path(path).name
        layer = {"kind": kind, "name": name, "path": path, "x": 480.0, "y": 270.0,
                 "w": 960.0, "h": 540.0, "opacity": 1.0, "visible": True,
                 "volume": 0.7 if kind == "music" else 1.0, "loop": True,
                 "text": "Text" if kind == "text" else ""}
        if kind == "image" and path:
            im = QImage(path)
            if not im.isNull():
                layer["w"] = min(CW, im.width()); layer["h"] = layer["w"] * im.height() / max(1, im.width())
                layer["x"] = (CW - layer["w"]) / 2; layer["y"] = (CH - layer["h"]) / 2
        if kind == "png": layer.update(x=1320.0, y=480.0, w=560.0, h=560.0)
        if kind == "chat": layer.update(x=40.0, y=640.0, w=560.0, h=400.0)
        self.scene()["layers"].insert(0, layer)
        self.rts[id(layer)] = LayerRT(layer); self.refresh_layers()
        self.layer_list.setCurrentRow(0); self.save()
    def scene_reordered(self, frm, to):
        scenes = self.state["scenes"]
        if 0 <= frm < len(scenes) and 0 <= to < len(scenes) and frm != to:
            active_scene = self.scene()
            scenes.insert(to, scenes.pop(frm))
            self.state["active"] = scenes.index(active_scene)
            self.refresh_all(); self.save()
    def layer_reordered(self, frm, to):
        layers = self.scene()["layers"]
        if 0 <= frm < len(layers) and 0 <= to < len(layers) and frm != to:
            layers.insert(to, layers.pop(frm))
            self.refresh_layers(); self.layer_list.setCurrentRow(to); self.save()
    def move_layer(self, d):
        i = self.layer_list.currentRow(); layers = self.scene()["layers"]; j = i + d
        if 0 <= i < len(layers) and 0 <= j < len(layers):
            layers[i], layers[j] = layers[j], layers[i]; self.refresh_layers()
            self.layer_list.setCurrentRow(j); self.save()
    def dup_layer(self):
        l = self.selected_layer()
        if not l: return
        c = json.loads(json.dumps(l)); c["name"] += " copy"; c["x"] += 40; c["y"] += 40
        self.scene()["layers"].insert(0, c); self.rts[id(c)] = LayerRT(c)
        self.refresh_layers(); self.save()
    def del_layer(self):
        l = self.selected_layer()
        if not l: return
        rt = self.rts.pop(id(l), None)
        if rt: rt.stop()
        self.scene()["layers"].remove(l); self.refresh_layers(); self.save()
    def fit_layer(self):
        l = self.selected_layer()
        if l: l.update(x=0.0, y=0.0, w=float(CW), h=float(CH)); self.refresh_props(); self.save()
    def edit_text(self):
        l = self.selected_layer()
        if not l or l["kind"] != "text": self.status("Select a Text layer first."); return
        t, ok = QInputDialog.getText(self, "Edit Text", "Text", text=l.get("text", ""))
        if ok: l["text"] = t; self.save()

    # ---------- mic / render ----------
    def start_mic(self):
        try:
            fmt = QAudioFormat(); fmt.setSampleRate(16000); fmt.setChannelCount(1)
            fmt.setSampleFormat(QAudioFormat.Int16)
            dev = QMediaDevices.defaultAudioInput()
            if dev.isNull(): return
            self.mic_src = QAudioSource(dev, fmt); self.mic_io = self.mic_src.start()
            self.mic_io.readyRead.connect(self._mic_read)
        except Exception:
            pass
    def _mic_read(self):
        try:
            data = bytes(self.mic_io.readAll())
            if len(data) >= 2:
                import array; a = array.array("h"); a.frombytes(data[:len(data) // 2 * 2])
                peak = max((abs(x) for x in a), default=0) / 32768.0
                self.mic_level = max(peak, self.mic_level * 0.7)
        except Exception: pass
    def render_frame(self, w, h):
        img = QImage(w, h, QImage.Format_ARGB32)
        img.fill(QColor(self.scene().get("bg", "#00b140")))
        p = QPainter(img); p.setRenderHint(QPainter.SmoothPixmapTransform)
        sx, sy = w / CW, h / CH
        now = time.time()
        if now > self.next_blink:
            self.blink_until = now + 0.22; self.next_blink = now + 3 + (now % 5)
        blink = now < self.blink_until; mouth = self.mic_level > 0.08
        for layer in reversed(self.scene()["layers"]):
            if not layer.get("visible", True) or layer["kind"] == "music": continue
            p.setOpacity(layer.get("opacity", 1.0))
            rect = QRectF(layer["x"] * sx, layer["y"] * sy, layer["w"] * sx, layer["h"] * sy)
            if layer["kind"] == "text":
                p.setPen(QColor("white")); p.setFont(QFont("Sans", max(12, int(64 * sy)), QFont.Bold))
                p.drawText(rect, Qt.AlignCenter | Qt.TextWordWrap, layer.get("text", ""))
            elif layer["kind"] == "chat":
                p.fillRect(rect, QColor(0, 0, 0, 140)); p.setPen(QColor("white"))
                p.setFont(QFont("Sans", max(10, int(30 * sy))))
                p.drawText(rect.adjusted(10, 8, -10, -8), Qt.AlignLeft | Qt.AlignBottom | Qt.TextWordWrap,
                           "\n".join(self.chat.lines[-12:]))
            elif layer["kind"] == "screen":
                if now - self.screen_t > 0.1:
                    self.screen_t = now
                    try:
                        scr = QGuiApplication.primaryScreen()
                        if scr: self.screen_img = scr.grabWindow(0).toImage()
                    except Exception: pass
                if self.screen_img and not self.screen_img.isNull():
                    p.drawImage(rect, self.screen_img)
                else:
                    p.fillRect(rect, QColor("#333")); p.setPen(QColor("white"))
                    p.drawText(rect, Qt.AlignCenter, "Screen capture\n(Desktop Mode / X11)")
            else:
                rt = self.rts.get(id(layer))
                im = rt.current(mouth, blink) if rt else None
                if im and not im.isNull(): p.drawImage(rect, im)
        p.end(); return img

    # ---------- output ----------
    def toggle_output(self, kind):
        if self.proc:
            self.stop_output(); return
        w, h = (int(x) for x in self.state["out"].split("x")); fps = self.state["fps"]
        cmd = [FFMPEG, "-y", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", f"{w}x{h}",
               "-r", str(fps), "-i", "-"]
        audio_inputs, filters, labels = [], [], []
        idx = 1
        if self.state.get("mic", True):
            cmd += ["-f", "alsa", "-i", "default"]; labels.append(f"[{idx}:a]"); idx += 1
        for l in self.scene()["layers"]:
            if l["kind"] == "music" and l.get("path") and Path(l["path"]).exists():
                cmd += ["-stream_loop", "-1", "-i", l["path"]]
                filters.append(f"[{idx}:a]volume={l.get('volume', 0.7):.2f}[m{idx}]")
                labels.append(f"[m{idx}]"); idx += 1
        if not labels:
            cmd += ["-f", "lavfi", "-i", "anullsrc=channel_layout=stereo:sample_rate=48000"]
            labels.append(f"[{idx}:a]"); idx += 1
        if len(labels) > 1:
            filters.append("".join(labels) + f"amix=inputs={len(labels)}:duration=longest:dropout_transition=0[aout]")
            amap = "[aout]"
        else:
            amap = labels[0].strip("[]")
        if filters: cmd += ["-filter_complex", ";".join(filters)]
        cmd += ["-map", "0:v", "-map", amap, "-c:v", "libx264", "-preset", "veryfast",
                "-b:v", f"{self.state['bitrate']}k", "-maxrate", f"{self.state['bitrate']}k",
                "-bufsize", f"{self.state['bitrate'] * 2}k", "-pix_fmt", "yuv420p",
                "-g", str(fps * 2), "-c:a", "aac", "-b:a", "160k", "-ar", "48000"]
        if kind == "record":
            d = Path(self.state["record_dir"]); d.mkdir(parents=True, exist_ok=True)
            base = d / time.strftime("Broadcaster-%Y%m%d-%H%M%S.mp4"); out = base; n = 1
            while out.exists(): out = d / f"{base.stem} {n:02d}.mp4"; n += 1
            cmd += [str(out)]; dest = str(out)
        else:
            url = self.state["rtmp_url"].strip().rstrip("/"); key = self.state["rtmp_key"].strip()
            if not url or not key:
                QMessageBox.warning(self, "Stream", "Set RTMP URL and stream key in Connection first."); return
            cmd += ["-f", "flv", f"{url}/{key}"]; dest = url + "/…"
        try:
            self.proc = subprocess.Popen(cmd, stdin=subprocess.PIPE,
                                         stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
        except Exception as e:
            QMessageBox.critical(self, "FFmpeg", str(e)); return
        self.out_kind = kind; self.out_start = time.time(); self.out_w, self.out_h = w, h
        self.err_tail = []
        threading.Thread(target=self._err_reader, daemon=True).start()
        self.btn_record.setText("■ Stop" if kind == "record" else "● Record")
        self.btn_stream.setText("■ Stop Stream" if kind == "stream" else "▶ Stream")
        self.status(f"{kind.title()} started → {dest}")
    def _err_reader(self):
        try:
            for line in self.proc.stderr:
                self.err_tail.append(line.decode("utf-8", "ignore").strip()); self.err_tail = self.err_tail[-8:]
        except Exception: pass
    def stop_output(self):
        if not self.proc: return
        try:
            self.proc.stdin.close(); self.proc.wait(timeout=8)
        except Exception:
            self.proc.kill()
        self.proc = None; self.out_kind = None
        self.btn_record.setText("● Record"); self.btn_stream.setText("▶ Stream")
        self.status("Output stopped.")
    def tick(self):
        self.mic_level *= 0.92
        self.canvas.update()
        if self.proc:
            if self.proc.poll() is not None:
                tail = " | ".join(self.err_tail[-3:])
                self.proc = None; self.out_kind = None
                self.btn_record.setText("● Record"); self.btn_stream.setText("▶ Stream")
                self.status(f"Output ended. {tail}")
                return
            img = self.render_frame(self.out_w, self.out_h).convertToFormat(QImage.Format_ARGB32)
            try:
                self.proc.stdin.write(bytes(img.constBits()[:img.sizeInBytes()]))
            except Exception:
                self.stop_output(); return
            el = int(time.time() - self.out_start)
            self.status(f"{self.out_kind.title()} {el // 60:02d}:{el % 60:02d}  mic {int(self.mic_level * 100)}%")

    # ---------- dialogs ----------
    def connection_dialog(self):
        d = QDialog(self); d.setWindowTitle("Connection"); form = QFormLayout(d)
        preset = QComboBox(); preset.addItems(["Twitch", "YouTube", "Custom RTMP"])
        url = QLineEdit(self.state["rtmp_url"]); key = QLineEdit(self.state["rtmp_key"])
        key.setEchoMode(QLineEdit.Password); chan = QLineEdit(self.state.get("twitch_channel", ""))
        def apply_preset(t):
            if t == "Twitch": url.setText("rtmp://live.twitch.tv/app")
            elif t == "YouTube": url.setText("rtmp://a.rtmp.youtube.com/live2")
        preset.currentTextChanged.connect(apply_preset)
        form.addRow("Service", preset); form.addRow("RTMP URL", url)
        form.addRow("Stream key", key); form.addRow("Twitch channel (chat)", chan)
        form.addRow(QLabel("Key is stored only in data/broadcaster.json on this device."))
        ok = QPushButton("Save"); ok.clicked.connect(d.accept); form.addRow(ok)
        if d.exec():
            self.state["rtmp_url"] = url.text().strip(); self.state["rtmp_key"] = key.text().strip()
            self.state["twitch_channel"] = chan.text().strip(); self.save()
            if self.state["twitch_channel"]: self.chat.connect_twitch(self.state["twitch_channel"])
    def settings_dialog(self):
        d = QDialog(self); d.setWindowTitle("Settings"); form = QFormLayout(d)
        out = QComboBox(); out.addItems(["1280x720", "1920x1080", "854x480"])
        out.setCurrentText(self.state["out"])
        fps = QComboBox(); fps.addItems(["30", "60"]); fps.setCurrentText(str(self.state["fps"]))
        br = QSpinBox(); br.setRange(800, 20000); br.setValue(self.state["bitrate"]); br.setSuffix(" kbps")
        mic = QCheckBox("Microphone (ALSA default)"); mic.setChecked(self.state.get("mic", True))
        rec = QLineEdit(self.state["record_dir"])
        form.addRow("Output", out); form.addRow("FPS", fps); form.addRow("Bitrate", br)
        form.addRow(mic); form.addRow("Record folder", rec)
        ok = QPushButton("Save"); ok.clicked.connect(d.accept); form.addRow(ok)
        if d.exec():
            self.state.update(out=out.currentText(), fps=int(fps.currentText()),
                              bitrate=br.value(), mic=mic.isChecked(), record_dir=rec.text().strip())
            self.save()
    def closeEvent(self, e):
        self.stop_output(); self.chat.stop(); self.save(); super().closeEvent(e)

def selftest():
    app = QApplication(sys.argv); app.setStyleSheet(STYLE)
    m = Main(); m.state["mic"] = False; m.state["out"] = "640x360"
    m.scene()["layers"] = [{"kind": "text", "name": "T", "path": "", "x": 460, "y": 440,
                            "w": 1000, "h": 200, "opacity": 1, "visible": True,
                            "volume": 1, "loop": True, "text": "Orange Cat Broadcaster Linux"}]
    m.rebuild_rts(); m.refresh_layers()
    img = m.render_frame(640, 360); img.save("/tmp/broadcaster-linux-frame.png")
    m.toggle_output("record")
    for _ in range(45):
        app.processEvents(); m.tick(); time.sleep(0.033)
    m.stop_output()
    files = sorted(Path(m.state["record_dir"]).glob("Broadcaster-*.mp4"))
    print("SELFTEST frame ok, err:", getattr(m,"err_tail",[]), "recordings:", [str(f) for f in files[-1:]])
    return 0 if files and files[-1].stat().st_size > 10000 else 1

if __name__ == "__main__":
    if "--selftest" in sys.argv: sys.exit(selftest())
    app = QApplication(sys.argv); app.setStyleSheet(STYLE)
    if (ROOT / "icon.png").exists(): app.setWindowIcon(QIcon(str(ROOT / "icon.png")))
    m = Main(); m.show(); sys.exit(app.exec())
