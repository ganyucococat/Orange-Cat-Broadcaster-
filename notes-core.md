# OBS Studio — Core Concepts, Scenes, Sources, Overlays, Transitions, Filters, Beginner Setup

Research slice for Cat, 2026-12-14. Method: 6 YouTube tutorials downloaded at ≤480p
(854×480) with auto-subs into `tutorials-core/`, studied via cleaned transcripts
(`<video-id>.transcript.txt` beside each MP4), cross-checked against official
OBS sources. ⚠️ = outdated, wrong, or version-sensitive claim. "Unverified" =
not confirmed in an official source during this pass.

## 1. What OBS is

- **OBS Studio** (Open Broadcaster Software) is free, open-source software for
  capturing, compositing, encoding, recording and live-streaming video.
  Official site: "Free and open source software for video recording and live
  streaming… on Windows, Mac or Linux" — https://obsproject.com
- **Licence:** GNU GPL v2 or any later version (GPL-2.0-or-later). No paid tier,
  no watermark, no account. If a site asks you to pay for OBS itself, it's not
  the official one (Justin Brown tutorial stresses this; official FAQ summary
  in secondary sources agrees). Commercial use (monetised channel, paid course)
  is allowed; GPL conditions bite on redistributing the software/code, not on
  using it. Repo: https://github.com/obsproject/obs-studio
- **Developer/community:** The OBS Project — created/maintained by Lain
  (Lain Bailey) with volunteer + sponsored contributors; funded by sponsors,
  Patreon/Open Collective/PayPal. Support via forums + community chat/Discord;
  docs at https://github.com/obsproject/obs-studio/wiki and the Knowledge Base
  at https://obsproject.com/kb/sources-guide (etc.). Plugin/script ecosystem
  (native plugins, Lua/Python scripts, obs-websocket built in since v28) is a
  major part of its power — and of breakage after updates.
- **Platforms:** Windows, macOS (separate Intel x86_64 and Apple Silicon arm64
  builds), Linux (Flathub Flatpak `com.obsproject.Studio`, Ubuntu PPA).
  Secondary sources put current minimums at Windows 10/11 64-bit and
  macOS 13.0+ (macOS 12 stuck on 32.1.2 — GitHub release notes confirm the
  macOS 12 drop). *Exact minimums unverified against the official system-
  requirements page in this pass.*
- **Current version (verified 2026-12-14): 33.0.3** — shown as "Latest Release"
  on https://obsproject.com and as the latest stable hotfix on
  https://github.com/obsproject/obs-studio/releases
  - ⚠️ Date discrepancy: homepage says "33.0.3 – October 29th", but 29 Oct 2026
    was 33.0.1 per GitHub/secondary trackers; trackers date 33.0.3 to
    22 Nov 2026. Version number is verified; release date is not.
  - 33.0.0 (late Oct 2026) headline changes relevant here: CEF (browser-source
    Chromium) updated 127→150 (July 2024 → Sept 2026 build — expect browser
    sources/widgets to behave slightly differently), complete plugin-loading
    overhaul (legacy plugin locations keep working until 34.0), improved source
    snapping in preview. 33.0.2 had a startup crash on some older CPUs, fixed
    in 33.0.3.
  - Pre-release: 33.1.0-beta1 (early Dec 2026) adds VST3 filter support and
    ASIO devices on Windows — beta, not for production.
  - Recent UI changes that make older tutorials look different: 32.1 redesigned
    the Audio Mixer; **32.2 replaced the old source-type drop-down with an
    "Add Source" dialog** (secondary source, consistent with Justin Brown's
    2026 walkthrough showing a picker). ⚠️ Any tutorial showing a plain
    drop-down list of source types is pre-32.2.

## 2. Core mental model

OBS is a **real-time compositor + switcher + encoder**, not an editor. You
build layouts, switch between them live, and the single Program output is
recorded and/or streamed (and/or sent to Virtual Camera).

- **Scene** = a saved layout (a stack of sources). Unlimited scenes; switch
  instantly or with a transition. Typical set: Starting Soon, Main/Gameplay,
  Just Chatting, BRB/Intermission, Ending.
- **Source** = one element inside a scene (camera, game, image, browser page…).
  Sources are **layers**: higher in the Sources list = drawn on top. A webcam
  "disappearing" is usually just a fullscreen capture sitting above it.
  Eye icon = show/hide; lock icon = prevent accidental moves (Hammer Dance and
  Stephen Ellis both hammer on locking finished sources).
- **Scene Collection** = a whole set of scenes + sources (+ global audio
  devices from Settings → Audio). One per show/channel/look.
- **Profile** = output-side settings: stream destination/account, Video
  settings (incl. canvas), Output/encoder settings. **Profiles do NOT store
  scenes; Scene Collections do NOT store output settings.** They are switched
  independently (Profile menu / Scene Collection menu) and both can be
  exported/imported for backup — but a collection only stores *paths* to
  image/media files, not the files themselves, so back up the asset folder too
  and keep paths stable. (KB via secondary summary:
  https://forgepc.co.uk/versus/obs-profiles-vs-scene-collections)
  - ⚠️ Justin Brown's 2026 tutorial says a new profile gives "empty scenes" —
    that's wrong; that's a new Scene Collection. Don't learn that bit from him.
  - ⚠️ Switching Scene Collection mid-stream/recording is disruptive
    (secondary sources say it stops outputs) — treat collections as
    between-shows switches, not live switches. *Exact stop-behaviour
    unverified officially.*
- **Canvas vs Output resolution** (Settings → Video):
  - **Base (Canvas) Resolution** = your design space; where sources are
    positioned/sized. Usually 1920×1080 (match monitor/game or overlay pack).
    Portrait = type 1080×1920. Changing canvas later means re-aligning/
    re-sizing sources.
  - **Output (Scaled) Resolution** = what is actually encoded/recorded/streamed
    (e.g. design at 1080p, output 720p). Changing output does not disturb layout.
  - Beginners: keep canvas = output = 1920×1080 unless hardware/bandwidth says
    otherwise. Justin Brown demos a 4K canvas — fine on his Mac, but ⚠️ a 4K
    canvas costs real GPU/compositing load; don't copy it by default.
  - **FPS** (Common FPS Values): 30 for talking/teaching/webcam, 60 for fast
    games; match camera where possible (24/25/29.97/30/50/60 offered).
    60 fps roughly doubles compositing/encoding load vs 30.
- **Docks/UI:** Scenes, Sources, Audio Mixer, Scene Transitions, Controls are
  movable/removable docks (View → Docks; View → Reset UI if you break it).
  Custom Browser Docks can embed e.g. Twitch chat/activity feed inside OBS
  (Stream Scheme) — that's a dock, not a source; viewers don't see it.
- **Names are global:** scenes and sources share one namespace in a collection
  (a source called "Game" blocks a scene called "Game") — official wiki.
  Name things descriptively ("Webcam – Logitech", "Alerts – StreamElements").

## 3. Source types (built-in)

From the official Sources Guide (https://obsproject.com/kb/sources-guide) +
Hammer Dance's walkthrough of the full list. Availability varies by OS.

| Source | What it does | Notes / gotchas |
|---|---|---|
| **Display Capture** | Whole monitor | Simplest, captures everything incl. notifications/private messages — privacy risk. Windows/Linux; on macOS 13+ use macOS Screen Capture instead |
| **Window Capture** | One application window | Safer than display for demos. Windows/Linux; macOS 13+ → macOS Screen Capture. Capture Method (Windows 10 / BitBlt) matters when black |
| **Game Capture** | Hooks a DirectX/OpenGL game | Windows only; usually most efficient for games. Modes: any fullscreen app / specific window. Some games block it or need admin (see §9) |
| **macOS Screen Capture** | Display, window, or application (+ desktop audio) | macOS 13+. Needs Screen Recording permission (OBS → Review App Permissions) |
| **Video Capture Device** | Webcam, capture card (Cam Link etc.), camera | Set resolution/FPS to match canvas/camera. ⚠️ Creating a *second* copy of the same device causes "in use"/black — reuse with **Add Existing** instead |
| **Browser Source** | Renders a URL/local HTML page inside the scene (CEF/Chromium) | The overlay/alert/chat workhorse (§6). Default viewport 800×600 — almost always change it. Default Custom CSS makes background transparent; leave it. Not your desktop browser: no tabs/extensions/login session |
| **Media Source** | Audio/video file (MP4, MOV, WebM, MKV…) | Loop, Restart when active, Close file when inactive, playback speed, hardware decoding options. Animated overlays live here; **Loop off = plays once and freezes/vanishes** (the #1 overlay mistake in both overlay tutorials) |
| **Image** | Static image (PNG with alpha = transparent overlay/frame) | Cheapest possible layer |
| **Image Slide Show** | Rotating images | |
| **Text** | Customisable text, incl. reading from a text file | ⚠️ Windows shows "Text (GDI+)"; macOS/Linux use a different text source — tutorial names won't match across OSes. Pair with Scroll filter for tickers |
| **Color Source** | Solid colour block | Backgrounds, mattes, fake green screen |
| **Audio Input Capture** | Mic/interface input device | Per-scene alternative to global mic in Settings → Audio |
| **Audio Output Capture** | Speakers/headphones/desktop audio device | |
| **Application Audio Capture** | Audio from one app only (Discord, Spotify…) | Windows. ⚠️ Hammer Dance (Jan 2023) calls it "beta" — that label is outdated; it's a normal source now |
| **Scene** (nested scene) | Another whole scene as a source | See below |
| **Group** | Container bundling sources in one scene | See below |
| **VLC Video Source** | Playlist via VLC | Only appears if VLC is installed (KB) |

Anything else (NDI, StreamFX effects, Move, etc.) is a **plugin**, not built-in.

### Reuse: Add Existing, nested scenes, groups

- **Add Existing / Paste (Reference):** the same source (same device/settings/
  filters) placed in several scenes; position/size/crop are per-scene, but
  changing Properties/Filters changes it everywhere. This is how one webcam
  lives in Gameplay + Just Chatting at different sizes. Paste (Duplicate)
  makes an independent copy where the type allows it.
- **Nested scene (Scene-as-source):** build a reusable block once (webcam +
  frame + name label, or a whole overlay package) as its own scene, then add
  that scene as a source in every layout. Edit the block once, updates
  everywhere. Also the classic trick for "same webcam, different filters in
  different scenes": nest the camera in a wrapper scene and filter the wrapper.
  Avoid circular nesting (A contains B contains A) — OBS will refuse/error.
- **Group:** select sources → right-click → Group Selected Items (or add an
  empty Group and drag sources in). Move/resize/show-hide/filter them as one,
  *within that scene only*. Group = organisation in one layout; nested scene =
  reuse across layouts. (Stream Scheme's "hit the plus and add a group source,
  drag sources in" works; select-then-group is the other route.)
- **Duplicating a scene** keeps references to its sources (shared settings),
  it doesn't clone devices.

## 4. Transforms, cropping, positioning

- Select source → red bounding box: drag to move, handles to resize (aspect
  locked by default; hold **Shift** for free/stretch transform — Hammer Dance).
- **Crop:** hold **Alt** (Option on Mac) and drag a handle — edges turn green.
  The standard way to square-crop a webcam into its frame (Stream Scheme).
  Crop is per-scene-item, non-destructive.
- **Edit Transform** (Ctrl/Cmd+E, or right-click → Transform): exact position,
  size, rotation, crop numbers. Other Transform menu items: Fit to Screen
  (Ctrl/Cmd+F), Stretch to Screen (Ctrl/Cmd+S), Center to Screen (Ctrl/Cmd+D),
  Reset (Ctrl/Cmd+R), flip/rotate.
- **Snapping:** sources snap to canvas edges/centres and each other; hold
  Ctrl/Cmd to disable. 33.0 improved snapping (visual indicator, axis-wide,
  ignores hidden sources).
- **Lock** finished sources; **hide** with the eye instead of deleting.
  ⚠️ Hidden ≠ free: a hidden source may still be rendering/decoding depending
  on type/settings (browser/media "shutdown/close when not visible" options
  control this) — secondary-source claim, directionally right, verify per source.
- Arrow keys nudge a selected source for pixel alignment (Stephen Ellis).
- Prefer resizing/cropping in the overlay editor (StreamElements) over scaling
  a browser source up in OBS — scaling up loses quality (Stream Scheme).

## 5. Filters

Right-click source/scene → **Filters**. Two stacks: **Effect Filters** (picture)
and **Audio/Video Filters** (sound + delay). Filters apply to a source, a group,
a whole scene, or an audio device (gear icon in mixer). Eye icon toggles each
filter. **Order matters** — they process top-to-bottom (e.g. Chroma Key before
Colour Correction, or the correction shifts the green you're keying).
Official list: https://obsproject.com/kb/Filters-Guide

**Effect filters (built-in):**
- **Chroma Key** — removes green/blue/custom-colour screen. Key Color Type,
  Similarity, Smoothness, Key Color Spill Reduction (Kevin Stratvert: even
  lighting matters more than sliders; raise spill reduction to kill green halo
  in hair; green/blue chosen because skin has little of either; don't wear the
  key colour). Defaults approx. Similarity 400 / Smoothness 80 / Spill 100
  (secondary, OBS 33). Background source must sit *below* camera in the list.
- **Color Key** — removes one exact colour; better for graphics/window captures
  than camera green screens.
- **Luma Key** — removal based on lightness (black/white backgrounds).
- **Color Correction** — gamma, contrast, brightness, saturation, hue, opacity,
  tint. Also the standard way to fade a source (opacity).
- **Apply LUT** — colour grade from .png/.cube LUT file.
- **Crop/Pad** — numeric crop (or pad with negative values); use when the same
  crop should apply in every scene (vs Alt-drag crop which is per-scene-item).
- **Image Mask/Blend** — mask/blend using another image's alpha/colour
  (e.g. circular webcam mask).
- **Scaling/Aspect Ratio** — force source to a size/aspect with a scaling filter.
- **Scroll** — endless horizontal/vertical scroll; tickers/marquee text,
  repeating backgrounds. Limit width/height to keep it in a band
  (Michael Feyrer demos a scrolling donation-names text source).
- **Sharpen** — mild sharpening; easy to overdo.
- **Render Delay** — delay video for A/V sync.
- Newer additions mentioned in secondary sources (HDR Tone Mapping, SDR/HDR
  conversion) — *unverified against the KB list in this pass; check the
  Filters dialog on 33.0.3.*

**Audio filters (built-in):** Gain, Noise Suppression, Noise Gate, Compressor,
Expander, Limiter, Invert Polarity, VST 2.x Plug-in (⚠️ VST3 only arrives in
33.1 beta), plus Video Delay (async) for cameras/capture cards/media — not
available on Display/Window/Game Capture. NVIDIA RTX audio/video effects
(noise/background removal) appear only on supported NVIDIA hardware/Windows.
(Audio depth is another slice's territory; listed here for completeness.)

**Show/Hide Transitions** (right-click source): animate a source in/out
(fade/slide etc.) when toggled — the built-in way to pop a webcam/alert box
without switching scenes.

## 6. Transitions & Studio Mode

**Scene Transitions dock:** pick the active transition + duration; **+** adds
more. Built-in types:
- **Cut** — instant. **Fade** — crossfade. **Fade to Color** — via a colour
  (classic fade-to-black).
- **Swipe / Slide** — new scene pushes/slides in from a direction.
- **Luma Wipe** — reveal driven by a greyscale mask image.
- **Stinger** — your own short video (usually transparent WebM, 1–3 s) plays
  over a cut: animation covers screen → at the **Transition Point** (set in
  ms or frames) OBS swaps scenes underneath → animation reveals new scene.
  Also: Track Matte mode (since 27.0; matte beside/below/separate file),
  audio fade style/monitoring. Stream Scheme: WebM file, point set to frame 30
  for his animation. Stephen Ellis: 2000 ms for his. ⚠️ Those numbers are
  per-file, not defaults — set the point where *your* file fully covers screen,
  test between two very different scenes, watch for a flash of the old scene.
- **Transition Override** (right-click a scene): a different transition whenever
  you switch *to that scene* (stinger into Gameplay, cut back to Chatting).
- ⚠️ **"Transition Matrix/Table" is a plugin** (Exeldro's Transition Table,
  formerly Transition Matrix), not built-in — it maps transition by
  from-scene × to-scene pair. Stream Scheme recommends it over overrides for
  complex setups. Some 2026 web guides wrongly claim it's built in now;
  *unverified — assume plugin until seen in a stock 33.0.3 install.*
  Likewise **Move** (animated source movement between scenes, seen in Michael
  Feyrer's quick transitions) is a plugin, not built-in.
- **Quick Transitions** (Studio Mode): buttons for several preconfigured
  transitions/durations (same Fade at 300 ms and 1000 ms, swipe-left vs
  swipe-right, stingers) so you choose per switch.

**Studio Mode** (Controls → Studio Mode): splits preview into **Preview**
(left, what you're preparing — viewers/recording don't see it) and **Program**
(right, live output). Click a scene to load it in Preview, edit sources there,
hit **Transition** (or a Quick Transition/hotkey) to push it live; the old
Program scene drops into Preview. Viewers can't tell Studio Mode is on.
Uses: queue the next scene, fix a layout mid-stream, add a text/image live
(Michael Feyrer: donation scroll, "Happy Birthday Frank" graphic), check a
media source before airing it. Justin Brown's take is also fair: beginners
recording solo may prefer normal mode (click scene = it happens) until the
safety net is needed. Note: editing a *shared* source (Add Existing) in
Preview still changes it in Program if it's the same source — Studio Mode
protects scene choice/layout edits, not shared-source property changes.
*(That caveat is standard OBS behaviour; flagged as reasoning, not a quote.)*

**Multiview** (View → Multiview): grid of up to 8 scenes, click to cue/
transition — official feature list; handy with Studio Mode.

**Hotkeys** (Settings → Hotkeys): assign keys to switch to a scene, trigger
transition, start/stop stream/record/replay buffer, mute, push-to-talk/mute,
show/hide sources, Game Capture "capture foreground window", etc. Official
site: "hotkeys for nearly every sort of action". Set scene-switch + transition
+ mute at minimum before going live; avoid keys your game/app also uses.


## 7. Overlays, technically

An "overlay" is not an OBS feature — it's just sources layered over your
capture. Three delivery mechanisms, in rising cost/complexity:

1. **Static image (PNG with alpha)** → **Image source**. Webcam frames, bars,
   borders, "Starting Soon" art. Transparency is in the file; OBS composites it.
   Near-zero ongoing cost. Design at canvas size (1920×1080) — a 720p PNG on a
   1080p canvas looks blurry; a 4K PNG scaled down wastes memory.
2. **Animated file (transparent WebM / alpha MOV)** → **Media Source**, Loop ON.
   Animated frames, screens, support bars. MP4/H.264 has **no alpha** — a
   "transparent MP4" pack is using an alpha codec (QuickTime Animation/ProRes
   4444) or a track matte; WebM VP8/VP9 alpha is the dependable route.
   Keep loops short, one combined WebM beats several small ones, leave hardware
   decoding on. Static pack = less resources than animated (Stephen Ellis) —
   relevant on single-PC/older machines.
3. **Live web page** → **Browser Source**. Alerts, chat box, labels (latest
   follower/sub), goal bars, event lists — anything with live data. The service
   (StreamElements, Streamlabs, Twitch's own alerts) hosts a page; you paste
   its private widget/overlay URL into a Browser source. OBS's default Custom
   CSS makes the page background transparent.
   - **StreamElements model:** one overlay (at canvas resolution) can hold many
     widgets (AlertBox, labels, chat); one URL per overlay. Editor:
     My Overlays → New overlay → + → Alerts → AlertBox → configure → Save →
     Copy URL (link icon / ⋯ menu). Docs:
     https://docs.streamelements.com/selive/guides/overlays-and-alerts
   - **Streamlabs model:** one widget URL per widget (Alert Box page → Widget URL).
   - **Twitch alerts model:** Twitch dashboard → Alerts → create Alert Box →
     copy Browser Source URL (Stream Scheme's route for Twitch; StreamElements
     for YouTube labels/chat).
   - Separate overlays per purpose/scene when sizes differ (Stream Scheme keeps
     support bars and chat as separate StreamElements overlays; a small chat
     under the camera in Gameplay vs a large chat in Just Chatting = two
     different browser sources). Reuse the *same* alert source in every scene
     (Add Existing / copy-paste) or alerts only fire in one scene.
   - **Sizing:** set Browser source Width/Height to the overlay's designed size
     (usually 1920×1080), *not* the 800×600 default, then position/scale in the
     scene. Mismatched size = tiny/huge/cropped alerts.
   - **Alert audio:** browser-source sound goes to the mixer; check Advanced
     Audio Properties → Audio Monitoring (Monitor and Output if you want to
     hear alerts yourself *and* send them out) — and beware monitoring +
     desktop-audio capture doubling the sound (Stream Scheme's mixer section).
   - **Test** with the service's Emulate/Test alert buttons while OBS is open.

**Layering order (top of Sources list = front), typical Main scene:**
Alerts (Browser) → Chat/labels (Browser) → Overlay frame/bars (PNG/WebM) →
Webcam → Game/Display Capture (bottom). Frame must be above camera; alerts
above everything. Deliberate exception: chat *below* camera so it scrolls
under the cam (Stream Scheme).

**Positioning/scaling:** Fit to Screen (Ctrl+F) for full-canvas overlays,
Alt-drag crop for frames, Edit Transform for exact numbers, lock when done,
group camera+frame so they move together. Keep all overlay assets in one
stable folder (Stephen Ellis's "stream assets" folder) — OBS references files
by path; moving/renaming breaks scenes (Scene Collection → Check for Missing
Files to relink).

**Performance:** PNG ≈ free; looping alpha WebM = low–medium (decode);
each Browser source = a Chromium page, medium and additive — consolidate
widgets into one overlay where the service allows, prefer images for static
decoration, cap browser FPS (custom frame rate 30 is plenty for most widgets),
consider "Shutdown source when not visible" for heavy widgets in off-scenes
(⚠️ but that can delay/break alerts if applied to the alert source itself —
secondary guides disagree; test), and enable Browser Source hardware
acceleration (Settings → Advanced → Sources) if widgets render black/empty,
then restart OBS. Vendor %-of-CPU figures circulating in overlay-shop blogs
are marketing estimates — *unverified*; judge by OBS Stats (dropped/rendering
lag frames) on your own machine. 33.0's CEF jump (127→150) should change
browser-source performance/compatibility — *direction unverified, retest
widgets after upgrading.*

**Template packs:** OBS has no one-click "install overlay pack" for plain
file packs — you create the scenes and add each PNG/WebM/browser URL by hand
(Stream Scheme and Stephen Ellis both build Starting/Gameplay/Intermission/
BRB/Ending manually). Some packs ship a Scene Collection JSON to import;
file paths in it will still need relinking to your asset folder.

## 8. Beginner workflows

### 8a. First setup (recording or streaming)
1. Download only from https://obsproject.com (pick Windows/macOS Intel/macOS
   Apple Silicon/Linux). It's free — a paywall means the wrong site.
2. First launch offers the **Auto-Configuration Wizard** (Tools menu to rerun):
   streaming vs recording vs virtual camera, resolution/FPS, hardware + upload
   test. Run it for sane defaults, or cancel and set manually (Justin Brown
   cancels; the wizard is the safer default for a true beginner).
3. Settings → Video: Canvas 1920×1080, Output 1920×1080 (or 1280×720 to save
   bandwidth/CPU), FPS 30 (60 for fast games).
4. Settings → Output: leave **Simple** mode. Streaming: bitrate per platform/
   upload; encoder = hardware if offered (NVENC/QuickSync/AMD/Apple) else x264.
   Recording: path, quality "Indistinguishable" (or High), format **Hybrid MP4**
   (crash-safe like MKV, compatible like MP4 — Justin Brown; ⚠️ older tutorials
   saying plain MP4/MKV predate Hybrid MP4 becoming the sensible default),
   hardware encoder if available.
5. Settings → Audio: pick your actual microphone by name (not "Default" —
   it may grab the webcam mic; Stream Scheme), Desktop Audio = Default (or
   Disabled if you never want computer sound). Check mixer meters: voice
   peaking in yellow, touching red only occasionally.
6. Build scenes: rename Scene → e.g. "Camera"; + scenes for Screen Share /
   Gameplay, Starting Soon, BRB, Ending.
7. Add sources per scene with **+** in Sources: Video Capture Device (webcam),
   Game/Window/Display Capture (content; content at the *bottom* of the list,
   camera above it), resize/crop/lock. Reuse the camera in other scenes via
   Add Existing; duplicate a scene to make a variant (Screen Share + Cam).
8. Set a transition (Fade 300 ms is a calm default) and hotkeys for scene
   switching, mute, start/stop recording.
9. **Test record 10–30 s**, play it back, check picture, levels, sync — before
   the real thing (Justin Brown's closing tip; official wiki: "Test, test, test!").

### 8b. Adding an overlay + alerts
1. Decide static (PNG) vs animated (WebM) vs live widgets (Browser) — §7.
   Put files in a permanent assets folder first.
2. File overlay: select scene → Sources + → Image (static) or Media Source
   (animated, **Loop ON**) → browse → Fit to Screen / position → drag above
   camera/capture in the list → lock. Repeat per scene or nest it (§3).
3. Alerts/labels/chat: build in StreamElements (My Overlays → New, 1920×1080,
   add AlertBox/labels/chat, Save) or Streamlabs/Twitch alerts → copy the
   overlay/widget URL (not the editor URL).
4. In OBS: Sources + → Browser → name it ("Alerts") → paste URL → Width 1920,
   Height 1080 → OK → drag to **top** of Sources list. Add the same source
   (Add Existing) to every scene where alerts should appear.
5. Fire a test/emulate alert; check visibility (layer order), size, and sound
   (mixer + monitoring). If you edited the overlay in the service and OBS shows
   the old version: right-click source → Refresh / Properties → Refresh cache
   of current page.

### 8c. Recording basics
- Controls → Start Recording / Stop Recording; Pause if quality preset allows.
  File lands in Settings → Output → Recording Path; status bar shows recording
  time + CPU%. Recording and streaming are independent — either, both, or
  Virtual Camera instead (OBS as a webcam for Zoom/Meet/Teams).
- Record at canvas resolution with a hardware encoder and Indistinguishable
  quality for tutorials; drop output to 720p/30 on weaker machines.
- Switch scenes *while recording* to edit live (camera → screen share → PiP →
  video scene); Studio Mode if you want to queue changes unseen.
- Media sources have playback controls (play/pause/seek) under the preview
  when selected; set Loop / Restart-when-active per intent.

## 9. Limitations, quirks, troubleshooting (core slice)

- **Black Display Capture (Windows laptops):** OBS and the display on different
  GPUs (integrated vs discrete). Since OBS 27 the "Windows 10" capture method
  handles cross-GPU; set Properties → Capture Method explicitly if Automatic
  fails. For Display Capture on a laptop, OBS guidance is to run OBS on the
  *power-saving* (integrated) GPU — the opposite of the Game Capture fix.
  (Secondary summary of KB: https://streamgearlab.com/guides/obs-black-screen-fix/)
- **Black Window Capture:** swap Capture Method Windows 10 ↔ BitBlt; browsers
  with hardware acceleration are a common culprit (disable it in the browser,
  restart browser, reselect window) or fall back to Display Capture / Browser
  Source.
- **Black Game Capture:** run OBS **as administrator** (KB names e.g. Call of
  Duty, Valorant, Genshin Impact as needing it — anti-cheat/elevated games);
  disable conflicting overlays/FPS counters (RivaTuner/MSI Afterburner, Discord,
  Overwolf); leave "Use anti-cheat compatibility hook" on; ensure Mode/window
  selection is right and only one Game Capture targets the game; some games
  (KB: CS2, Destiny 2) block hooking — use borderless + Window Capture.
  Fullscreen game Alt+Tabbed = black preview is normal, check a test recording.
  Game Capture is Windows-only; macOS/Linux use screen/window capture.
- **Black webcam / "device in use":** another app holds it, or you created two
  Video Capture Device sources for one camera — close the app / use Add Existing.
- **macOS black capture:** grant Screen Recording (and Camera/Mic) permission;
  use macOS Screen Capture source on macOS 13+, not the deprecated
  Display/Window Capture. ⚠️ Pre-2023 tutorials showing Display Capture on Mac
  are outdated.
- **Browser source blank/black/stale:** wrong URL (editor vs overlay URL),
  source hidden or under another layer, page error (right-click → Interact to
  see what OBS sees), stale cache (Refresh cache of current page), hardware
  acceleration off for WebGL widgets (Settings → Advanced, restart OBS),
  "Shutdown source when not visible" / "Refresh when scene becomes active"
  side-effects (widget resets, missed alerts). Browser source ≠ your logged-in
  browser session.
- **Overlay invisible:** below camera/capture in list; Loop off on animated
  file (froze/disappeared); MP4 without alpha showing black/green box; file
  moved (missing-file relink); canvas/overlay resolution mismatch (blur/crop).
- **Alerts silent or double:** monitoring mode wrong; alert source only in one
  scene; two alert boxes running (old overlay still in a scene) = double alerts;
  desktop-audio capture re-capturing monitored alert sound.
- **Changing canvas resolution** after building scenes forces re-layout;
  changing output resolution doesn't. Decide canvas first.
- **Scene/source name collisions** (global namespace); **circular nesting**
  refused; **deleting a nested child scene** removes it from every parent.
- **Plugins break on updates:** 33.0 overhauled plugin loading (legacy paths
  until 34.0); Safe Mode starts without third-party plugins (and, in 33.0,
  without the WebSocket server) — first diagnostic for crash-on-launch.
  ⚠️ Tutorials using Move/Transition Table/StreamFX assume plugins a stock
  install doesn't have.
- **Performance ceiling:** compositing many 1080p60 browser/media layers +
  x264 software encoding on one PC drops frames; hardware encoder, 720p output,
  30 fps, fewer browser sources, disable preview while live are the standard
  levers. Watch Stats dock (rendering/encoding lag vs network drops are
  different problems).
- **No built-in** alerts/chat/event list (unlike Streamlabs Desktop) — docks +
  browser sources fill the gap; **no timeline editing** — OBS output is final
  unless you record clean feeds separately; **one Program output** per instance
  (multi-platform/multitrack are plugins/advanced output territory).

## 10. Tutorial inventory

Downloaded ≤480p (854×480) + English auto-subs; cleaned transcripts in the same
folder. All 6 downloaded and studied. Initial batch hit YouTube subtitle
HTTP 429s on two videos; retried with `--ignore-errors` + `en-orig` only.

| Title | Channel | Date | URL | Covers | Local file |
|---|---|---|---|---|---|
| How to Use OBS Studio – Complete OBS Tutorial for Beginners (2026!) | Justin Brown – Primal Video | 2026-08-03 | https://www.youtube.com/watch?v=B4vV28a8mPM | Wizard, canvas/output/FPS, Simple output, Hybrid MP4, scenes/sources, PiP crop, Studio Mode, filters intro, profiles ⚠️, recording, Virtual Camera, test-record tip (Mac shown) | `tutorials-core/B4vV28a8mPM-…mp4` + `.transcript.txt` |
| OBS For Brand New Streamers (Creating Scenes, Adding Alerts, and MORE) | Stream Scheme | 2023-07-07 | https://www.youtube.com/watch?v=GsJGds7SDK8 | Blank Scene Collection, UI tour, game/just-chatting scenes, Twitch + StreamElements alerts/labels/chat browser sources, animated bars (Media+Loop), groups, Alt-crop, Studio Mode, stinger + Transition Override, mixer/monitoring, custom docks | `tutorials-core/GsJGds7SDK8-…mp4` + `.transcript.txt` |
| How to Setup Scenes, Sources, and Overlays in OBS – The Ultimate Guide | Hammer Dance | 2023-01-12 | https://www.youtube.com/watch?v=tFmxhBsLEuE | Scene/source definitions, every source type walked through, layering, lock, Shift free-transform, nested Scene source, Group, Add Existing | `tutorials-core/tFmxhBsLEuE-…mp4` + `.transcript.txt` |
| How to Install & Use Overlays in OBS \| Tutorial | Stephen Ellis – Becoming a Creator Podcast | 2023-09-16 | https://www.youtube.com/watch?v=pxB9ET8gZH0 | Overlay packs (free vs paid), static Image vs animated Media+Loop, asset-folder organisation, grouping cam+frame, Starting/Gameplay/Intermission/BRB/Ending build, stinger point 2000 ms | `tutorials-core/pxB9ET8gZH0-…mp4` + `.transcript.txt` |
| WTF is OBS Studio Mode? | Michael Feyrer Jr. | 2022-11-11 | https://www.youtube.com/watch?v=j_96moY6iv8 | Preview/Program, editing live unseen, adding text/image on the fly, Scroll filter ticker, Quick Transitions (incl. ⚠️ Move plugin) | `tutorials-core/j_96moY6iv8-…mp4` + `.transcript.txt` |
| How to use OBS Green Screen – Chroma Key Tutorial | Kevin Stratvert | 2020-10-27 | https://www.youtube.com/watch?v=ZW_9FwBArDw | Green-screen lighting, Video Capture Device, Chroma Key filter + spill reduction, layering background under camera | `tutorials-core/ZW_9FwBArDw-…mp4` + `.transcript.txt` |

**Outdated vs OBS 33.0.3 (⚠️ summary):**
- All except Justin Brown predate the 32.2 Add-Source dialog and 32.1 mixer
  redesign — menus/dialogs will look different; concepts unchanged.
- Kevin Stratvert (2020): old UI; "record an MP4" advice predates Hybrid MP4
  default. Chroma-key method itself still current.
- Michael Feyrer (2022): Move transition shown is a plugin, not built-in.
- Hammer Dance (2023-01): Application Audio Capture no longer "beta";
  "Text (GDI+)" is Windows-only naming.
- Stream Scheme (2023-07): Twitch/StreamElements dashboard UI and dock setup
  may have moved; Transition Table recommendation = plugin; group-creation
  route shown is one of two.
- Stephen Ellis (2023-09): vendor/pack specifics and 2000 ms stinger point are
  per-pack, not general settings.
- Justin Brown (2026-08, i.e. OBS 32.x era): closest to current; ⚠️ profile =
  "empty scenes" is wrong (that's Scene Collections); 4K canvas demo is not a
  beginner default; Mac source names differ from Windows.

## 11. Official / primary sources used

- https://obsproject.com — version 33.0.3, platforms, feature list
- https://github.com/obsproject/obs-studio — licence (GPL-2.0-or-later), repo
- https://github.com/obsproject/obs-studio/releases — 33.0/33.0.1–33.0.3 changes,
  33.1.0-beta1, CEF/plugin-loading changes, macOS 12 drop
- https://github.com/obsproject/obs-studio/wiki/OBS-Studio-Overview — settings,
  scenes/sources, filters, Studio Mode, transitions, hotkeys (⚠️ wiki overview
  itself is old — filter/transition lists there are incomplete vs KB)
- https://obsproject.com/kb/sources-guide — source catalogue, ordering,
  transforms, crop, hotkeys
- https://obsproject.com/kb/Filters-Guide — effect + audio filter catalogue
- https://obsproject.com/kb/browser-source — browser source properties/defaults
  (via search extract)
- https://docs.streamelements.com/selive/guides/overlays-and-alerts —
  StreamElements overlay/AlertBox → OBS browser-source flow

Secondary sources (used for KB summaries/troubleshooting, flagged in text):
forgepc.co.uk (profiles vs collections; stingers), streamgearlab.com (black
screen; alerts), livegen.ai (filter defaults, OBS 33), obsguides.com /
obs-versions.com (nested scenes, version tracking). Where secondary sources
conflicted with each other or claimed plugin features as built-in, noted as
unverified rather than repeated as fact.
