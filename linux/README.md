# Orange Cat Broadcaster 0.02 — Linux / Steam Deck Portable

No installer, nothing written to the SteamOS system. Extract the whole
folder anywhere in your home folder and run **Orange-Cat-Broadcaster**
(or `bash run.sh`).

## Steam Deck
- **Desktop Mode:** extract in Dolphin, double-click `Orange-Cat-Broadcaster`.
  If it opens as text, right-click → Properties → Permissions → tick
  "Is executable", or run `bash run.sh` in Konsole from the folder.
- **Game Mode:** Desktop Mode → Steam → Games → Add a Non-Steam Game →
  Browse → pick `Orange-Cat-Broadcaster`. It then launches from your
  library at 1280×800. Use the trackpads as mouse; a keyboard helps for
  stream keys/chat channel names.
- Screen capture layer works in Desktop Mode (X11). In Game Mode the
  compositor blocks window grabbing, so use webcam/video/PNG layers there.

## What's in 0.02
- Scenes (add/duplicate/delete/rename, background colour), layers:
  Image, Video, Music, PNGtuber Model (folder of state PNGs, mic mouth +
  blink), Webcam, Screen, Text, Chat Box. Drag on canvas, mouse-wheel
  scales, opacity/volume/loop/visible, Fit to Screen. Scene and layer
  lists reorder by drag (lifted ghost row, others shift; Esc cancels)
  or the ↑/↓ buttons. New app icon (icon.png, also the window icon).
- Record MP4 (never overwrites) to `~/Videos/Orange Cat Broadcaster`.
- Stream RTMP: Twitch / YouTube / Custom URL + stream key in
  **Connection**. Key is stored only in `data/broadcaster.json` locally.
- Twitch chat read (channel name in Connection) + Chat Box layer.
  Sending chat / YouTube chat / OAuth login are not in this Linux build yet.
- Settings: 720p default (Deck-friendly), 1080p/480p, 30/60 fps,
  bitrate, microphone on/off, record folder.
- Mic is captured via ALSA `default` (PipeWire on Steam Deck). If a
  stream/record ends instantly, turn Microphone off in Settings and retry.

Data (scenes, settings) lives in `data/` beside the app — portable.

Bundled: PySide6 6.8.1 (Qt, LGPL), static FFmpeg 7.0.2 (GPLv3, see
`ffmpeg/GPLv3.txt`). Needs system `python3` (included in SteamOS).
