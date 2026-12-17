# Orange Cat Broadcaster Test — feedback queue

Fork of Orange Cat Broadcaster 0.27Stable created 2026-12-18 at
Cat's request ("create the same app but another fork. Label it as
a test version"). **Stay Test until Cat says main** — all
Broadcaster builds go here; the stable line
(~/workspace/orange-cat-broadcaster/, 0.27Stable) is frozen until
Cat says otherwise.

- Package: com.orangecat.broadcaster.test (installs side-by-side
  with stable; own prefs/accounts/scenes, fresh start)
- Label: Orange Cat Broadcaster Test; launcher icon = Cat's
  Broadcaster icon + green dot top-right (was purple until 0.29Test)
- Versioning continues from fork point: 0.27Test vc27, next
  0.28Test vc28, etc. Same Orange Cat cert 2ec705bb...
- Own external folders: DCIM/Orange Cat Broadcaster Test/...
  (PNGtuber models, Recordings, Screenshots, transitions),
  Music/Orange Cat Broadcaster Test/Restored Assets.
  Shared with stable/PNG Camera: Documents/Orange Cat Back Ups
  (backup format unchanged, cross-import both ways) and
  DCIM/Orange Cat PNGtuber (PNG Camera models).
- OAuth scheme com.orangecat.broadcaster.test. Reversed-client-ID
  YouTube intent filter removed (that Android OAuth client is
  bound to the stable package) — YouTube login in Test likely
  needs its own OAuth client; Twitch/custom RTMP unaffected in
  principle, accounts must be logged in fresh in Test.
- Delivery: APK here only unless Cat says Drive/repo.

## 0.27Test (2026-12-18)
- Identical code to 0.27Stable apart from package/label/icon/
  folders/scheme above. 250,366 bytes, sha256 bcbd84d7...
- Not device-verified: side-by-side install, fresh-start state,
  bubble/overlay permission is per-app (grant again for Test),
  model import from PNG Camera folder, backup cross-import.

## 0.28Test (2026-12-18)
Cat: (1) double audio with full-screen capture; (2) hotkeys in
model data, triggered from hotkey bubble. Plus green dot icon corner.
- Audio routing: live Screen Capture layer in current scene
  (Background + projection) => screen-capture audio is sole
  non-mic source (capture config now includes own app; decoded
  scene music/video + web capture OFF in mix). No screen layer /
  Active / target change in flight / projection stopped => scene
  assets audio only, internal capture does not run. Re-routed on
  scene switch, Record target change, capture start/stop; stale
  ring audio cleared on switch. Status line shows "Screen audio
  ... (scene audio off)".
- Model hotkeys: hotkeys.txt (name<TAB>emote, PNG Camera format)
  in model folder; add/rename/set-emote/delete in Model Editor
  Hotkeys section and scene Properties > Hotkeys (both write model
  data immediately/on save, same-name PNG Camera model synced).
  Pre-0.28 per-layer scene hotkeys seed the model once. Duplicate/
  import/backup/model-export carry hotkeys.txt; delete removes it.
  Bubble Hotkeys tab lists current scene PNG models' hotkeys
  (deduped by model), tap triggers all instances of that model,
  long-press holds (Timer mode); Click mode tap toggles; Main
  hotkey returns to Main; hotkey overrides auto-switch/Silent.
  Hotkey Mode/seconds remain per layer.
- Launcher icon: green dot with white ring, top-right corner
  (purple Test icon otherwise).
- 254,462 bytes, vc28/0.28Test, package
  com.orangecat.broadcaster.test, cert 2ec705bb..., sha256
  0016c387... APK only, no Drive/repo.
- Not device-verified: single (not double) audio with screen
  capture + scene music/video; routing flips on scene switch to/
  from a screen-layer scene and on Record target change; scene
  audio level via capture (player volume/mute); hotkey add in
  editor/properties persists across scenes/instances, bubble
  trigger/hold/toggle, green dot visible on launcher.

## 0.29Test (2026-12-18)
Cat: build all apps with new icons + ghost drag; correction:
"Stable apps stable next icon only" — normal Broadcaster got
0.28Stable icon-only (no ghost drag), Test (not stable) gets
icon + ghost drag.
- New icon: Cat's Orange Cat Broadcaster icon with green dot
  top-right (same base icon as normal/Linux now, no longer
  purple), all densities mdpi–xxxhdpi; source at icon.png,
  build.sh regenerates densities from it.
- Ghost drag (Google-Drive-style): lifted semi-transparent copy
  of the row follows the finger (orange outline, shadow, slight
  scale-up, haptic on lift), original row stays as a faint
  placeholder, other rows shift with animation to open the drop
  slot, edge auto-scroll in long lists, drop commits, cancel
  reverts. Drag by the ≡ handle or long-press the row label.
  Applied to: Scene Setup scene list, scene-editor layers list
  (replaces the old invisible long-press swap; music still
  normalised to bottom on drop, Undo pushed on lift), and
  Stream/Record prep Active scenes list. ↑↓ arrows / layer
  menu Move up/down kept working. Bubble Scenes tab is tap-to-
  switch only (not drag-sortable) and model/emote lists are not
  sortable, so ghost drag does not apply there.
- Everything from 0.28Test kept (screen-audio routing, model
  hotkeys). 361,281 bytes, vc29/0.29Test, package
  com.orangecat.broadcaster.test, cert 2ec705bb..., sha256
  8341de59... APK only, no Drive/repo (coordinator handles).
- Verified: builds, badging vc29/0.29Test + label, cert matches
  0.28Test, launcher icons all densities pixel-match the source
  icon at 192px, GhostDrag/hotkeys.txt/Screen-audio strings in
  dex; normal 0.28Stable dex has no GhostDrag.
- Not device-verified: ghost drag feel/placeholder/shift on
  Cat's tablet (scene list, layers, active scenes), long-press
  vs tap/double-tap conflicts (scene select, layer select/
  transform double-tap, active-scene double-tap switch), edge
  auto-scroll, music-layer drop normalisation, new icon +
  green dot on launcher.
