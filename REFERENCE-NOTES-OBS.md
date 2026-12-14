# OBS Studio Reference Notes — Scenes, Overlays, Chat on Screen, Stream Servers, Encoders, Audio

Compiled 2026-12-14 for Cat, from official sources (obsproject.com, OBS Knowledge Base/wiki, GitHub obs-studio releases, platform ingest guidance) plus YouTube tutorials downloaded and studied via transcripts (videos ≤480p + captions under `tutorials-core/`, `tutorials-chat/`, `tutorials-streaming/`; cleaned transcripts alongside each set). Current OBS verified: **33.0.3** (GitHub release 2026-11-22; homepage date wording flagged in Part 1).

**Coverage honesty:** "all available tutorials" is unbounded. Method: multiple YouTube searches per slice via yt-dlp, deduplicated, substantive tutorials downloaded and studied, duplicates/shorts not padded in.
- Core/scenes/overlays: 5 searches → **6 tutorials downloaded + studied** (2020–2026).
- Chat/alerts/aggregation: **5 tutorials downloaded + studied** (2020–2026, so UI evolution is documented).
- Streaming/encoders/audio/plugins: **6 tutorials downloaded + studied** (2021–2026; one NVENC comparison has no subtitles, studied via description/chapters and flagged).
- Total: **17 tutorial videos**. Each part ends with its full inventory (title, channel, URL, date, coverage, local file). ⚠️ = unverified, conflicting, outdated, or rules-that-change — do not present as settled fact. No live OBS/account test was performed; pricing/plan details behind logins are flagged.

---

## OBS at a glance

| Question | Answer |
|---|---|
| What is it? | Free, open-source (GPL-2.0-or-later) live streaming + recording studio for Windows/macOS/Linux, by the OBS Project (Lain + contributors, sponsor/donation funded). It composites **scenes** made of layered **sources**, encodes once, and sends to a stream server (RTMP/RTMPS) and/or records to disk. |
| Scenes vs sources | A **scene** is a layout (Starting Soon, Gameplay, BRB…). A **source** is one element in it (game capture, camera, image, browser widget, text, audio…). Sources stack in list order — top of list renders on top. Scenes can be nested as sources in other scenes; **Add Existing** reuses one source across scenes so edits propagate. |
| Scene collections vs profiles | **Scene Collection** = your scenes/sources layout set. **Profile** = settings set (output, encoder, stream destination, hotkeys). Switching profile does not swap scenes; switching collection does not swap encoder settings. |
| Overlays | Just sources with transparency: PNG/WebM with alpha, or — most commonly — a **Browser Source** loading a hosted widget page (StreamElements/Streamlabs overlay/alert box/chat). OBS itself has no built-in alerts or chat; services connect to platform APIs (OAuth/EventSub) and push events to that web page, which OBS renders like a mini browser. |
| Chat on screen | Same trick: browser-source chat widget, pop-out chat URL + Custom CSS, window capture + chroma/luma key, or an aggregator (Social Stream Ninja, Restream Chat) merging YouTube+Twitch+Kick etc. into one browser source. See comparison table in Part 2. |
| Linking to stream server | OBS pushes one encoded stream via **RTMP/RTMPS** to an ingest URL + secret **stream key** (service presets for YouTube/Twitch/Facebook; Kick/TikTok via Custom; TikTok key access is restricted ⚠️). Key = password: leak = anyone can stream as you; reset if exposed. |
| Encoder defaults that matter | Hardware encoder if available (NVENC/AMF/QSV/Apple VT) to spare CPU; **CBR**, **2s keyframe interval**, bitrate matched to resolution/fps/platform and your upload (leave headroom), AAC audio. x264 only when CPU headroom is proven. |
| Multistreaming | Not built in. Options: Multiple RTMP Outputs / Aitum plugins (your bandwidth × destinations, extra encodes) vs Restream.io (one upload, cloud fan-out, service dependency). Platform simulcasting rules change ⚠️ — re-check TOS before relying on Part 3 notes. |
| Virtual camera | OBS output can appear as a webcam in Discord/Zoom (video only; audio needs a virtual cable or projector trick). This is how a PNGtuber scene becomes your Discord camera. |
| PNGtuber routes into OBS | Window/Game Capture + chroma key or true transparent capture (MOZ-3 desktop), Browser Source (Discord Reactive/FugiTech, Anista Link web via PiP+key), phone capture for PRISM. Route-choice table in Part 3 §7.5. |
| First troubleshooting stop | **Stats window**: dropped frames = network/upload; encoding lag = encoder overloaded; rendering lag = GPU/compositing overloaded. Three different problems, three different fixes. |

## Key takeaways / design patterns worth remembering

1. **OBS is a compositor + encoder, not a platform.** Everything "smart" (alerts, chat, goals, TTS) lives in external services rendered as browser pages. Whoever builds a streaming tool either integrates as a source (browser/window/virtual camera) or reimplements the whole pipeline.
2. **Browser Source is the universal plugin API.** Transparent HTML/CSS/JS over the scene is how overlays, chat, alerts, and Discord Reactive avatars all arrive. Costs: CEF memory per source, cache/refresh quirks, widget downtime = blank overlay, token URLs must stay private.
3. **Layering is the whole overlay model.** No special overlay system — just source order, transforms, cropping, filters, and alpha. Nested scenes + Add Existing are how reusable overlay packages (frame + alerts + chat) get shared across scenes.
4. **One encode, many outputs — with limits.** Stream + record + virtual camera + replay buffer can run together, but each extra RTMP destination from a plugin is another upload (and often another encode). Cloud restreaming trades bandwidth for dependency and latency.
5. **Detection philosophy repeats:** just like PNGtuber tools, OBS audio relies on thresholds + hold/smoothing (noise gate, compressor, limiter, ducking sidechain) — raw levels flicker, mature chains add hysteresis.
6. **Stream key = credential.** Presets hide the ingest URL but the key is a bearer secret; bandwidth-test mode and test alerts exist so you never debug live with a real key on screen.
7. **Stats before settings.** Dropped vs encoding vs rendering lag diagnosis prevents the classic beginner loop of lowering bitrate for a GPU problem. Any tool we build should surface which bottleneck is active.
8. **Tutorials age fast.** OBS 33 changed browser engine (CEF 127→150) and plugin loading; encoder advice (bitrates, presets, "8,000 cap") and platform rules (Twitch simulcasting, TikTok keys, YouTube bitrate table) all shifted within the tutorial set's 2020–2026 span. Date-check every tutorial against current version.
9. **Audio is half the product.** Mixer, monitoring, filter order, multi-track/VOD track, sync offset — viewers forgive soft video, not bad/desynced audio. PNGtuber mouth sync lives or dies on the same offset discipline.

## Beginner workflow (summary; details in Parts 1–3)

1. Run Auto-Configuration Wizard; set canvas = your monitor/game resolution, output = stream resolution (often 1920×1080 canvas → 1280×720 or 1920×1080 output), 30/60 fps.
2. Build scenes: Starting Soon, Main/Gameplay, BRB, Ending. In Main, add sources bottom-to-top: game/display capture → camera/PNGtuber → overlay frame → alerts browser source → chat browser source.
3. Add overlay/alerts/chat from StreamElements or Streamlabs (connect platform account, copy widget URL, add as Browser Source, size/position, send test alert).
4. Settings → Stream: pick service, connect account or paste stream key (never show it on stream). Settings → Output: hardware encoder, CBR, 2s keyframes, bitrate per platform table with upload headroom, AAC 160 kbps.
5. Audio: mic + desktop audio in mixer, noise suppression/gate/compressor/limiter chain, monitor levels around −12 to −6 dB peaks.
6. Test without going live: bandwidth-test mode (Twitch) / unlisted stream (YouTube), record a local test, check Stats window.
7. Go live; keep Stats open. Record simultaneously (Hybrid MP4/MKV, separate encoder quality if GPU allows).

---



# PART 1 — CORE CONCEPTS, SCENES, SOURCES, OVERLAYS


Research slice for Cat, 2026-12-14. Method: 6 YouTube tutorials downloaded at ≤480p
(854×480) with auto-subs into `tutorials-core/`, studied via cleaned transcripts
(`<video-id>.transcript.txt` beside each MP4), cross-checked against official
OBS sources. ⚠️ = outdated, wrong, or version-sensitive claim. "Unverified" =
not confirmed in an official source during this pass.

### 1. What OBS is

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

### 2. Core mental model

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

### 3. Source types (built-in)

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

#### Reuse: Add Existing, nested scenes, groups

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

### 4. Transforms, cropping, positioning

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

### 5. Filters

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

### 6. Transitions & Studio Mode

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


### 7. Overlays, technically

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

### 8. Beginner workflows

#### 8a. First setup (recording or streaming)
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

#### 8b. Adding an overlay + alerts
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

#### 8c. Recording basics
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

### 9. Limitations, quirks, troubleshooting (core slice)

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

### 10. Tutorial inventory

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

### 11. Official / primary sources used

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

---


# PART 2 — CHAT ON SCREEN, ALERTS, AGGREGATION


Research slice for Cat, 2026-12-14. Method: YouTube tutorials downloaded (≤480p) + auto-sub transcripts cleaned/studied, cross-checked against OBS/service docs and web sources. ⚠️ = outdated or likely outdated. *Unverified* = pricing/login-gated or only found in secondary/marketing sources.

### 0. Core principle

OBS Studio has **no native viewer-facing chat or alerts**. OBS's own FAQ: "OBS Studio does not directly provide the facilities to show the stream chat in your [stream]. However, you can display chat overlays from third-party alert providers, which are then embedded in the stream using a Browser Source." Same for alerts. No plugin is required.
- https://obsproject.com/kb/faq-stream-chat
- https://obsproject.com/kb/faq-stream-alerts
- https://obsproject.com/kb/stream-tutorial-2-alerts

Almost everything below is therefore: **something generates a web page → OBS Browser Source (Chromium/CEF) renders it as a scene layer**. The exceptions are window-capture of a chat client and OBS docks (docks are for the streamer only, never in the output).

Browser Source properties that matter (official OBS KB, https://obsproject.com/kb/browser-source):
- **Width/Height** = page viewport (default 800×600), not the on-canvas size. Match the widget/overlay canvas (commonly 1920×1080 for a full overlay; ~400–600 × 600–900 for a chat column) or text is cropped/blurry when scaled.
- **Custom CSS** default: `body { background-color: rgba(0,0,0,0); margin: 0px auto; overflow: hidden; }` — transparent background, no scrollbars. Keep it unless restyling a pop-out page.
- **Shutdown source when not visible** (default off): unloads the page when hidden/not in active scene. Saves resources, but the page loses state and can miss chat/alerts while away.
- **Refresh browser source when scene becomes active** (default off): reloads on every scene switch. Fresh content, but chat history/state resets.
- **Refresh cache of current page**: manual reload; the standard fix after changing widget settings or when content looks stale.
- **Control audio via OBS** (in source properties): routes alert sound into the OBS mixer instead of Desktop Audio — important for alert volume/monitoring (see §5).

### 1. Methods for chat on screen

#### 1.1 Browser-source chat widgets (StreamElements / Streamlabs / custom)

**How it works technically:** You sign in to the service with your platform account (OAuth). The service's servers (or, for custom widgets, JS running in the overlay page) connect to the platform's chat (e.g. Twitch IRC/EventSub, YouTube Live Chat API), render messages as HTML/CSS in a hosted overlay page, and give you a private URL. OBS loads that URL; messages arrive over the service's WebSocket/polling connection and are drawn with a transparent background. OBS itself never talks to Twitch/YouTube chat.

**StreamElements**
- Flow: Streaming Tools → Overlays → New Overlay (1080p) → + → Stream Tools → "Your Stream's Chat" (built-in widget), or Static/Custom → Custom Widget for bought/pasted code → Save → copy overlay link → OBS Browser source at 1920×1080.
- One overlay can hold many widgets (chat + AlertBox + goals/labels) delivered through **one** Browser source — OBS tutorial notes this explicitly.
- Custom widgets are four pasted parts: **HTML, CSS, JS, Fields** (Fields generates the settings panel). This is how most paid chat widgets work; fievlystudios tutorial walks through pasting all four, sizing ≥800×800, testing with Emulate → follower event, then adding the overlay URL to OBS at 1920×1080.
- Built-in chat widget customisation: theme (incl. Custom), font/size/colour, message delay, show/hide messages. Third-party guides note ~450×900 or ~541×670 as workable chat-box sizes inside the overlay.
- Platform scope: Twitch and YouTube are the core (separate sign-ins/dashboards per platform — SpycyShark warns to check you're in the YouTube one, not Twitch). Kick support has grown (chatbot guide; KICKs gift alerts added 2026-09-13 per a secondary comparison — *unverified in official docs checked*). TikTok: SE.Live can *stream* to TikTok, but TikTok alerts/chat widget are reported not available. The built-in chat widget historically shows only the **primary** platform; merged multi-platform chat in one StreamElements widget generally requires a paid custom widget (some use a local Streamer.bot bridge or your own YouTube Data API key for YouTube/Kick/TikTok — product-page claims, *unverified*).
- YouTube quirk (SpycyShark, 2024): StreamElements chat only connects once you're live, so you can't fully preview/customise offline, and custom YouTube emotes didn't show (text only) in her test. ⚠️ May have improved; not re-verified.
- Sources: https://streamelements.com/youtube ; https://streamwidgetshop.com/blogs/news/how-to-add-a-chat-widget-to-obs-with-streamelements ; https://neonstreamlab.com/blog/how-to-add-chat-overlay-obs

**Streamlabs Chat Box**
- Flow: sign in at streamlabs.com → Chat Box widget → customise → copy **Widget URL** → OBS Browser source. Also addable via the Streamlabs OBS plugin or natively in Streamlabs Desktop, but neither is required.
- One widget URL per widget (vs StreamElements' many-widgets-one-overlay).
- Multi-platform in one box: Streamlabs' own guide lists Twitch, YouTube, Facebook, Kick, and X chat in one Chat Box, with a Platforms picker for connected accounts. ⚠️ That guide is old (still mentions Trovo in metadata); platform list should be re-checked in the dashboard. TikTok is **not** in the Chat Box list per secondary comparisons; TikTok chat reportedly opens in a separate browser window.
- Customisation: premade styles, badges (mod/sub/Prime), font colour/size, Hide Message After / Always Show, **Chat Delay**, Hide Chatters (bots + `!` commands), custom bad words, extra emotes BTTV/FFZ/7TV, custom HTML/CSS/JS template (`#log`, `.name`, `.message`).
- Sources: https://streamlabs.com/content-hub/post/chatbox-widget-setup ; https://chatstyle.gg/blog/streamlabs-chat-box-vs-streamelements-chat

**Your own widget (DIY)**
- Local HTML file as Browser source (Local file on) or hosted page. Twitch chat can be read anonymously/read-only over its IRC-style chat connection with just a channel name (several free overlay generators do exactly this; no login, can't send/see whispers, no history before load). YouTube requires the Live Streaming API: `liveChatMessages.list` costs 5 quota units/call with a server-specified `pollingIntervalMillis`; default quota 10,000 units/day means naive 5-second polling exhausts quota in ~2.8 hours — hence services use `streamList` (server-push, ~10s streams, reconnect loop) or unofficial transports. This quota wall is the main reason DIY YouTube chat is painful.
- Sources: https://developers.google.com/youtube/data/live/reference/rest/v3/liveChatMessages/list ; https://obs-versions.com/tools/twitch-chat-overlay

#### 1.2 Pop-out chat window (Browser source or Window Capture) + keying

**How it works:** Load the platform's own pop-out chat page directly, or capture a chat window, then make its solid background transparent with Custom CSS (Browser source) or a Color Key / Chroma Key / Luma Key filter (Window Capture).

- **Twitch:** `https://www.twitch.tv/popout/<channel>/chat` in a Browser source (e.g. 400×800) or as a Custom Browser Dock (streamer-only). Twitch also documents an embed iframe `https://www.twitch.tv/embed/<channel>/chat?parent=<domain>` (+`&darkpopout`), but what `parent` should be inside OBS is undocumented — pop-out URL is the practical route. Raw pop-out brings the full Twitch UI: opaque background, header, message input box, possibly cookie prompt. Fix with Custom CSS (community gists strip header/input, force transparency, add text shadow) — brittle: breaks when Twitch changes class names. Browser extensions (7TV/BTTV/FFZ) don't run inside OBS's CEF, so third-party emotes won't render this way.
- **YouTube:** pop out chat from YouTube Studio/live dashboard and copy the URL into a Browser source; crop with Alt-drag. ⚠️ Key annoyance (SpycyShark): **each stream has a unique chat URL**, so the source must be updated every stream (scheduling the stream ahead lets you grab it early). No native transparency; blend modes/filters (e.g. Subtract) distort emotes. The popular fix is pasted Custom CSS ("chat v2" style generators, free or paid) targeting YouTube's chat DOM — ⚠️ YouTube page updates periodically break it (Aug 2024 incident; fixed by OBS update in a day or two per the tutorial).
- **Kick:** pop-out at `https://kick.com/popout/<name>/chat` (per secondary guide) — same full-UI/solid-background/CSS-brittleness issues.
- **Window Capture + key:** capture Chatty/browser pop-out window, add Filters → Color Key (pick background colour, tune Similarity/Smoothness), Chroma Key (for a solid blue/green background — Gauging Gadgets' 2020 Restream tutorial keys out Restream's blue this way ⚠️ now unnecessary, Restream has opacity settings), or Luma Key (keys on brightness; good for white text on black). Pros: works with any chat client, no account/widget service. Cons: window must stay open/not minimised, capture can break on window resize/occlusion (OS-dependent), keying eats anti-aliased text edges and any message content matching the key colour, scaling is raster (blurry if enlarged).
- Sources: https://gist.github.com/Bluscream/83083d0cd483b3563b5e2b4d55519003 ; https://streamchime.com/blog/how-to-add-a-chat-overlay-to-obs ; https://streamui.fun/blog/how-to-add-chat-widget-to-obs/ ; https://obsproject.com/forum/threads/how-to-add-a-chat-overlay.6969/ (⚠️ 2013, method still valid, UI dated)

#### 1.3 Third-party aggregators / clients

**Social Stream Ninja (SSN)** — free, open source (steveseguin/social_stream).
- How it works: a browser extension **or standalone desktop app** (LAS Curry recommends standalone for faster updates; Windows/Mac/Linux) captures chat from the platforms' own web pages/pop-outs (extension injects into chat pages; app opens source windows by username — often **no login needed**, just the channel username). Messages are relayed via VDO.Ninja's data transport (plus optional WebSocket `wss://io.socialstream.ninja` / API) to dock and overlay pages; the overlay link goes into OBS as a Browser source. It is *not* an OBS plugin — a separate process producing a web page.
- Scope: 100+ sites claimed, incl. Twitch, YouTube (horizontal + Shorts/vertical as separate sources), Kick, TikTok, Facebook, Instagram, X, Discord, Zoom etc. Per-platform capture method/limitations vary (pop-out required, opt-in toggles, TikTok chat must stay open/visible in extension mode).
- Features: consolidated dock, featured-message overlay (click a message to show it, `&showtime=` auto-hide), full-customisation overlay themes, hide source-platform icons/timestamps/`!` commands/bot messages, viewer counts per source, TTS, event alerts, two-way messaging/relay on supported platforms, custom CSS/overlays, StreamElements widget converter.
- Quirks (LAS Curry): **every settings change changes the overlay link** — re-copy it into OBS after tweaking. Session ID/password in links = treat as private. ToS warning in-app: showing other platforms' chat/icons may conflict with some platforms' multistream rules; hiding source icons is a common mitigation (doesn't change the underlying rule — check platform terms). Platform page changes can temporarily break capture.
- Sources: https://github.com/steveseguin/social_stream/blob/HEAD/README.md ; tutorial below.

**Restream Chat**
- How it works: Restream's servers connect to the channels you multistream to through Restream; chat is centralised in web/desktop app (Win/Mac/Linux), an OBS dock (connect Restream account in OBS Settings → Stream; ⚠️ dock windows Windows-only per Restream guide), and an **embed URL** for the on-stream overlay (Browser source, no need to connect account to OBS for the embed).
- Features: read/reply to all or one channel, **Relay mode** (bot reposts messages across platforms that support it, e.g. YouTube), filters (words/bots), timed reply commands, Discord integration, 30+ embed themes, message/background opacity (0% = text only), hide messages after ≤180s, desktop TTS/notifications.
- Scope/limits: reads Twitch, YouTube, Kick, Facebook, LinkedIn, X, Rumble, Discord per secondary summaries of Restream help pages; **TikTok chat not read/replied/relayed**. Messages arrive only for channels streaming through Restream. After changing embed settings you must **refresh the Browser source cache** in OBS. ⚠️ Gauging Gadgets (2020, sponsored) claimed free plan = 15s message delay; current pricing/delay *unverified* (login/pricing pages not confirmed) — secondary sources say cross-platform chat is on every plan incl. free.
- Sources: https://restream.io/blog/restream-chat-everything-you-need-to-know/ ; https://allch.at/compare

**Chatty** — free/open-source desktop Twitch chat client (Java; multi-channel tabs, highlighting, colour/font control, FFZ/BTTV emotes, chat logs). No OBS overlay of its own: use Window Capture + Color/Chroma/Luma key (§1.2), or just as the streamer's reading/moderation client beside OBS. Twitch-only.
- Source: https://haishindonya.jp/en/tools (summary); Chatty site itself not fetched.

**Others found** (not deep-dived; verify before relying): **All-Chat** (free/open-source, Twitch/YouTube/Kick/TikTok/Discord in one Browser-source overlay + monitor dock with moderation controls, alerts, TTS; TikTok via unofficial web-player connection, no TikTok send/mod API) https://beta.allch.at/docs ; **InstiBot** (Kick/Twitch/YouTube/TikTok overlay in same source as alerts; free plan watermark, Premium removes it — pricing *unverified*) https://bot.instinckt.co.il/docs/chat-overlay ; **OWN3D Pro** chatbox (Twitch/YouTube/Kick + 7TV/BTTV/FFZ); **KapChat** ⚠️ legacy OBS chat overlay, largely superseded.

#### 1.4 Styling / customisation (common knobs)

Font family/size/weight, username colours (platform colour or role-based: broadcaster/mod/VIP/sub), badges on/off, platform source icons, avatars, background/bubble opacity, message limit, fade/hide-after seconds, entry animation, alignment (newest at bottom vs top), timestamps, hide bots, hide `!` commands, ignore-list, bad-word filter, chat delay (to sync with stream delay), emote sets (native + 7TV/BTTV/FFZ where supported), custom CSS/HTML/JS for anything beyond presets. Readability guidance from guides: ~22–28px on a 1080p canvas, bold font, text shadow/outline or translucent backing so text survives bright gameplay; keep chat clear of HUD elements and alert area.

#### 1.5 Moderation visibility

- **Deleted messages:** depends entirely on whether the widget listens for moderation events. Twitch-native pop-out and well-built Twitch widgets remove deleted/timed-out/banned users' messages within ~a second (CLEARMSG/CLEARCHAT events). Kick widgets similarly claim removal on delete/ban/timeout/clear. But some aggregators explicitly do **not**: e.g. InstiBot docs say messages deleted directly on the platform stay on the overlay until fade-out; Darpabot notes Kick doesn't report arbitrary manual single-message deletions. **Check per tool — never assume.**
- **Mod tools on screen:** the overlay itself is read-only; moderation happens in the platform dashboard, dock, Chatty, SSN dock, or aggregator monitor (All-Chat monitor: delete/timeout/ban applied on source platform for Twitch/Kick/Discord, timeout/ban for YouTube, none for TikTok). Never window-capture a mod dashboard — mod-only info (deleted message text, user notes, IPs/emails in some tools) would go to air/VOD.
- **Delay as protection:** a chat delay / moderation buffer (some tools default ~3s, adjustable 0–10s; Streamlabs Chat Delay; StreamElements Message Delay) gives bots/mods time to remove abuse before it renders. Trade-off: chat feels less live and desyncs from streamer reactions. Anything already rendered is in the broadcast/VOD — retraction can't un-show it.
- Sources: https://obs-versions.com/tools/twitch-chat-overlay ; https://darpabot.tv/guide/chat-overlay ; https://kickbot.com/docs/widgets/chat-overlay ; https://beta.allch.at/docs

#### 1.6 Multi-platform aggregation & latency

Aggregation options ranked by mechanism: (a) service-side merge of connected accounts (Streamlabs Chat Box, Restream), (b) local capture of each platform's chat page (SSN), (c) custom widget reading extra platforms itself (paid widgets + API key/bridge), (d) multiple separate chat boxes side by side (simple, eats screen, audiences can't see each other). Relay (reposting messages into other platforms' chats) is separate from display aggregation and only some tools/platforms support it (Restream Relay, SSN two-way).

Latency sources: platform chat itself (Twitch near-real-time IRC; YouTube API polling interval/quota or push stream; TikTok unofficial connection, can take ~90s to connect per InstiBot docs), service relay hop, intentional chat/moderation delay, stream output delay (viewers see chat overlay later than chatters sent it — chat delay can re-sync). ⚠️ Restream free-plan 15s delay claim is from 2020 and *unverified* now. No tool publishes a guaranteed overlay latency; test live.

#### 1.7 Pros/cons comparison

| Method | Setup | Styling | Multi-platform | Moderation sync | Main risks |
|---|---|---|---|---|---|
| StreamElements widget | Easy; OAuth + overlay editor | Good; custom widgets unlimited | Weak built-in (primary platform); paid widgets merge | Varies by widget | Service downtime; YouTube offline preview limits ⚠️; URL token leak |
| Streamlabs Chat Box | Easy; widget URL | Good; custom HTML/CSS | Twitch/YT/FB/Kick/X in one box ⚠️ recheck; no TikTok | Varies | Old docs; account/platform changes |
| Pop-out URL + Custom CSS | Fastest, no account | Poor–medium, CSS hacks | One platform per source | Native (platform UI) | CSS breaks on platform redesign; YouTube URL changes per stream; no 7TV/BTTV/FFZ |
| Window Capture + key (Chatty etc.) | Medium; window management | Client-dependent | Twitch only (Chatty) | Native in client | Window occlusion/resize, keying artefacts, raster scaling |
| Social Stream Ninja | Medium; app/extension + sources | Very flexible, CSS/themes | Best breadth (100+ incl. TikTok) | Capture-dependent | Page-change breakage, ToS/multistream rules, link changes on every tweak, session link privacy |
| Restream Chat | Easy if already multistreaming via Restream | Themes/opacity, less custom | Good, but no TikTok; only Restream channels | Filters; relay | Tied to Restream workflow; pricing/delay *unverified*; refresh cache after changes |
| DIY widget | Hard (esp. YouTube quota) | Unlimited | Build it yourself | Build it yourself | API quota, maintenance |

### 2. Alerts (follow / sub / donation / raid)

#### 2.1 How alert services connect

You connect your streaming account to the provider (OAuth). The provider subscribes to platform event APIs — e.g. Twitch **EventSub** (`channel.follow`, `channel.subscribe`, `channel.subscription.gift/message`, `channel.cheer`, `channel.raid`, each needing specific OAuth scopes), YouTube Live Chat/API events (Super Chat/Sticker, new/gifted memberships, subscribers), Kick events (follows/subs/KICKs/hosts) — plus its own tip page (payment processor → webhook → alert) and third-party integrations (e.g. Fourthwall purchase alerts into StreamElements/Streamlabs). When an event fires, the provider pushes it to your alert-box web page; OBS Browser source renders the animation + sound. The dashboard page does **not** need to stay open (Cpaws tutorial) — but if it is open during testing you'll hear the alert twice (dashboard + OBS echo).
- Sources: https://obsproject.com/kb/stream-tutorial-2-alerts ; https://streamelements.com/youtube ; https://help.fourthwall.com/manage-my-shop/apps-features-and-integrations/streamelements-streamlabs-alerts

Event types by platform (typical): Twitch — follow, sub/resub, gifted subs, Bits cheer, raid, host, channel-point redemption; YouTube — subscriber, member/gifted membership, Super Chat/Sticker, tip; Kick — follow, sub/gifted, KICKs, host/raid; plus provider tips/donations on all. StreamElements' YouTube page lists Super Chats, members, gifted memberships, subscribers, tips; overlays/alerts/chatbot/SE.Live stated free, tips carry payment-processor fees only. Streamlabs core alerts also free per secondary sources; Ultra/premium tiers exist — pricing *unverified*.

#### 2.2 Alert box configuration

- **StreamElements:** AlertBox widget inside an overlay (can share the overlay/Browser source with chat). Per event: enable/disable, image or video (animated alerts usually WebM with alpha transparency), sound upload, layout (e.g. Text Over Image), message template with variables (`{name}`, `{amount}`…), alert duration, text font/size/colour/highlight/shadow + advanced margins, enter/exit animation, TTS (voice, volume).
- **Streamlabs:** Alert Box widget with its own Widget URL. Per platform/event: image (PNG/GIF/JPG/WebP/WebM/MP4), sound (MP3/OGG/WAV), duration, text delay, general **Alert Delay** (Streamlabs recommends 2–5s) and **Alert Parries** (whether a new alert interrupts the current one).
- **Variations:** alternate versions of the same event, selected by **condition** (e.g. amount at least X — bigger alert for ≥$25 tip / 2500 Bits / 5 gifted) or **randomly by weighted chance** (StreamElements: weights are relative, needn't sum to 100; Cpaws shows 50% split). ⚠️ If using random variations, disable/zero the default alert or both may play (secondary guide).
- **Queue/delay/TTS safety:** alerts queue one at a time; delay can sync to stream delay; TTS needs minimum amount, profanity/blocked-word filter, character limit, and a skip control to limit abuse. Donation/tip moderation (bad-word replacement, anti-spam, manual approval) sits in the provider's tipping settings.
- Sources: https://visionsthestudio.com/guides/animated-alerts-obs-streamlabs/ ; https://pixelslucky.com/en-de/blogs/tutorials/how-to-set-up-random-alert-variations-in-streamelements ; https://getrektlabs.com/blogs/guides/streamlabs-streamelements-setup-guide-for-3d-chest-alerts

#### 2.3 Test alerts

- StreamElements: overlay editor → **Emulate** → pick event (follower, tip, …); tick **Preview Live on Stream** to see it in OBS, not just the editor. Emulate the correct variation/amount to trigger conditional alerts. Save first — unsaved changes don't reach OBS.
- Streamlabs: test buttons/menu on Alert Box page (follow/sub/bits/raid/donation); Streamlabs Desktop also has Test Widgets.
- Always test **each** event type, check sound in OBS mixer, position/size (alert box at top of Sources list, above game/camera), and that duration matches animation length (too short cuts it off; too long blocks the queue).

### 3. Step-by-step: adding chat + alerts to an OBS scene

**Chat (StreamElements example; Streamlabs/SSN/Restream analogous):**
1. Sign in to StreamElements with the correct platform account (Twitch vs YouTube dashboards are separate).
2. Streaming Tools → Overlays → New Overlay → 1080p → Start; name it (e.g. "Chat+Alerts").
3. + → Stream Tools → Your Stream's Chat (or Custom Widget and paste HTML/CSS/JS/Fields). Position/size the chat box in the editor; set font, colours, hide-after, hide bots/`!` commands, message delay.
4. Save. Copy the overlay link (link icon). **Treat this URL as a password** — it carries an account token.
5. OBS: select scene → Sources + → Browser → name "Chat" → paste URL → Width 1920, Height 1080 → OK. Drag above game/camera sources; Alt-drag edges to crop if needed; lock the source.
6. Leave Shutdown/Refresh-on-active **off** for persistent chat/alerts unless you specifically want reloads. After later widget edits: Save in editor, then OBS source Properties → Refresh cache of current page.

**Alerts:**
1. In the same overlay: + → Alerts → AlertBox (StreamElements), or open Streamlabs Alert Box and copy its Widget URL for a separate Browser source.
2. Enable wanted events; set image/video, sound, message, duration, layout, text; add variations for large amounts if desired; configure TTS minimum/filter.
3. Save → Emulate each event with Preview Live on Stream → verify in OBS preview + mixer.
4. Audio: either rely on Desktop Audio, or tick **Control audio via OBS** on the Browser source and set Advanced Audio Properties → Monitor and Output so both you and viewers hear it — not both routes at once (echo). Close the provider dashboard after testing to avoid double audio.
5. Add the same source to other scenes via + → Browser → **Add Existing** (one page instance, consistent state) rather than pasting the URL again per scene.
6. Pre-live check: source visible (eye), top of list, test alert fires, chat test message appears, no widget URL visible on screen/screenshots.

**Aggregation variant (SSN):** install standalone app → add each platform source by username → Activate Source (YouTube horizontal and Shorts separately if both) → Link & Settings → customise (hide icons/timestamps/`!`/bots) → copy link **after** final tweak → OBS Browser source. **Restream variant:** Restream → Chat → copy Embed-in-stream URL → OBS Browser source (~600×700 start) → set theme/opacity/hide-after in Restream → Refresh cache in OBS.

### 4. Limitations & quirks

- **Browser source refresh/cache:** settings changes in StreamElements/Restream/Streamlabs often need Save + Refresh cache in OBS; SSN link itself changes on every tweak. Refresh-on-scene-active and Shutdown-when-hidden reset chat history and can miss alerts — default off is right for chat/alerts; some guides recommend shutdown-on for purely decorative widgets to save CPU (each Browser source is a Chromium instance).
- **Downtime/dependency:** hosted widgets die with the service, your OAuth token expiry/revocation, or platform API/page changes (YouTube CSS breakage, SSN capture breakage, TikTok unofficial-connection interruptions). Keep a fallback (pop-out URL source hidden in scene — SpycyShark's advice).
- **Privacy/security:** overlay/widget/embed URLs contain tokens — anyone with the link can view/trigger test events; never show in stream/screenshots/Discord; regenerate if leaked. Chat on screen puts usernames/messages into VODs/clips permanently; deleted-after-render messages remain in recordings. Alert messages/TTS can carry slurs/doxxing — filters, minimums, approval, delay. Don't capture mod dashboards.
- **Platform differences:**
  - **Twitch:** richest support — official pop-out/embed, EventSub alerts (follow/sub/cheer/raid), anonymous chat reading, 7TV/BTTV/FFZ in proper widgets.
  - **YouTube:** no official chat embed URL; pop-out URL unique per stream; API quota makes DIY hard; alerts = Super Chat/membership/subscriber (no "follow"); custom emotes may not render in some widgets ⚠️; chat only while live.
  - **Kick:** pop-out exists; widget/alert support improving but historically partial (StreamElements native events limited, KICKs added 2026 per secondary source *unverified*); manual single-message deletions may not propagate to overlays.
  - **TikTok LIVE:** no official chat/alert API at all — tools read via unofficial web-player connections or page capture; most fragile, interruptions expected; no send/moderation API; StreamElements/Streamlabs/Restream chat widgets don't cover it (SSN/All-Chat/InstiBot claim to). Multistream ToS: some platforms restrict showing other platforms' chat/branding — hiding source icons doesn't guarantee compliance; check current terms.
- **Emotes/badges:** only widgets that fetch them render 7TV/BTTV/FFZ; pop-out-in-OBS won't (extensions don't run in CEF). YouTube/TikTok messages often text-only with no name colour in aggregators.
- **Performance:** multiple full-1080p Browser sources (chat + alerts + goals…) each run Chromium; combine into one StreamElements overlay where possible.

### 5. Tutorial inventory

| Title | Channel | URL | Date | Covered | Local file |
|---|---|---|---|---|---|
| How to Combine Twitch, YouTube & Kick Chat in OBS (2026 Guide) | LAS Curry | https://www.youtube.com/watch?v=-UCMKNTB2gg | 2025-06-28 ⚠️ title says 2026 | Social Stream Ninja standalone app; add YouTube (+Shorts)/Twitch/Kick/TikTok by username; customise (hide icons/timestamps/`!`/bots, dark mode, fade top); link changes per tweak; OBS Browser source; featured overlay; ToS/icon discussion | `tutorials-chat/-UCMKNTB2gg-How to Combine Twitch, YouTube & Kick Chat in OBS (2026 Guid.webm` (+ .txt transcript) |
| Add Chat Overlay to YouTube Stream - 3 Methods on OBS | SpycyShark | https://www.youtube.com/watch?v=lOBBIPAy9YQ | 2024-09-12 | YouTube: (1) pop-out URL Browser source + Alt-crop, per-stream URL, no transparency; (2) Custom CSS chat-v2, breakage Aug 2024; (3) StreamElements chat, live-only preview, no custom emotes ⚠️; cache-reset troubleshooting | `tutorials-chat/lOBBIPAy9YQ-Add Chat Overlay to YouTube Stream - 3 Methods on OBS.webm` (+ .txt) |
| HOW TO SET UP ALERTS IN OBS STUDIO 2026 (StreamElements Alerts Tutorial) | Cpaws Music | https://www.youtube.com/watch?v=Hts4LSuHfeg | 2024-01-19 ⚠️ title says 2026 | StreamElements AlertBox end-to-end: overlay 1080p, per-event image/video/sound/layout/text/duration, variations (random %), TTS, Emulate + Preview Live, OBS Browser source 1920×1080, Control audio via OBS vs Desktop Audio echo, top-of-sources rule. Sponsored overlay-pack segment | `tutorials-chat/Hts4LSuHfeg-HOW TO SET UP ALERTS IN OBS STUDIO 2026 (StreamElements Aler.webm` (+ .txt) |
| Add Restream Chat Overlay to Your Stream in OBS Studio - Restream Tutorial | Gauging Gadgets | https://www.youtube.com/watch?v=n4ZP3J_Wn2s | 2020-07-29 ⚠️ old, sponsored | Restream embed URL → OBS Browser source ~600×700; chroma-key blue background ⚠️ superseded by opacity setting; desktop app embed settings (theme, transparency, alignment, hide-after 30–180s); refresh cache after changes; ⚠️ free-plan 15s delay claim unverified now | `tutorials-chat/n4ZP3J_Wn2s-Add Restream Chat Overlay to Your Stream in OBS Studio - Res.webm` (+ .txt) |
| How to Setup & Customize Chat Widgets in StreamElements \| Full Tutorial | fievlystudios | https://www.youtube.com/watch?v=TSCMcOXC0iM | 2026-03-08 | Custom widget install: paste HTML/CSS/JS/Fields into StreamElements Custom Widget editor, size ≥800×800, Emulate test, left-panel customisation, overlay link → OBS Browser 1920×1080. Sparse narration (mostly music) | `tutorials-chat/TSCMcOXC0iM-How to Setup & Customize Chat Widgets in StreamElements ｜ Fu.webm` (+ .txt) |

Searches run (yt-dlp ytsearch): "OBS chat overlay tutorial", "StreamElements chat widget OBS", "add Twitch chat to stream OBS", "Social Stream Ninja chat overlay OBS", "Restream chat OBS setup", "OBS alerts setup StreamElements Streamlabs". 5 tutorials downloaded ≤480p with auto-subs; transcripts cleaned (timestamps/tags stripped, consecutive duplicates removed) as `.txt` beside each video. Note: first download pass hit YouTube HTTP 429 on subtitles for 2 videos; retried with `en-orig` only and succeeded.

### 6. Unverified / gaps

- Current pricing/plan limits for Restream (incl. any free-plan chat delay), Streamlabs Ultra, InstiBot Premium, OWN3D — login/pricing pages not confirmed; do not quote prices from these notes.
- StreamElements Kick/TikTok alert coverage and Streamlabs Chat Box current platform list — secondary/old sources; verify in dashboards.
- Whether StreamElements YouTube chat now previews offline / renders custom emotes (2024 tutorial said no).
- No live test was performed (no accounts/OBS instance in this slice); all steps are from tutorials/docs.

---


# PART 3 — STREAM SERVERS, ENCODERS, AUDIO, MULTISTREAM, PLUGINS, PNGTUBER INTEGRATION


Research slice for Cat, 2026-12-14. Method: YouTube tutorials downloaded (≤480p + auto-subs) into
`tutorials-streaming/` and studied via cleaned transcripts, cross-checked against official
platform/OBS documentation found via web search. Tutorial inventory is at the end (§9).

> ⚠️ **Ageing warning (applies to this whole file):** encoder presets, platform bitrate caps,
> codec support (HEVC/AV1 ingest), and multistream/TOS rules change fast — several changed in
> 2025–2026 alone (YouTube raised recommended H.264 bitrates; Twitch Enhanced Broadcasting /
> 2K / Dual Format; TikTok key access). Treat every number below as "as published when checked,
> Dec 2026" and re-check the platform's own help page before a real broadcast. Where a tutorial
> disagrees with current docs, that is flagged ⚠️.

---

### 1. Linking OBS to a stream server: RTMP/RTMPS ingest

#### 1.1 How it works
- OBS encodes **one** program feed (video + audio) and pushes it over a persistent TCP connection
  to the platform's **ingest server** using **RTMP** (Real-Time Messaging Protocol, originally
  Flash-era, still the lingua franca of live ingest) or **RTMPS** (RTMP over TLS, usually port 443).
  Prefer RTMPS wherever offered — plain RTMP sends your stream key unencrypted.
- The destination is always two parts:
  1. **Server URL** — e.g. `rtmps://a.rtmps.youtube.com/live2`, Twitch's `*.contribute.live-video.net/app`,
     Kick's `rtmps://fa723fc1b171.global-contribute.live-video.net:443/app`.
  2. **Stream key** — a secret token appended as the "stream name" that tells the ingest which
     channel/account the feed belongs to. It is effectively a **password for broadcasting as you**.
- The platform then transcodes (or not — see Twitch below) into the renditions viewers pick,
  segments it (HLS) at keyframe boundaries — which is why the 2-second keyframe rule exists —
  and serves it with some latency (YouTube lets you trade latency vs. stability in Live Control Room).
- In OBS this all lives in **Settings → Stream**: pick a **Service** preset, then either
  **Connect Account (recommended)** (OAuth; OBS fetches the key itself and can add chat / stream-info
  docks) or **Use Stream Key** (paste manually). **Custom…** exposes raw Server + Stream Key +
  optional username/password authentication for any other RTMP endpoint.

#### 1.2 Stream keys: secrecy, leaks, reset
- **Never show a key on stream, in a screenshot, in a scene collection export, or in chat.**
  Anyone holding it can broadcast to your channel until it is reset. OBS has
  *Settings → General → Hide OBS windows from screen capture* (Windows) to keep Settings out of a
  Display Capture — worth enabling before opening Stream settings on air.
- If a key leaks (shown on stream is the classic accident): **reset it immediately** in the
  platform dashboard (Twitch: Creator Dashboard → Settings → Stream → Reset; Kick: Creator
  Dashboard → Stream URL & Key → Reset; YouTube: Live Control Room stream-key dropdown), then
  update OBS / every multistream target / Restream. The old key stops working.
- Key lifetime differs by platform: Twitch/YouTube/Kick keys are persistent until reset
  (YouTube also supports per-broadcast custom keys; Facebook's standard key is single-use unless
  you enable **Persistent stream key**, and TikTok issues a **new key per LIVE** that expires
  after inactivity — generate it shortly before going live).
- Third-party tools that ask for your key (e.g. TwitchTest, §8) are asking for the real credential —
  only use ones you trust, and reset afterwards if in doubt.

#### 1.3 Service presets in OBS
OBS ships a service list with per-service recommended-settings enforcement (bitrate caps etc.
unless you tick *Ignore streaming service setting recommendations*). The important ones:

| Platform | In OBS list? | How you connect | Notes |
|---|---|---|---|
| **YouTube** | Yes — "YouTube – RTMPS" | Connect Account, or paste key from YouTube Studio → Go live → Stream | Manage Broadcast flow in OBS; unlisted/private test streams possible; generous bitrate (§2.3); always transcodes for all creators |
| **Twitch** | Yes | Connect Account (recommended; unlocks chat/info docks, Bandwidth Test Mode checkbox, Enhanced Broadcasting) or paste key | Server = Auto (nearest ingest) or pick manually; standard ingest is H.264-only, ~6,000 kbps recommended ceiling; transcoding **not guaranteed** for small channels (viewers may only get Source quality) — Enhanced Broadcasting (§2.5) is the fix |
| **Facebook Live** | Yes | Paste key from Live Producer (`facebook.com/live/create` → Streaming software); RTMPS default | 1080p60 max; H.264 + AAC ≤256 kbps; standard key single-use unless Persistent key enabled; account/Page age requirements have applied (check current rules) |
| **Kick** | ⚠️ No preset (as of late-2026 guides) | **Custom…** + Stream URL & Key from Creator Dashboard → Stream URL & Key (revealing them may require a security code) | RTMPS, H.264 only (no HEVC/AV1), CBR required, ≤8,000 kbps, ≤1080p60, keyframe 2 s |
| **TikTok** | ⚠️ No preset | **Custom…** + Server URL & key from LIVE Center / Go LIVE on desktop web — **if your account is granted key access** | See §1.4 — access is the whole problem |
| **Restream.io** | Yes | Connect Account or paste Restream encoder key | Cloud multistream relay, §3 |
| **Custom…** | — | Any RTMP/RTMPS URL + key (+ optional auth) | Self-hosted (nginx-rtmp, Owncast, etc.), Kick, TikTok, less-common platforms, a second YouTube key for vertical, etc. |

Sources: Kick/Facebook setup and limits
(https://livegen.ai/guides/how-to-stream-on-kick , https://space-node.net/blog/kick-streaming-setup-guide-2026 ,
https://livepush.io/blog/facebook-live-from-obs/); Twitch/YouTube connect flow
(https://streamingjet.com/guides/how-to-set-up-obs-for-streaming/ ,
https://nuxtre.com/downloads/guides/obs-recording).

#### 1.4 TikTok key access restrictions ⚠️ (rules change; check your account)
- Going LIVE at all requires **18+** and a follower threshold (TikTok's help says **1,000 followers**,
  varying by region/market).
- A **stream key for external software (OBS) is a second, separate permission** on top of LIVE access.
  TikTok does not publish the criteria; region, account standing/recent suspensions, recent LIVE
  activity, and agency/creator-network membership all reportedly factor in. Having phone LIVE or
  even TikTok LIVE Studio access does **not** prove you have key access.
- If granted, the Server URL + key appear in **LIVE Center** when you set up a LIVE on desktop web;
  paste into OBS **Settings → Stream → Custom…**. A new key is issued per LIVE and expires after
  inactivity, so generate it <1 hour before starting.
- Without a key, the PC route is **TikTok LIVE Studio** (TikTok's own desktop app; login-based, no key,
  vertical-first) — but then OBS scenes/plugins/multistreaming don't apply directly (you'd capture
  into LIVE Studio, or vice versa, with quality/compositing compromises).
- Reported (not on TikTok's own pages, treat as unconfirmed): since mid-2025 third-party-tool
  streams are expected to be majority gaming content or key access can be withdrawn.
Sources: https://streamer.guide/guides/how-to-go-live-on-tiktok ,
https://getmucast.com/guides/tiktok-stream-key/ , https://upstream.so/blog/tiktok-stream-key/ ,
https://space-node.net/blog/tiktok-stream-key-obs-2026 .

#### 1.5 Ingest server selection
- Default **Auto** (Twitch) / the preset's default endpoint is right for almost everyone: the
  platform routes you to a nearby ingest.
- Pick a specific server only when diagnosing: a congested/faulty ingest shows up as dropped frames
  (§8) despite a healthy connection. Tools like **TwitchTest** (r1ch.net) measure bandwidth/RTT/quality
  to each Twitch ingest (needs your stream key — see §1.2 caution); Stream Scheme's tutorial (§9)
  walks through it. ⚠️ Older advice to always hand-pick "the closest server" is mostly obsolete —
  Auto + anycast routing usually beats a stale manual pick; hand-pick to *escape* a bad ingest, then
  consider returning to Auto.
- For Custom endpoints, the server URL is whatever the service gives you — copy it exactly,
  including port/path (`:443/app`), and put **only the key** in the Stream Key field (not the joined URL).

#### 1.6 Bandwidth test mode / testing without going live
- **Twitch:** append `?bandwidthtest=true` to the stream key (or, with account connected, tick
  **Enable Bandwidth Test Mode** in Settings → Stream — the checkbox only appears for the Twitch
  service with a connected account). Start streaming: ingest receives the real feed, **nobody can
  watch, no notifications**, and **Twitch Inspector** (inspector.twitch.tv) shows bitrate/resolution/
  stability. ⚠️ Remove the suffix / untick before the real stream or you'll stream to nobody.
- **YouTube:** create the broadcast as **Unlisted** (or Private) and test with the real key/settings;
  you also get a VOD to review quality afterwards.
- **OBS Auto-Configuration Wizard** (Tools menu) can run its own bandwidth estimate while setting up.
- Kick/Facebook/TikTok have no equivalent public test mode found — test with a short real stream,
  a secondary account, or accept a brief public test. Restream has a test mode (`?test=true` in the
  wizard's handling).
Sources: https://space-node.net/blog/obs-bandwidth-test-streaming-vps-2026 ,
https://restream.io/learn/platforms/how-to-run-test-stream-on-twitch/ ,
https://blog.livereacting.com/how-to-find-twitch-stream-key/ .


---

### 2. Encoder settings

Settings live in **Settings → Output**. **Simple** mode exposes encoder + bitrate + preset and uses
sane defaults (incl. 2 s keyframes); **Advanced** mode splits Streaming / Recording / Audio /
Replay Buffer tabs and unlocks rate control, keyframe interval, B-frames, per-track audio, etc.
Use Advanced for anything in this section.

#### 2.1 Encoder comparison: x264 vs NVENC / AMF / QSV (+ Apple VT)

| Encoder | Runs on | Quality per bitrate | Performance cost | Starting preset | Notes |
|---|---|---|---|---|---|
| **x264** (software H.264) | CPU | Best at slow presets; at `veryfast` roughly comparable to modern NVENC | **High** — competes with the game on a single PC | `veryfast`, profile High, tune none (Kick suggests `zerolatency` ⚠️ niche) | The dual-PC / dedicated-stream-PC choice, or no usable GPU encoder. Slower presets (`faster`→`medium`) cost CPU roughly exponentially for diminishing quality |
| **NVENC** (NVIDIA) | Dedicated block on GeForce GTX 750 Ti+; **Turing (GTX 1650 rev2 / RTX 20) and newer** is where quality jumps | Excellent; H.264 close to x264 `veryfast`–`medium` depending on generation/preset; HEVC/AV1 (RTX 30/40+) much better again | Near-zero game FPS cost (small GPU/compositing cost remains) | **P5 Slow (Good Quality)** default, **P6 Slower** if headroom, Tuning High Quality, Multipass Quarter Resolution, B-frames 2 | Best-supported hardware encoder in OBS. ⚠️ Tutorials naming presets "Quality / Max Quality" predate the P1–P7 naming — map Max Quality≈P7 (rarely worth it), Quality≈P5–P6 |
| **AMF** (AMD HW H.264) | Radeon GPU (RDNA2/RX 6000+ for B-frames; RX 7000+ adds AV1) | Good; historically behind NVENC, much closer on recent cards/drivers | Low | Preset **Quality**, profile High, B-frames 0–2 | ⚠️ Pre-2023 "AMD encoding is bad, use x264" advice is outdated for RDNA2+ — re-test on your card rather than trusting old videos |
| **QuickSync / QSV** (Intel) | Intel iGPU (Haswell+; Arc dGPU adds AV1) | Decent, generally a step behind NVENC at same bitrate | Low (uses iGPU; can be a free second encoder even with a dGPU present, though OBS guidance prefers NVENC/AMF when available) | Target Usage TU4 / Balanced–Quality, profile High | Handy for recording/second output while NVENC streams |
| **Apple VideoToolbox** | Mac (Apple Silicon best) | Good | Low | — | The Mac hardware option; x264 fallback on old Intel Macs |

Codec choice is constrained by the **platform**, not just your GPU: standard Twitch/Kick/Facebook
ingest = **H.264 only**. HEVC/AV1 ingest exists on **YouTube** (recommended bitrates in §2.3) and
via **Twitch Enhanced Broadcasting** (§2.5). ⚠️ Any tutorial saying "just switch to AV1/HEVC for
Twitch/Kick" without Enhanced Broadcasting is wrong for standard ingest.

Sources: https://www.ghacks.net/obs-studio-settings/ ,
https://www.twitchboard.net/guides/obs-encoder-settings/ ,
https://streamer.guide/guides/bitrate-encoder-settings-cheat-sheet ,
https://www.computerheaven.net/blog/video-encoding-hardware-guide-2026/ .

#### 2.2 Universal streaming settings
- **Rate control: CBR** (constant bitrate) for streaming, always. Platforms' ingest/transcode
  pipelines expect a steady rate; VBR spikes cause buffering/drops. (Recording is the opposite —
  constant *quality*, §2.6.)
- **Keyframe interval: 2 seconds**, set explicitly (the field's `0 = auto` is not reliable).
  Twitch/Kick require 2 s; YouTube: "Recommended 2 seconds, do not exceed 4 seconds"; Facebook 2 s
  (max 4). One setting satisfies everyone, including multistreams.
- **Profile: High** (Kick recommends Main ⚠️ — High works in practice on modern decoders, but if
  following Kick's spec literally for a Kick-only stream, Main is what they publish).
- **B-frames: 2** is the common default (NVENC look-ahead can use up to 4). More B-frames = better
  compression, slightly more latency/encoder load.
- **Audio: AAC**, stereo, **48 kHz** sample rate in OBS (match your devices), **128–160 kbps**
  (YouTube recommends 128 kbps stereo / 384 kbps 5.1; Twitch max 160 kbps; Facebook ≤256 kbps,
  recommends 128 kbps @44.1 kHz ⚠️ — 48 kHz/160 kbps is accepted in practice; match the platform
  spec if a strict ingest complains).
- **Bitrate ceiling = min(platform limit, ~75% of your *stable* upload)**. Measure upload at the
  time of day you'll stream, wired if possible; leave headroom for audio (~0.16 Mbps), other
  household traffic, and bitrate wobble. E.g. 6,000 kbps video needs ≳8 Mbps reliable upload.
- **Dynamic bitrate** (Settings → Advanced → Network, beta): OBS lowers bitrate under congestion
  instead of dropping frames. Opinion is split; Stream Scheme's tutorial (§9) argues strongly to
  turn it **off** (spikes can tank quality and cascade). ⚠️ Treat as "test on your connection",
  not gospel either way; note Twitch Enhanced Broadcasting has its own dynamic behaviour.

#### 2.3 Bitrate by resolution / fps / platform

**Twitch (standard ingest)** — published recommendations; no higher limit published for standard
streams, and OBS's Twitch profile caps at these. Exceeding ~6,000 kbps risks viewer buffering
where no transcode is offered. ⚠️ The folk "8,000 kbps hard cap / partners can use 8,000" claim
(incl. in the Stream Scheme tutorial) is **not** in Twitch's current published guidelines — 6,000
is the documented number for 1080p60 standard ingest; higher only via Enhanced Broadcasting/2K.

| Output | Twitch | Kick (max 8,000) | Facebook (OBS profile max) |
|---|---|---|---|
| 1080p60 | 6,000 kbps | up to 8,000 | 9,000 (FB recommends 4,500–9,000) |
| 1080p30 / 720p60 | 4,500 | ~6,000 | 6,000 (1080p30) |
| 720p30 | 3,000 | ~3,000–4,500 | 4,000 (720p30) |

**YouTube** — official table (minimum → **recommended**), notably raised vs. older guides ⚠️
(many tutorials still quote 9,000–12,000 for 1080p60 H.264; current recommendation is 17,000):

| Ingest | H.264 min → recommended | AV1/HEVC min → recommended |
|---|---|---|
| 1080p60 | 6 → **17 Mbps** | 4 → **12 Mbps** |
| 1080p30 | 5 → **14 Mbps** | 4 → **10 Mbps** |
| 720p60 / 720p30 | 3 → **8 Mbps** | 2 → **6 Mbps** |
| 1440p60 | 8 → **34 Mbps** | 6 → **24 Mbps** |
| 4K60 | 14 → **50 Mbps** | 10 → **35 Mbps** |

YouTube always transcodes, so a high ingest bitrate mainly buys a cleaner source for its
re-encode (and a better VOD); it does not force viewers to download 17 Mbps. The constraint is
your upload (keep ~20% free). Practical compromise used by many: 1080p60 H.264 at 9,000–12,000
kbps if upload is limited — above YouTube's minimum, below its recommendation.
Source (official): https://support.google.com/youtube/answer/2853702?hl=en-GB ;
summaries: https://castr.com/blog/best-bitrate-for-youtube/ ,
https://castr.com/blog/twitch-recommended-bitrate/ ,
https://www.switchbladegaming.com/streaming/best-obs-settings-2026/ .

**Multistream implication:** one encode sent everywhere must satisfy the strictest platform —
in practice **6,000 kbps / 1080p60 (or 720p60 @4,500 for fast motion)** if Twitch is included,
even though YouTube alone could take far more. Per-platform encodes (plugin) or transcoding
(Restream add-on) are how you escape that compromise (§3).

**Resolution vs bitrate trade-off:** at a fixed 6,000 kbps, fast-motion gameplay often looks
cleaner at **720p60** (or 936p60, a popular in-between) than bitrate-starved 1080p60; slow/
talking content favours 1080p30. Don't upscale a 720p canvas to 1080p output hoping for quality —
it just wastes bitrate.

#### 2.4 Canvas / output scaling
- **Base (Canvas) Resolution** (Settings → Video) = the scene you compose (usually your monitor,
  1920×1080). **Output (Scaled) Resolution** = what is encoded/sent (and what Virtual Camera sends).
- Downscaling 1080p canvas → 720p output in OBS is normal and cheap; **Downscale Filter: Bicubic**
  (sharper) or **Lanczos** (sharpest, slightly more GPU). Bilinear is softest/cheapest.
- **FPS:** 60 for fast games, 30 for talk/slow content (halves encoder + bitrate pressure).
  Match capture/source fps where possible to avoid judder; 25/50 only for PAL-specific workflows.
- In Advanced Output there's also per-output **Rescale Output** — that's how recording can be
  1080p while stream is 720p (or a multistream target differs), at extra scaling/encode cost.

#### 2.5 Twitch Enhanced Broadcasting (Multitrack Video) ⚠️ newer, evolving
- OBS 30.2+ (32.0+ for 2K/Dual Format), Twitch account connected, Settings → Stream →
  **Enable Enhanced Broadcasting**. Instead of one 6,000 kbps stream + hoping for server transcodes,
  **your GPU encodes 2–5 renditions** (up to 1080p60/6,000 kbps each; total ~1.5–10.5 Mbps fitted
  to your connection) and Twitch serves them as the quality options. Twitch picks the ladder;
  you cap it with *Maximum Streaming Bandwidth* if needed.
- **2K (1440p)** for Affiliates/Partners: HEVC up to ~9,000 kbps + lower renditions; upload
  ~9 Mbps with server-side transcode support, ~20 Mbps without.
- **Dual Format:** horizontal + 1080×1920 vertical (via Aitum Vertical as Additional Canvas, §3.3);
  ~12.5 Mbps upload at 1080p with server-side transcoding.
- Costs: more encoder sessions + more upload than a single stream; benefits: guaranteed quality
  options for viewers, HEVC/2K/vertical access. Check Twitch Inspector after enabling.
Sources: https://mystreamsetup.com/platforms/twitch ,
https://castr.com/blog/twitch-recommended-bitrate/ ,
https://streamer.guide/guides/twitch-dual-format-vertical-video-guide .

#### 2.6 Recording while streaming
- OBS can stream and record simultaneously with **independent settings** (Advanced Output →
  Recording tab). Two choices:
  - **Encoder: "Use stream encoder"** — zero extra encode cost; file = exactly the stream
    (same bitrate/resolution, single audio mix unless tracks configured). Fine for a backup VOD.
  - **Separate encoder** — e.g. NVENC HEVC/AV1 or x264 at constant quality, full canvas resolution,
    multi-track audio. Better editing master; costs a second encode session (NVENC session limits
    on consumer GeForce have historically applied ⚠️ — modern drivers allow several; test).
- **Recording rate control = constant quality**, not CBR: NVENC/AMF **CQP**, QSV **ICQ**, x264 **CRF**,
  roughly **16–23** (start ~20; lower = better/bigger). Keyframe 2 s still sensible for editing/seeking.
- **Format: Hybrid MP4** (Windows/Linux default for new profiles since OBS 32; Hybrid MOV on macOS)
  or **MKV**. Both survive a crash/power cut; plain MP4/MOV can be **unrecoverable** if not finalised
  — ⚠️ never record a long session straight to plain MP4. MKV remuxes losslessly to MP4 via
  File → Remux Recordings. Hybrid MP4 supports H.264/HEVC/AV1 + AAC/Opus/FLAC; Hybrid MOV swaps
  AV1 for ProRes. FLV is legacy (H.264/AAC, single audio track).
- Disk: CQP-20 1080p60 can be tens of GB/hour depending on content — check free space; OBS Stats
  shows it. Record to a fast internal drive, not a nearly-full system disk.
Sources (official): https://obsproject.com/kb/audio-video-formats-guide ,
https://obsproject.com/kb/hybrid-mp4 ; https://www.ghacks.net/obs-studio-settings/ ,
https://www.clyper.io/guides/best-obs-settings-for-recording .

#### 2.7 Replay Buffer
- Advanced Output → **Replay Buffer**: keeps the last N seconds (e.g. 60–240 s) encoded in RAM;
  a hotkey (Settings → Hotkeys → Save Replay) dumps it to a file — instant clips without recording
  everything. Uses the recording encoder settings; RAM cost scales with bitrate×duration
  (CQP recordings can make this large — cap duration/memory in the same tab).
- Start/stop it deliberately (Controls dock / hotkey); forgetting it's on wastes RAM/encoder,
  forgetting it's off loses the clip. It is separate from streaming — works offline too.


---

### 3. Multistreaming (simulcasting)

OBS alone sends **one stream to one service**. Multistreaming = same show to several platforms at
once. Two architectures, with opposite cost profiles:

#### 3.1 Options compared

|  | **Multiple RTMP Outputs plugin** (obs-multi-rtmp) | **Aitum Multistream** (+ Aitum Vertical / Stream Suite) | **Restream.io** (cloud relay) |
|---|---|---|---|
| How | Adds a "Multiple Output" dock; one target per extra platform (server URL + key each), main OBS stream continues as normal | Adds extra outputs managed in Aitum's UI; pairs with Aitum Vertical for a 9:16 canvas/outputs | OBS sends **one** stream to Restream (it's in OBS's service list); Restream's servers copy it to every connected channel |
| Upload from your PC | **Sum of all targets** (each is a separate upload) | Same — sum of all outputs | **One stream**, regardless of platform count |
| Encode cost | Extra encode per target with different settings; **can share the main encoder** when settings match (encode once, upload N times) | Extra encode per output with different settings/resolution | One encode |
| Per-platform settings | Yes — bitrate/encoder/audio tracks per target | Yes, incl. vertical outputs | No by default — everyone gets what you send (must satisfy strictest platform); per-platform transcode is a paid add-on |
| Chat/analytics | None (use each platform / a chat aggregator separately) | None built-in for chat | Combined chat + cross-platform analytics included |
| Cost | Free (open source) | Free core plugins | Free plan = 2 channels (with branding limits ⚠️ check current plan terms); more channels/features paid |
| Failure modes | Your upload/encoder is the bottleneck; one target's bad key/settings fails independently | Same, plus plugin/OBS version compatibility | Extra hop = extra latency + a third party holding your channel connections/keys; plan limits |

Other routes: **Streamlabs Desktop / Meld Studio** build multistreaming in (Streamlabs: >1 landscape
platform needs paid Ultra ⚠️); other cloud relays (Castr, StreamYard, etc.) work like Restream.
Running **two OBS instances** (portable mode) also works but doubles compositing cost and is fiddly —
plugins are cleaner.

Sources: https://restream.io/learn/obs-studio/how-to-multistream-with-obs/ ,
https://restream.io/blog/why-restream-beats-multistreaming-plugins/ (vendor — read critically),
https://mystreamsetup.com/guides/how-to-multistream ,
https://www.hackceleration.com/labs/how-to/stream-to-multiple-platforms .

#### 3.2 Bandwidth / CPU-GPU implications (do the maths first)
- Plugin route upload = Σ(target bitrates + audio). Example: Twitch 6,000 + YouTube 6,000 +
  Kick 6,000 kbps ≈ **18 Mbps + audio + headroom → plan ≳23 Mbps stable upload**. Scott Fichter's
  tutorial (§9) makes the same point with a "2× headroom" rule of thumb ⚠️ (conservative; ~25–30%
  headroom over the sum is the usual planning figure — but his underlying warning is right:
  speed-test at stream time, cable/coax upload varies by time of day).
- Encode cost: sharing one encoder across targets (same resolution/bitrate/codec) costs ~nothing
  extra; each *different* encode (e.g. 1080p60 Twitch + 720p30 Facebook + 1080×1920 TikTok) is a
  full extra encoder session. NVENC handles a few sessions on modern cards; x264 multistreaming
  multiplies CPU load — generally avoid.
- Vertical + horizontal = two canvases composited **and** encoded; 1080×1920 has as many pixels as
  1920×1080, so budget it as a second full stream.
- Rehearse with **all outputs running** and watch Stats (§8) before a real multistream.

#### 3.3 Vertical / dual-format
- **Aitum Vertical** (free plugin): second 9:16 canvas (1080×1920 or 720×1280) with its own scenes
  (linkable to horizontal scenes), its own stream output and recording. One vertical destination
  works with Vertical alone; several vertical destinations need Aitum Multistream as well.
  ⚠️ Don't stack Aitum Stream Suite on top of the individual plugins without backing up profile/
  scene collection first.
- Platform routes: TikTok (key, §1.4), YouTube vertical (second stream key; can't add vertical
  after the stream starts), Twitch Dual Format (§2.5, no second key), Instagram (key access varies).
Sources: https://space-node.net/blog/vertical-live-streaming-obs-aitum-2026 ,
https://yostream.io/tutorials/stream-horizontal-and-vertical-videos-together-on-youtube/ ,
https://forgepc.co.uk/how-to/how-to-stream-vertical-video-obs .

#### 3.4 Platform TOS / exclusivity ⚠️⚠️ (rules change — re-check before relying on this)
- **Twitch:** simulcasting was banned for Partners (exclusivity) and restricted for Affiliates
  until **Oct 2023**, when Twitch lifted it for everyone including monetised streamers. Current
  **Simulcasting Guidelines** (in Twitch TOS §11) impose conditions: (1) **quality parity** — the
  Twitch experience (video quality, chat engagement) must be at least as good as elsewhere;
  (2) **don't direct viewers off Twitch** — no links to the other platforms' streams in Twitch
  chat/on the Twitch broadcast; (3) **no combined-activity overlays** (e.g. merged chat from other
  platforms shown on the Twitch video) — ⚠️ in early 2026 Twitch publicly said it would stop
  *enforcing* the combined-chat rule, but the written guideline had not been rewritten when last
  checked, and you're still responsible for third-party chat content appearing on your Twitch
  stream. Separately negotiated exclusivity contracts still override the general permission.
- **YouTube / Kick / Facebook:** no general simulcast ban found in current guidance; YouTube even
  documents multi-platform workflows. Individual partner/programme agreements can differ.
- **TikTok:** key access itself is the gate (§1.4); off-platform redirect behaviour can jeopardise
  LIVE access.
- Practical reading: multistreaming Twitch+YouTube+Kick is currently allowed for a typical
  Affiliate/Partner, provided Twitch gets equal quality, you don't advertise the other streams
  *on* Twitch, and you think carefully before showing merged chat on the Twitch feed. Verify
  against Twitch's current Simulcasting Guidelines before a monetised broadcast.
Sources: https://restream.io/blog/twitch-multistreaming-rules-explained/ ,
https://streamhouse.co/blog/twitch-simulcasting-rules-multistream ,
https://sleipnir.tv/guides/is-multistreaming-against-twitch-tos ,
https://gamingpcsi.com/how-to-multistream-twitch-youtube/ .

---

### 4. Virtual Camera, NDI/Teleport, WebSocket

#### 4.1 Virtual Camera output
- Built into OBS (Windows since 26.0; macOS/Linux followed) — no plugin download. **Controls dock →
  Start Virtual Camera**; the gear beside it chooses what it shows: **Program** (default), Preview
  (Studio Mode), a specific **Scene**, or a single **Source**.
- Other apps then see **"OBS Virtual Camera"** as a webcam: Discord (User Settings → Voice & Video →
  Camera), Zoom, Teams, Meet, browsers, TikTok LIVE Studio, another OBS instance, etc. Start the
  virtual camera **before** opening the target app; if it's missing from the list, fully quit and
  reopen that app.
- It sends OBS's **Output (Scaled) Resolution + fps** (Settings → Video), not the canvas size.
  1280×720@30 is plenty for calls; 1080p60 costs GPU/CPU for little benefit in Discord.
- ⚠️ **Video only — no audio.** Camera and microphone are separate OS pipelines. Routes for sound:
  1. Just use your real mic in Discord (simplest; OBS audio sources won't be heard).
  2. **Virtual audio cable** (VB-Audio Cable on Windows, BlackHole on macOS): OBS Settings → Audio →
     Monitoring Device = cable input; set sources to *Monitor and Output* in Advanced Audio
     Properties; select cable output as Discord's microphone. Disable Discord noise suppression
     (Krisp/RNNoise) or it will eat game/music audio as "non-speech".
  3. **Windowed Projector trick** (myRAYgame tutorial, §9): right-click preview → Windowed
     Projector (Preview), then Discord **Go Live / screen-share that window** with Share Audio —
     Discord captures the projector window's audio. No extra apps; but it's a screen share, not a
     camera tile, and feedback-loop care is needed (application audio capture + a "dead" monitoring
     output so friends don't hear themselves).
- Platform quirks: macOS may require approving a camera system extension; Linux needs the
  **v4l2loopback** kernel module; Windows registers a DirectShow device at install (admin once).
Sources: https://www.fakecam.net/articles/obs-virtual-camera ,
https://forgepc.co.uk/how-to/how-to-use-obs-virtual-camera ,
https://store.hollyland.com/apps/arenza/blogs/creator-hub/obs-virtual-camera-audio ,
https://www.hollyland.com/blog/topics/stream-obs-to-discord-with-sound .

#### 4.2 NDI (DistroAV) & Teleport — multi-PC
- **NDI** (Vizrt's Network Device Interface) sends video+audio between machines over the LAN.
  In OBS it's the **DistroAV** plugin (formerly obs-ndi) + the **NDI Runtime** on every machine:
  - **NDI Source** — receive another PC/device as a source;
  - **NDI Output** — send OBS program (and optionally preview);
  - **NDI Output filter** — send one source/scene.
  - **NDI Screen Capture** (NDI Tools) sends a desktop without OBS on the sender.
- Classic use: **dual-PC streaming** — gaming PC sends its feed via NDI, streaming PC receives and
  encodes, keeping encode load off the gaming PC (alternative: capture card). Full NDI 1080p60 is
  ~100–150 Mbps on the LAN — **wired gigabit Ethernet**, same subnet, firewall allowances; Wi-Fi
  is asking for trouble. Any number of receivers can watch one NDI source (studio/production use).
- **OBS Teleport** is an open-source, NDI-*like* alternative: OBS-to-OBS scene/source transfer over
  LAN with multicast discovery, no NDI SDK/licence, but **not NDI-compatible** (can't talk to NDI
  cameras/apps) and assumes gigabit LAN + permissive firewalls. Choose DistroAV for ecosystem
  compatibility, Teleport for a pure OBS-to-OBS open stack.
Sources: https://obs-versions.com/blog/obs-ndi-plugin-guide ,
https://dualan.app/blog/ndi-alternative , https://hysenlabs.com/projects/fzwoch-obs-teleport .

#### 4.3 OBS WebSocket API / remote control
- Built into OBS **28+** (obs-websocket 5.x; ⚠️ old tutorials show the separate 4.x plugin on
  port 4444 — incompatible). Enable in **Tools → WebSocket Server Settings**; default port **4455**,
  authentication on with a generated password (**Show Connect Info** shows IP/port/password + QR).
- Clients: phone/tablet remotes, Stream Deck, Streamer.bot, Touch Portal, scripts/automation,
  browser-source tools that read OBS state (some PNGtuber browser tools read the mic meter via
  WebSocket). Full API: scene/source switching, start/stop stream/record/virtual camera, volume,
  filters, events.
- Security: it's **unencrypted with one shared password, designed for a trusted LAN**. Keep auth on,
  keep the password private (anyone with it can start/stop your stream), **never port-forward 4455
  to the internet** — use a VPN if you truly need remote access.
Sources: https://gameclip.io/blog/obs-websocket ,
https://forgepc.co.uk/how-to/how-to-control-obs-remotely-websocket ,
https://streamerosai.com/blog/obs-websocket-setup-guide .


---

### 5. Audio

#### 5.1 Mixer, levels, monitoring
- Every audio-bearing source gets a channel in the **Audio Mixer** dock (fader, mute, meter,
  balance). Global devices (Mic/Aux, Desktop Audio) are set in Settings → Audio; per-scene
  **Audio Input/Output Capture** and **Application Audio Capture** (Windows) sources give finer
  control (separate game / Discord / music / alerts — prerequisite for ducking, multi-track
  recording, and VOD track below).
- Levels: set hardware/interface gain first so normal speech peaks in the **upper yellow**
  (roughly −15…−10 dBFS average peaks), loud moments touching low red, never 0 dBFS (clipping
  before OBS can't be fixed by filters). Game/desktop lower in yellow, music/alerts in green.
  Sample rate **48 kHz** everywhere (OBS + Windows device settings) to avoid resampling drift.
- **Monitoring:** Settings → Audio → Advanced → Monitoring Device (your headphones — always
  headphones, never speakers, or feedback/echo). Per source in **Advanced Audio Properties**
  (mixer gear icon): *Monitor Off* / *Monitor Only (mute output)* / *Monitor and Output*
  (renamed *Monitoring Enabled* in newer OBS ⚠️). Monitor your mic while tuning filters, then
  usually turn it off for the show (delay is distracting). Monitoring is also the mechanism
  abused for virtual-cable routing (§4.1).

#### 5.2 Filters (per source, run top → bottom; order matters)
Built-in audio filters: Noise Suppression, Noise Gate, Expander, Compressor, Upward Compressor
(OBS 29+), 3-Band Equalizer (29+), Gain, Limiter, Invert Polarity, VST 2.x plugins.
A sensible voice chain (synthesis of OBS KB defaults + Brandon | Darkened Cyrus tutorial, §9):

1. **Noise Suppression** — removes steady noise (fan/hiss). **RNNoise** (default, AI-based, higher
   quality, more CPU) or Speex (adjustable level, default −30 dB, lighter, harsher). Won't rescue a
   loud room; strong suppression eats voice quality and keyboard transients only partly — mic
   placement/gain first. (NVIDIA Broadcast / Krisp are external alternatives, hardware/app-specific.)
2. **Noise Gate *or* Expander** (not both) — silences/attenuates between speech.
   Gate: hard on/off (defaults close −32 dB, open −26 dB, attack 25 ms, hold 200 ms, release 150 ms);
   can chop soft word-endings. Expander: gradual ratio-based reduction below threshold
   (default 2:1 @ −40 dB; tutorial uses ~3–4:1) — usually more natural for streaming.
   Tune thresholds against *your* noise floor and quietest speech, by ear.
3. **3-Band EQ** — small cuts/boosts (tutorial: highs +3, mids −3, lows +3 dB on an SM7B ⚠️
   mic-specific; condenser mics will want different, often less bass). Subjective — monitor.
4. **Compressor** — evens loud/quiet (defaults ratio 10:1, threshold −18 dB, attack 6 ms,
   release 60 ms ⚠️ 10:1 is strong; 3:1–4:1 with threshold ≈−18…−25 dB and +4…6 dB output/makeup
   gain is the common voice starting point). Also the ducking tool (§5.3).
5. **Limiter — always last** — ceiling against clipping (default threshold −6 dB; tutorial uses
   −1 dB relying on the compressor ⚠️; −3…−6 dB is the safer general recommendation).

⚠️ Filter order is debated (some chains put suppression after EQ/compression). The invariant:
clean → shape → protect peaks last, and never put a compressor *before* a gate (it squeezes voice
and room noise together so the gate can't tell them apart).
Sources: https://obsproject.com/kb/compressor-filter ,
https://tunedmic.com/blog/obs-mic-filters , https://streamgearlab.com/guides/reduce-background-noise-in-obs/ ,
https://streambrothers.com/guides/improve-live-stream-audio .

#### 5.3 Ducking (sidechain compression)
- Put a **Compressor on the background source** (music/game/desktop — *not* the mic) and set its
  **Sidechain/Ducking Source = your microphone**. Music dips while you speak, returns after.
- OBS KB starting point: **Ratio 32:1, Threshold −36 dB, Attack 100 ms, Release 600 ms,
  Output Gain 0 dB**. Threshold controls depth; attack/release control dip/recovery speed.
  Requires music/game and mic as **separate sources**; a muted mic sends silence to the sidechain
  (ducking stops). Don't duck when the music *is* the programme (concert/choir).
Source (official): https://obsproject.com/kb/compressor-filter .

#### 5.4 Multi-track recording & Twitch VOD track
- OBS records up to **6 audio tracks** in one file (Advanced Output → Recording → Audio Track
  checkboxes; assign sources to tracks in Advanced Audio Properties). Convention: **Track 1 = full
  mix** (what players/stream hear), Tracks 2–6 = isolated mic / game / music / Discord / alerts
  for editing (rebalance, remove a copyrighted song, cut a cough). Needs MKV/Hybrid MP4 (§2.6);
  most players only play one track at a time, hence Track 1 = mix.
- **Twitch VOD Track:** with Twitch account connected, Advanced Output → Streaming →
  *Enable Twitch VOD Track* sends a **second audio track (Track 2) that only the saved VOD gets** —
  classic use: music on Track 1 (live) but excluded from Track 2, so the VOD is music-free and
  avoids muting/DMCA issues. ⚠️ It does **not** protect the live broadcast itself from copyright
  claims (Stream Scheme tutorial makes this point), and it repurposes Track 2 in recordings —
  plan track assignments around it.
Sources: https://auth.thenicolerojas.com/en/guides/obs-audio-tracks-copyright-free-vod/ ,
https://aquaedits.com/guides/obs-recording-settings-for-editing/ .

#### 5.5 Sync offset
- Cameras/capture cards add video latency (USB webcam ~80–150 ms, HDMI capture ~120–250 ms,
  NDI/wireless more) while mics are near-instant → voice arrives **before** lips move.
  Fix: Advanced Audio Properties → **Sync Offset (ms)** on the mic: **positive value delays audio**.
  Measure with a clap test recording (frame where hands meet vs. waveform spike; 16.7 ms/frame
  @60 fps, 33.3 ms @30 fps), adjust, re-test. If audio is *late* instead, negative offset (limited
  support) or delay the video source (Render Delay / Video Delay (Async) filter).
- Drift over time (starts synced, wanders) is a different fault: sample-rate mismatch
  (44.1 vs 48 kHz), device timestamps, Bluetooth audio. Match 48 kHz everywhere, prefer wired.
Sources: https://eztoolset.com/obs-audio-out-of-sync-how-to-fix-it-with-sync-offset/ ,
https://www.simpletechsolve.com/2025/12/obs-studio-microphone-sync-offset-guide.html .

---

### 6. Plugins relevant to PNGtuber / VTuber workflows

Install plugins only from the OBS forum/GitHub releases, matching your OBS version; restart OBS
after installing (a plugin not appearing is usually a version/folder mismatch — OBS 32/33 changed
plugin folder structure ⚠️, so old install instructions may put files in the wrong place).

| Plugin / feature | What it does for a PNGtuber |
|---|---|
| **Browser Source** (built-in) | The integration point for web-based avatars/widgets: Discord Reactive Images (§7.3), alerts, chat overlays, StreamElements/Streamlabs widgets. Transparent background native; set width/height to the widget's design size; treat widget URLs as secrets (they often embed tokens) |
| **Virtual Camera** (built-in, §4.1) | Sends the composited scene (avatar included) into Discord/Zoom/TikTok LIVE Studio as a webcam |
| **Image Reaction** (Exeldro) | In-OBS PNGtuber: a source that swaps/shows images based on a mic's audio level — no external app. ⚠️ Ageing/unmaintained-looking in some listings; test against current OBS, or use Move's audio-reactive filters / Advanced Scene Switcher audio conditions as the modern equivalent |
| **Move** (formerly Move Transition, Exeldro) | Animates sources between scenes (avatar slides/shrinks to corner), hotkey-driven source moves, audio-driven movement/visualisation filters — idle bobbing, talk bounce, expression toggles with Streamer.bot/redeems |
| **Source Clone** (Exeldro) | Clones a source so the clone can carry different filters/transform — e.g. same avatar big in Just-Chatting and small-with-outline in gameplay, or expression variants, without duplicating capture |
| **Advanced Scene Switcher** | Automation: switch scenes/sources on audio level, window, timer, hotkey sequences — expression/state automation |
| **Aitum Vertical / Multistream** (§3) | Vertical canvas + extra outputs for TikTok/Shorts alongside the main stream |
| **Multiple RTMP Outputs** (§3) | Extra platform targets from one OBS |
| **DistroAV (NDI) / Teleport** (§4.2) | Avatar/app on a second PC into the streaming PC |
| **obs-shaderfilter / Background Removal** etc. | Effects, chroma-adjacent cleanup, webcam background removal if mixing real cam + avatar |

Sources: https://obsguides.com/useful-obs-plugins/ , https://pixvt.com/tools/ ,
https://buypngtuber.com/guides/obs-pngtuber-setup-2026 ,
https://pngtubermaker.net/pngtuber-obs .

---

### 7. How PNGtuber apps integrate with OBS

Context from Cat's earlier research: **MOZ-3 Anime Studio** (pitch-triggered PNGtuber, Windows),
**Discord Reactive Images by FugiTech** (voice-state, browser source), **PRISM Live** (mobile PNGtuber).

#### 7.1 Window/Game capture + chroma key (MOZ-3 and most desktop apps)
- Desktop PNGtuber apps (MOZ-3, veadotube mini, PNGTuber Plus…) animate in their own window;
  OBS captures that window. Two transparency routes, in order of preference:
  1. **True transparency:** **Game Capture → Capture specific window + Allow Transparency**
     (Windows/Linux; Vela's veadotube tutorial, §9, uses exactly this) or **Spout2 Capture**
     (Windows, if the app offers a Spout server — veadotube/VTube Studio class apps) /
     Syphon (macOS). No keying, clean edges, soft shadows survive.
  2. **Chroma key:** set a solid background colour in the app (green/blue/magenta — pick one
     **absent from the character**; Vela's tutorial shows green eating a clover, magenta fading
     red line-art, blue eating the character), add **Window Capture**, then Filters → **Chroma Key**
     matched to that colour; tune Similarity/Smoothness/spill reduction gently (cranking Similarity
     eats edges and pastel art). Window Capture itself does **not** pass alpha — without keying
     you get a coloured/black box.
- Capture hygiene: capture method "Windows 10 (1903 and up)" if BitBlt gives a black window;
  keep the app window un-minimised and a stable size (resizing the app window rescales the avatar);
  align all expression images on the same canvas size/position or the avatar jumps between states.
- MOZ-3 specifically (pitch-triggered): the OBS side is the same capture+key/transparent route;
  the pitch detection happens in MOZ-3 listening to the mic, so OBS mic filters do **not** affect
  triggering (and vice versa) — set thresholds in MOZ-3, and be aware both apps need mic access.
Sources: https://getpng.app/guides/what-is-a-pngtuber ,
https://shapeweld.com/guides/pngtuber-in-obs ,
https://pngtuber.org/pngtuber-not-showing-in-obs?utm_source=itch .

#### 7.2 Transparent browser-source avatars
- Web PNGtuber tools give you a URL; add as **Browser Source** — background is already transparent,
  no capture, no keying, resolution-independent positioning. Some read the mic via OBS WebSocket
  (§4.3) instead of Discord voice state. Keep the URL private; untick "Shutdown source when not
  visible" if the avatar must stay warm across scenes.

#### 7.3 Discord Reactive Images (FugiTech)
- Flow: log in at Reactive by FugiTech with Discord → upload **inactive** and **speaking** images →
  copy the **Individual Browser Source** link → OBS **Browser Source** with that URL → join the
  Discord voice channel (the avatar reacts to Discord **voice activity state**, not raw mic level —
  so it follows Discord's own VAD/push-to-talk and only works while you're in voice).
- To show it *in Discord* (not just on stream): OBS **Start Virtual Camera** → Discord camera =
  OBS Virtual Camera (§4.1). To show it on Twitch/YouTube: it's just a source in your scene.
- Treat the browser-source URL as a credential (don't show it on stream / in scene exports);
  if the avatar is blank, check you're in a voice channel, the full URL pasted, and refresh the source.
Sources: https://www.digitalcitizen.life/discord-reactive-images-guide/ ,
https://techpp.com/2022/09/13/discord-reactive-images-guide/ ,
https://androidexperto.com/how-to-use-discord-reactive-images-as-a-pngtuber/ .

#### 7.4 PRISM Live (mobile) → PC/OBS route, briefly
- PRISM Live's PNGtuber/avatar features live in the mobile app (there is also PRISM Live Studio
  for PC, a separate OBS-based broadcaster ⚠️ — don't confuse the two). To get a mobile PRISM
  avatar into OBS on PC: mirror/capture the phone (capture card via HDMI adapter, or a mirroring
  app/window capture), then crop + chroma-key if the app presents a solid background, or capture
  the full phone frame as a deliberate "phone cam" element. Expect extra latency, phone UI/notch
  cropping work, and no true transparency — it is a capture workaround, not an integration.
  If the goal is streaming *from* the phone, PRISM multistreams natively and OBS isn't needed.

#### 7.5 Choosing a route (summary)
| Route | Trigger | Transparency | Needs | Best for |
|---|---|---|---|---|
| Desktop app + Game Capture/Spout2 | Mic level/pitch in app | True alpha | App running, window managed | MOZ-3 / veadotube on stream |
| Desktop app + Window Capture + Chroma Key | Mic level/pitch in app | Keyed | Solid bg colour not in art | Apps without alpha/Spout |
| Browser Source (FugiTech Reactive) | Discord voice state | True alpha | Discord voice channel + URL | Discord calls + stream overlay |
| Browser Source (web PNGtuber) | Mic via WebSocket/browser | True alpha | URL (+ WebSocket on) | Zero-install avatar |
| In-OBS (Image Reaction / Move audio filter) | OBS mic level | True alpha (PNGs) | Plugin | No external app, full OBS control |
| OBS Virtual Camera → Discord | (output side) | n/a | Virtual camera started first | Showing any of the above in Discord |

---

### 8. Troubleshooting: Stats window & audio desync

**View → Stats** (dock it during tests/streams). Three different frame-loss counters, three
different causes — "dropped frames" colloquially covers all of them, which misleads diagnosis
(Stream Scheme tutorial, §9, is built around this distinction):

| Counter | Stage that failed | Cause | Fixes |
|---|---|---|---|
| **Dropped frames (network)** | Encoded frame couldn't be sent; send buffer full | Upload saturated/unstable, bad ingest, Wi-Fi, ISP fault | Lower bitrate (or resolution/fps), wired Ethernet, test with bandwidth-test mode + Twitch Inspector, try another ingest server, check nothing else is uploading; speed tests alone don't prove sustained upload — TwitchTest/Inspector do |
| **Skipped frames due to encoding lag** ("Encoding overloaded" warning) | Encoder couldn't finish a frame in time (16.7 ms @60 fps) | CPU overload (x264) or GPU encoder overload (preset too slow, too many sessions: stream+record+multistream+vertical) | Faster preset (NVENC P6→P5/P4, x264 veryfast→superfast), switch x264→hardware encoder, lower output res/fps, drop extra outputs, disable look-ahead/psycho-visual tuning/multipass |
| **Frames missed due to rendering lag** | OBS couldn't composite the scene in time | GPU maxed by game + OBS compositing (many/large sources, browser sources, filters), capture method | Cap game fps, lower game settings, run OBS as admin (Windows GPU priority, Game Mode on), reduce canvas/sources, lower webcam res, close GPU-heavy apps |

Also in Stats: CPU usage, memory, disk space, average frame render time, stream bitrate graph.
Correlate with Task Manager (which process eats CPU/GPU) before changing settings; change one
thing at a time and re-test (bandwidth-test mode / unlisted stream, §1.6).
Sources: https://OBSProject.com/forum/threads/what-does-exact-meaning-of-dropped-frames-and-how-it-is-calculated.184013/ ,
https://obsproject.com/forum/resources/status-indicators-and-what-they-mean.957/ .

**Audio desync:** constant offset → Sync Offset/clap test (§5.5). Growing drift → sample-rate
mismatch / Bluetooth / device timestamps. Echo/feedback → monitoring through speakers, or Discord
audio captured twice (desktop + application capture), or virtual-cable loop (§4.1). Avatar mouth
out of sync with voice → the PNGtuber app's own threshold/delay settings and capture latency;
browser-source (FugiTech) follows Discord VAD, which has its own hangover — it will never be
frame-exact lip sync, and that's expected.

**Stream won't start / platform rejects it:** wrong/expired key (TikTok/Facebook single-use),
keyframe interval not 2 s, bitrate above platform cap, HEVC/AV1 to an H.264-only ingest,
VBR instead of CBR, resolution/fps above platform max, `?bandwidthtest=true` left on (Twitch:
streams "successfully" to nobody), Enhanced Broadcasting left enabled after switching service ⚠️.


---

### 9. Tutorial inventory

Downloaded 2026-12-14 with yt-dlp (`bestvideo[height<=480]+bestaudio/best[height<=480]`,
auto-subs `en.*`) into `~/workspace/obs-research/tutorials-streaming/`. Transcripts were cleaned
(VTT timestamps/tags stripped, duplicate lines removed) to `*.clean.txt` beside each video and
studied from those; `*.info.json` holds full metadata. Search queries used: "OBS stream settings
YouTube Twitch bitrate encoder", "OBS NVENC vs x264 settings", "OBS multistream multiple RTMP",
"OBS virtual camera Discord", "OBS audio filters noise suppression compressor",
"OBS dropped frames fix", plus PNGtuber/Restream/NDI/WebSocket/ducking variants.

| # | Title | Channel | Date | URL | What it covers | Local file |
|---|---|---|---|---|---|---|
| 1 | How To FIX Your Laggy Twitch Stream (Best Encoder, Bitrate Settings, And More) | Stream Scheme | 2024-02-26 | https://www.youtube.com/watch?v=RIgjNIh0b4g | Stats panel diagnosis (dropped vs skipped vs lagged frames), canvas/output, Twitch vs YouTube bitrates, NVENC/x264/AV1 choice, CBR, Twitch bandwidth test mode + unlisted YouTube test, TwitchTest ingest selection, dynamic-bitrate warning | `RIgjNIh0b4g-How To FIX Your Laggy Twitch Stream (Best Encoder, Bitrate S.mp4` (854×480) + `.clean.txt` |
| 2 | Multiple RTMP Outputs Plugin For OBS - Unlimited Connections With Conditions | Scott Fichter | 2021-11-30 | https://www.youtube.com/watch?v=79a3iUyvVJ4 | obs-multi-rtmp install, unlimited targets, upload-bandwidth maths for multistreaming, per-target encoder settings vs shared OBS settings, keyframe 2 s, 4,500 kbps common-denominator example | `79a3iUyvVJ4-Multiple RTMP Outputs Plugin For OBS - Unlimited Connections.mp4` (640×360) + `.clean.txt` |
| 3 | The Only OBS Audio Filters You Actually Need (And The Settings I Use) | Brandon \| Darkened Cyrus | 2026-04-29 | https://www.youtube.com/watch?v=F2Bon9Qk_fw | Monitoring setup, true-peak meter, signal chain: expander (vs gate) → compressor 4:1/−25 dB/+~5 dB → 3-band EQ → RNNoise suppression → limiter; ducking pointer | `F2Bon9Qk_fw-The Only OBS Audio Filters You Actually Need (And The Settin.mp4` (854×480) + `.clean.txt` |
| 4 | How to be a pngtuber \|\| Veadotube mini Step by Step Tutorial And Setup in OBS Studio | Vela | 2023-03-30 | https://www.youtube.com/watch?v=x0Q0jJxt-KM | veadotube mini states/expressions/blinking, background colours vs chroma-key pitfalls, mic sensitivity/delay, OBS Game Capture specific window + Allow Transparency | `x0Q0jJxt-KM-How to be a pngtuber ｜｜ Veadotube mini Step by Step Tutorial.mp4` (854×480) + `.clean.txt` |
| 5 | OBS 7 New NVENC Presets Quality Comparison (BONUS! with x264 comparison) | wrywndp | 2023-02-23 | https://www.youtube.com/watch?v=Po0StP1HAKo | Visual comparison (no narration/subtitles) of NVENC P1–P7 vs x264 medium, GTA V benchmark, CBR 3,000 kbps deliberately low to expose preset differences, RTX 2070 Super | `Po0StP1HAKo-OBS 7 New NVENC Presets Quality Comparison (BONUS! with x264.mp4` (854×480, no `.clean.txt` — no subs exist) |
| 6 | How to stream OBS with audio to Discord (Working in 2025) | myRAYgame - Disk 2 | 2024-01-13 | https://www.youtube.com/watch?v=l-P8wCV8hIU | OBS audio into Discord without extra apps: monitoring device = "dead" output, Application Audio Capture, Monitor and Output, Windowed Projector (Preview) shared via Discord Go Live | `l-P8wCV8hIU-How to stream OBS with audio to Discord (Working in 2025).mp4` (854×480) + `.clean.txt` |

#### Outdated / caution flags per tutorial ⚠️
- **#1 Stream Scheme (2024):** "Twitch soft-capped 6,000 / hard-capped 8,000" — 8,000 is not in
  Twitch's current published standard-ingest guidance (§2.3); YouTube 12,000 kbps @1080p60 is now
  *below* YouTube's 17,000 recommended (still above its 6,000 minimum); "Twitch only transcodes
  for big creators" predates Enhanced Broadcasting (§2.5); AV1 section was tentative even then;
  dynamic-bitrate stance is opinion, test on your connection. Stats-panel diagnosis remains excellent.
- **#2 Scott Fichter (2021):** oldest here. "NVENC (new)"/"Max Quality" preset names predate P1–P7;
  install paths and the "targets lost on shutdown" bug may not match current plugin/OBS versions;
  his antivirus flagging the plugin `.exe` was his machine in 2021 — download only from the official
  GitHub/OBS forum and scan, don't treat the video as a verdict on current builds; Facebook B-frames=3
  detail and 4,500 kbps example are era-specific; "2× upload headroom" is conservative (§3.2).
  Core concept (sum of bitrates, shared vs per-target encoder) still correct.
- **#3 Brandon (2026):** current. Cautions are scope, not age: EQ values are for his SM7B,
  limiter at −1 dB assumes his compressor settings (general advice −3…−6 dB, §5.2), noise
  suppression placed late in his chain is a preference — other chains put it first.
- **#4 Vela (2023):** description itself links an updated 2026 veadotube tutorial — check that for
  current UI. Game Capture + Allow Transparency route and chroma-colour pitfalls remain valid.
- **#5 wrywndp (2023):** P1–P7 naming/methodology still instructive, but it's a Turing-generation
  card (RTX 2070 Super) at a deliberately starved 3,000 kbps; quality gaps at real streaming
  bitrates on RTX 30/40/50 will differ. No subtitles/narration — studied via description/chapters;
  the local 480p copy cannot show the quality differences (original is meant to be watched in 4K).
- **#6 myRAYgame (2024, retitled "Working in 2025"):** "Application Audio Capture (Beta)" naming
  and menu labels have since changed; projector-share trick still works in principle but is a
  screen share, not Virtual Camera (§4.1) — virtual-cable route is more robust for regular use.

#### Key web sources (official first)
- YouTube live encoder settings (official): https://support.google.com/youtube/answer/2853702?hl=en-GB
- OBS KB — Compressor/ducking: https://obsproject.com/kb/compressor-filter
- OBS KB — Formats: https://obsproject.com/kb/audio-video-formats-guide · Hybrid MP4: https://obsproject.com/kb/hybrid-mp4
- OBS forums — Stats/dropped frames: https://OBSProject.com/forum/threads/what-does-exact-meaning-of-dropped-frames-and-how-it-is-calculated.184013/ · https://obsproject.com/forum/resources/status-indicators-and-what-they-mean.957/
- Restream multistream comparison (vendor): https://restream.io/learn/obs-studio/how-to-multistream-with-obs/
- Twitch simulcasting rules summaries: https://restream.io/blog/twitch-multistreaming-rules-explained/ · https://streamhouse.co/blog/twitch-simulcasting-rules-multistream
- TikTok key access: https://streamer.guide/guides/how-to-go-live-on-tiktok · https://getmucast.com/guides/tiktok-stream-key/
- Encoder/bitrate syntheses checked Dec 2026: https://www.ghacks.net/obs-studio-settings/ · https://castr.com/blog/twitch-recommended-bitrate/ · https://streamer.guide/guides/bitrate-encoder-settings-cheat-sheet

---
