# PRISM Live Studio (NAVER) — PC app, CONNECT / PRISM Lens, account/channel, technical

Researched 2026-12-14. Companion to `~/workspace/pngtuber-research/notes-prism.md` (PNGtuber-only).
Official sources first: prismlive.com desktop/plus/lens, guide.prismlive.com (enumerated via
https://guide.prismlive.com/llms.txt — sections: Mobile, DESKTOP [new/V6], Desktop Classic, LENS,
PRISM PLUS & Credits, LEGAL), PRISM Medium, app-store listings. Non-official claims are labelled
**(non-official)**. ⚠️ = unverified, conflicting, or likely outdated — do not treat as fact.

## TL;DR / verification of prior notes

- **Confirmed:** Desktop **Classic** = Windows + macOS (Apple Silicon only); new **Version 6** =
  Windows only, OBS layout/workflow/plugins, macOS "coming soon" (use Classic on Mac). The two
  cannot be installed together; installing V6 removes Classic (reinstallable from website).
  https://prismlive.com/en_us/desktop.html
- **Confirmed, extended:** No native PNGtuber/VTuber avatar *creator* on PC in either version.
  PC routes are (a) phone avatar via CONNECT → Mobile source (V6) / PRISM Lens (Classic/OBS),
  green background + Chroma Key filter; (b) external VTuber app via Spout2 Capture (VSeeFace,
  VTube Studio, Warudo named officially) or window/game capture.
  https://guide.prismlive.com/desktop/guides/sources/mobile-connect-source.md ·
  https://guide.prismlive.com/desktop-classic/guides/getting-started-with-prism-desktop-classic.md
- **New since prior notes / important:** In **V6 you no longer need the separate PRISM Lens app**
  for phone connect or face effects — Mobile is a built-in source and Lens is a built-in filter.
  The standalone Lens app remains the route into **OBS / Zoom / other programs** and into Classic.
  https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop/switching-from-prism-desktop-classic.md
- **Free vs Plus:** Basic free = 1 streaming channel, ads/watermark/outro; Plus $9.99/mo or
  $79.99/yr, 2-week trial, one sub covers Desktop+Mobile+Lens, multistream to 6, removes
  ads/watermark/outro. Subscribe/manage only via mobile in-app purchase (Apple/Google).
  https://prismlive.com/en_us/plus.html · https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md

---

## 1. PC app — full feature set

### 1.1 Classic vs Version 6 (the central choice)

| | Classic | New Version 6 |
|---|---|---|
| OS | Windows, macOS (Apple Silicon) | Windows 10/11 64-bit only; macOS coming soon |
| Layout | Simple/intuitive, quick start, no OBS experience needed | Same layout/settings/docks as OBS (Scenes, Sources, Audio Mixer, Controls) + PRISM right sidebar |
| OBS plugins | Some supported (Windows guide; manual install) | Supported — "use your OBS plugins as they are", but must **reinstall** into PRISM folder; not auto-detected from OBS/Classic |
| Lens effects | Via separate PRISM Lens app as camera device | Built-in **Lens filter** on Video Capture Device / Mobile source; old Lens settings not compatible, redo them |
| Phone connect | Via PRISM Lens app (PRISM Mobile source) | Built-in **Mobile source**, QR, no separate app |
| Performance claim | — | "Lighter, faster launch, stable streaming; latest OBS features sooner" (vendor claim, unbenchmarked ⚠️) |
| Missing in V6 | — | **Music Playlist, Drawing Mode, Remote Control not supported** (Music Playlist sources deleted on migration); macOS not yet |
| B2B features | Supported | Supported |

Sources: https://prismlive.com/en_us/desktop.html ·
https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop/switching-from-prism-desktop-classic.md ·
https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop.md

**Migration (Classic → V6):** scene collections (incl. sources), profiles, connected channel list,
Custom RTMP settings, MY data (chat/GIPHY/background templates) carry over; channel order may
change. Twitch platform-linked docks need re-login. Lens effects + Dual Output direction must be
re-set. OBS plugins reinstall. Scene-collection PSC import: **JSON only** in V6 (MY chat data not
carried on JSON import). Unsupported sources deleted. Back up first — install removes Classic.
Same switching guide as above.

⚠️ Naming confusion: guide URLs still contain `desktop-beta` in some cross-links and the desktop
marketing page has called V6 "beta"; the switching guide says "now officially available". Treat
V6 as released-but-evolving; check version notes before a scheduled stream.

### 1.2 Streaming / recording

- **PRISM Streaming mode** (account-linked channels): multistream up to 6 (Plus; free = 1),
  Dual Output, unified chat, per-platform broadcast info. Alternative: **OBS-default stream
  settings** (Settings > Stream > Service + stream key, single destination, OBS-style) in V6.
  https://guide.prismlive.com/desktop/guides/streaming/prism-streaming.md
- **Dual Output:** simultaneous landscape + portrait, shared scenes/sources, per-output
  position/size/crop; assign each channel Horizontal or Vertical (one orientation per channel,
  cannot change after start); free = up to 2 dual-output channels, Plus = 6. Vertical Stats dock
  shows FPS/encoding lag/dropped frames/bitrate. Only with PRISM Streaming service.
  https://guide.prismlive.com/desktop/guides/streaming/dual-output.md
- **Destinations (official lists):** YouTube, Twitch, Facebook, CHZZK, SOOP, KICK, BAND,
  NAVER Shopping Live, + Custom RTMP (presets documented for BAND/Instagram/Kick/Twitch).
  Desktop page names YouTube/Twitch/Facebook/CHZZK/SOOP "and more"; mobile guide lists
  YouTube/Facebook/Twitch/KICK/CHZZK/SOOP/NAVER Shopping Live/BAND/any RTMP URL.
  https://prismlive.com/en_us/desktop.html ·
  https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md
  - **TikTok: not an official built-in destination** in any official page read (no TikTok in
    desktop/mobile destination lists or Classic FAQ). Route is Custom RTMP *if* the TikTok
    account has a server URL/stream key (TikTok gates this), or a third-party multistream
    relay. **(non-official)** https://upstream.so/integrations/prism-live-studio/ ·
    https://dawrify.com/en/guides/tiktok-live-obs-football ⚠️ Short-form "PRISM to TikTok"
    tutorials do not prove a built-in integration.
  - Instagram: via RTMP preset (needs Instagram live producer/stream key eligibility ⚠️).
  - NAVER TV integration removed (service ended) per App Store version notes.
    https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
  - NAVER Shopping Live excluded from mobile multistream.
- **Protocols (Classic FAQ):** RTMP, HLS (YouTube), WHIP (Twitch), SRT, RIST. SRT/RIST guides
  exist for both Classic and V6. https://prismlive.com/en_us/faq/faq.html?app=tab1
- **Recording:** Rec/Start Recording independent of streaming (rehearsal or archive while live);
  Settings > Output > Recording (basic + replay buffer) and > Advanced > Recording (path,
  format, audio track, separate recording encoder); Pause Rec only when recording quality ≠
  "Same as Stream" or a recording encoder is set. Automatic recording file splitting (Classic).
  Replay Buffer via hotkey (Classic FAQ). V6 recording = OBS-standard behaviour.
- **Resume Live Stream** guide exists (Classic + V6); mobile YouTube resume requires >50
  subscribers (guide search excerpt ⚠️ verify in-app).
- **Max resolution marketed:** 4K desktop; multistream Output Setting Guide notes multistream
  supports up to **1080p** — i.e. 4K is single-destination/recording territory, not 6-way.
  https://prismlive.com/en_us/desktop.html ·
  https://guide.prismlive.com/desktop/guides/streaming/prism-streaming.md

### 1.3 Scenes / sources / overlays / widgets / templates

- OBS-standard sources (V6; Classic equivalents): Video Capture Device, Audio Input/Output
  Capture, Application Audio Capture (beta, Classic), Display/Window/Game Capture (Game =
  Windows only), Browser, Media, Image/Slideshow, Text, Color, **Spout2 Capture**.
- **PRISM sources (V6):** Scene Template (installs multiple scenes as a *new* scene collection,
  not merged), Background Template, Text Template (animated titles/captions/socials), Sticker
  (PRISM + GIPHY combined), Audio Visualizer, Chat Overlay, Viewer Count Widget, Clock Widget,
  CHZZK Sponsorship Notification, Mobile, Lens filter. Free vs premium templates/effects split
  by Plus. https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop.md
- **Classic-only extras:** Music Playlist (PRISM free music + local files), Drawing Mode,
  Remote Control (phone controls desktop), PRISM Lab, custom browser docks, Desk View (Mac),
  low-latency audio buffering mode. (All absent/not-yet in V6 per switching guide, except
  browser docks ⚠️ — V6 is OBS so docks exist; a "crashes when using browser features"
  difference guide exists.)
- **Filters:** OBS effect/audio filters incl. Chroma Key, color correction/LUT, noise
  suppression/gate, compressor/limiter/EQ, VST 2.x (Classic FAQ), video delay, scroll, sharpen.
  Chroma Key officially noted as lower-resource + cleaner outline than Lens Virtual Background.
  https://guide.prismlive.com/desktop-classic/guides/sources/editting-sources/adopting-chroma-key.md
- **Studio Mode** (preview/edit vs live), scene transitions (push/slide/stinger/fade/luma),
  hotkeys (stream/record/scene/source/mute/replay), scene export JSON/PSC (Classic).
- **Alerts:** no native Streamlabs-style alert box documented; use Browser source with
  StreamElements/Streamlabs alert URL (mobile web widget equivalent documented), CHZZK
  sponsorship notification source, SuperChat display on mobile chat widget. ⚠️ Donation/alert
  coverage outside CHZZK/YouTube SuperChat is thin officially.

### 1.4 Chat

- Unified **PRISM Chat**: all account-linked platforms in one panel + All tab; send from All tab
  only to platforms that support it — **cannot send to Facebook or CHZZK from All tab; BAND and
  Custom RTMP channels unsupported** for chat (panel and overlay). Chat Overlay source puts chat
  on stream. Integrated chat in Classic requires ≥2 account-linked simultaneous channels
  (FAQ); V6 guide frames it per connected/enabled channels ⚠️ slight version difference.
  YouTube: delete own comment from chat; scheduled-stream chat room opens from Live Info.
  https://guide.prismlive.com/desktop/guides/streaming/using-chat.md ·
  https://prismlive.com/en_us/faq/faq.html?app=tab1

### 1.5 Virtual camera

- Desktop app itself: Start Virtual Camera (V6 Controls / Classic sidebar) → appears as
  "PRISM Live Studio" camera in Zoom etc. https://guide.prismlive.com/desktop-classic/guides/features/others/using-prism-as-a-camera-source-in-other-programs.md
- PRISM Lens app: registers **PRISM Lens 1/2/3** virtual cameras, independently configurable,
  usable simultaneously in different programs (OBS, Zoom, Teams, Discord **(non-official for
  Discord)**). https://prismlive.com/en_us/lens.html ·
  https://guide.prismlive.com/lens/guides/getting-started-with-prism-lens.md

### 1.6 Encoders (PC)

- OBS-engine encoders: x264/x265 software, NVIDIA NVENC, AMD hardware, Intel (V6 guide mentions
  AMD/Intel/x264 as NVENC alternatives); AV1/H.265 appear in YouTube recommended tables.
  Hardware encoder recommended with discrete GPU; x264/x265 preset **veryfast** advised on
  low-spec PCs. https://medium.com/prismlivestudio/pc-guide-tips-for-using-prism-windows-for-low-spec-pc-74d4ca88b0af
- ⚠️ **Driver floors conflict by version:** Classic 5.0 dropped NVENC on Kepler (GTX 600/700),
  needs NVIDIA driver ≥551.76; V6 guide says NVENC needs driver **570+**. Use the floor for
  your installed version; missing encoder option = unsupported GPU/driver.
  https://guide.prismlive.com/desktop-classic/guides/error-solution/error-information/nvidia-nvenc-support-changes-in-prism-5.0-windows.md
- Recommended tables (Classic FAQ): YouTube H.264 1080p60 = 12,000 kbps, 1080p = 10,000,
  720p60 = 8,000, 4K60 = 35,000, CBR, keyframe 2s (≤4s); AV1/H.265 roughly half those rates;
  Twitch NVENC/x264 1080p60 = 6,000, 900p60 = 6,000, 720p60 = 4,500, 720p30 = 3,000 kbps,
  CBR, keyframe 2s, max B-frames 2. Output Setting Guide applies per-platform resolution/FPS.
  https://prismlive.com/en_us/faq/faq.html?app=tab1
- Audio: 44.1/48 kHz, mono/stereo/surround (VST surround not guaranteed), sync offset (ms),
  monitoring (echo/howling risk — use headset).

### 1.7 Plugins in V6 (and Classic)

- Manual install into PRISM folder (`C:\Users\{username}\AppData\Local\PRISMLiveStudio` in
  Classic guide): ZIP → merge `obs-plugins` + `data`; installer → point path at PRISM folder,
  fix nested `obs-studio` folder if created. Plugin appears as Source/Filter/Transition/Tool.
- **Compatibility gate:** Classic Windows v5.0–5.1.1 OBS engine = **31.0**; plugins requiring
  OBS ≥31.1 won't load — use older plugin release. V6: check plugin's required OBS version
  against PRISM's engine (exact V6 engine version not stated on pages read ⚠️).
  https://guide.prismlive.com/desktop-classic/guides/features/obs-plugins/using-obs-plugins.md
- Examples officially walked through: Advanced Scene Switcher, LocalVocal, NDI Source (needs
  NDI Runtime v6 separately; Windows + Mac guides), Source Clone, Background Removal, StreamFX,
  Move Transition. Crash guidance: external plugin = first suspect, remove it.
- **(non-official)** Reviews describe OBS plugin compatibility as "partial, not complete" and
  advise testing a must-have plugin before switching. https://obs-versions.com/alternatives/prism-live-studio ⚠️

### 1.8 macOS status

- Classic: Apple Silicon only. ⚠️ **Minimum macOS conflicts:** Classic guide says **12.3**;
  Classic FAQ says **13.0**; a guide page flags Mac 2.0.0 compatibility issues below macOS 14.
  Safest reading: Apple Silicon + macOS 13/14+ for current builds; verify installer.
  https://guide.prismlive.com/desktop-classic/guides/getting-started-with-prism-desktop-classic.md ·
  https://prismlive.com/en_us/faq/faq.html?app=tab1
- V6 macOS: "coming soon", no date found. Lens app: Windows + Mac guides exist (virtual
  background/retouch/mobile connect marked Windows, Mac). No Linux build found anywhere.

---

## 2. CONNECT / PRISM Lens

### 2.1 What CONNECT is

Mobile app bottom modes: CONNECT, LIVE, VIDEO, PHOTO, My Studio. CONNECT = link phone to PC
(Lens app, Classic desktop, V6 Mobile source, or Remote Control in Classic) by scanning a QR
code, **same Wi-Fi network required** in every official flow read. After scan choose
**Camera / Screen / VTuber** (wording varies: "Connect VTuber"), adjust resolution + bitrate in
settings icon, tap Connect; output mode = video+audio / video only / audio only.
https://guide.prismlive.com/lens/guides/features/prism-mobile-connection/connecting-camera-from-prism-mobile-app.md ·
https://guide.prismlive.com/desktop/guides/sources/mobile-connect-source.md

### 2.2 Phone-as-webcam / avatar into OBS or PRISM Desktop

Three official routes:
1. **V6 Desktop:** Add Source > PRISM Source > Mobile → QR → phone CONNECT → Camera/Screen/
   VTuber. Lens filter can then be applied to the Mobile source.
2. **Classic Desktop:** install PRISM Lens first; PRISM Mobile / PRISM Lens source, or Video
   Capture Device = PRISM Lens 1/2/3. ⚠️ Audio quirk (Classic FAQ): Windows — select audio
   device to capture Lens-source audio; macOS — add separate Audio Input Capture source.
3. **OBS / Zoom / other:** run standalone PRISM Lens, set device = Connect PRISM Mobile (or a
   real webcam), then in OBS add Video Capture Device = PRISM Lens 1 (etc.). Lens applies
   virtual background (AI removal/blur/image), face retouch/makeup, face effects/mosaic, color
   filters/correction, portrait lighting, motion blur, sharpen, auto face tracking — to webcam
   *or* phone feed. https://guide.prismlive.com/lens/guides/getting-started-with-prism-lens.md

**Green-screen avatar workflow (PNGtuber):** phone VTuber mode with solid green background →
CONNECT (VTuber, video-only to avoid double audio) → PC source → Chroma Key filter (key color,
similarity/smoothness/spill, opacity 1) → position over game/scene. Phone stays the emotion/
background switcher. Alternative: Lens Virtual Background removes a real room background
without cloth, at higher GPU cost and softer outline (official comparison, chroma guide above).
No alpha-channel/transparent feed is documented — chroma keying is the mechanism ⚠️.

**Remote Control (Classic only):** phone CONNECT scans desktop QR to control desktop stream
screen/scenes away from desk. Not in V6. Mobile remote-control guide also covers controlling
another PRISM app/webcam.

### 2.3 USB vs Wi-Fi

- **Officially Wi-Fi only.** Every official CONNECT/Lens/mobile-source flow says same Wi-Fi +
  QR; no USB tethering mode found in guide index, Lens page, or Medium launch post.
  https://medium.com/prismlivestudio/windows-prism-lens-v1-0-0-release-eadfc69aa467
- ⚠️ Whether USB tethering/hotspot tricks work as a "same network" is **unverified** — do not
  promise USB. (Generic phone-webcam literature says USB lowers latency/jitter vs Wi-Fi, but
  that is **non-official and not PRISM-specific**: https://iriun.net/usb-vs-wi-fi-the-calm-way-to-use-your-phone-as-a-webcam/)
- Practical implication: phone placement freedom, but feed quality/latency rides on Wi-Fi;
  connection status "may vary depending on WiFi conditions" (official caption). Firewall must
  allow PRISM (Windows Defender private+public), iOS Local Network permission required.
  https://guide.prismlive.com/desktop/guides/error-solution/connection/qr-code-connection-failure.md

### 2.4 Quality / latency

- Adjustable on connect: resolution + bitrate (phone settings icon); Lens camera settings:
  resolution/FPS/video format per device; output resolution per Lens; virtual-background
  quality; decode software vs hardware (Windows hardware decode = faster, possibly less
  stable). Official warnings: higher resolution/FPS → more resources, heat, transmission
  delay; H.264 camera format "may cause encoding delays".
  https://guide.prismlive.com/lens/guides/getting-started-with-prism-lens.md
- ⚠️ **No official latency figure (ms), max CONNECT resolution/FPS, or bitrate range found.**
  Do not quote a latency number for PRISM Lens/CONNECT. Expect encode→Wi-Fi→decode delay;
  lip-sync may need OBS/PRISM sync offset. **(non-official)** tutorials use it live into OBS
  successfully, incl. removing Lens watermark in OBS — workflow proof, not a measurement.
- Up to **3** Lens virtual cameras / 3 mobile devices simultaneously (Medium launch + Lens
  page). Each Lens independently configured.

### 2.5 What needs Plus (Lens/CONNECT)

- Free: basic face retouch/face effects/color filters, virtual background, mobile connect.
- Plus: premium STYLE/makeup, advanced facial adjustments, premium face effects, premium
  color filters, **watermark removal incl. mobile-sync watermark**. I.e. free phone-as-webcam/
  avatar feed carries a watermark (Lens benefits applied from 2025-08-25 per Plus announcement
  excerpt); Plus removes it. https://prismlive.com/en_us/plus.html ·
  https://guide.prismlive.com/lens/guides/getting-started-with-prism-lens.md
- ⚠️ Desktop-table nuance: Plus page lists Desktop "Remove ads" but no Desktop watermark row;
  watermark rows are Mobile + Lens. Whether a pure-desktop (no phone) free stream is
  watermark-free is not explicitly stated ⚠️ — verify in-app before promising.

---

## 3. Account / channel management

- **PRISM account:** social login (Facebook, Google, Twitch, NAVER, Apple, LINE) or email.
  Same account across mobile/desktop/Lens is required for Plus to activate (restart desktop
  after subscribing). Logout resets settings + linked channels (Classic FAQ). Account deletion
  blocked while Plus active. Password 6–20 chars; lockout after repeated failures (retry 1h).
- **Channel linking, two methods:** (1) Service Link — log into platform in PRISM, channel
  auto-appears, enables Live Info editing, chat, viewer count; account info stored encrypted,
  reset on logout. (2) RTMP Link — URL + stream key; **no viewer count/chat** via RTMP.
  Toggle channels on/off without disconnecting; Share link (Facebook/X), Go to
  YouTube/Twitch control, Disconnect in channel menu.
- **Broadcast info per platform** in-app (Manage Broadcast / Live Info), editable before and
  during stream: e.g. Twitch title/category/tags/language; YouTube title/privacy/category/
  description/latency/made-for-kids. Fields vary by platform. YouTube channel creation +
  authentication must be completed on YouTube first or channel won't appear; expired platform
  auth → re-link (doesn't kill a running stream).
- **Analytics:** ⚠️ No PRISM-native analytics dashboard found in official docs for consumer
  tier. In-app signals are live-only: viewer-count widget (per platform), chat, status bar
  (dropped frames/CPU/FPS/duration), Dual Output vertical stats. Post-stream analytics live on
  each platform (YouTube Studio etc.). **B2B** tier advertises analytics + customization +
  dedicated support (Plus page). Mobile AI features (Live Insight/AI Clip, AI Assistant,
  script transcription; PRISM Credits, mobile-only purchase/use, PC "in preparation") are the
  closest consumer "insights" — credit-gated ⚠️ pricing not read.
  https://prismlive.com/en_us/plus.html · https://guide.prismlive.com/llms.txt
- **Comments/chat management:** unified chat read/send (limits in §1.4), platform tabs with
  emoji/report/settings per platform, delete own YouTube comment. ⚠️ Full moderation
  (timeout/ban/slow mode) not documented — use platform dashboards.
- **Monetisation hooks:** platform-native, not PRISM-native: YouTube SuperChat display +
  pinned widget (mobile), CHZZK sponsorship notifications (desktop source), web-widget alerts
  (StreamElements/Streamlabs URLs), and **YouTube ad monetisation control inside PRISM mobile**
  for Partner Program channels (Android 5.3.0/iOS 3.12.0+): monetize toggle, mid-roll
  automatic (low/medium/high) / scheduled (6–30 min) / manual, Insert Ad / Delay Ads live
  buttons. https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/managing-youtube-ad-monetization.md
  No PRISM tipping/donation system found; Plus/Credits are PRISM's own revenue, not creator payout.

---

## 4. Technical details

### 4.1 Mobile streaming quality

- Resolutions 360p/480p/720p/1080p; marketing max **1080p 60fps**. Frame rates typically
  30/60 (B2B doc lists 15/24/30/60, 60fps iOS-only there ⚠️ B2B ≠ consumer). Keyframe 1/2/3s,
  typically 2s. Recommended bitrate: **720p ≈ 4,000 kbps, 1080p ≈ 6,000 kbps** (guide);
  B2B ranges 1080p 4,000–6,000, 720p 2,500–4,000.
  https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-adaptive-bitrate.md
- **Adaptive Bitrate Publish (ABP)** default-on: lowers quality under poor network instead of
  buffering; adaptive bandwidth bands e.g. 1080p 0.1–4/6 Mbps, 720p 0.1–2.5/4 Mbps,
  480p 0.1–2.0, 360p 0.1–1.5 (official Medium tips). Fixed mode available.
  https://medium.com/prismlivestudio/mobile-guide-10-tips-for-making-live-streaming-with-better-stability-and-quality-3a1d6a332450
- Mobile encodes on-device and sends RTMP (guide); YouTube HEVC (H.265) streaming option on
  iOS. Screencast scenes can include 2D/3D avatar, chat, web, RTMP source overlays.
- Data use (derived, label as estimate): 6,000 kbps ≈ 2.7 GB/hour upload; 4,000 ≈ 1.8 GB/h;
  multistream from phone is one encode fanned out ⚠️ (whether fan-out is server-side is not
  explicitly documented — do not assert upload multiplication either way).

### 4.2 Network / bandwidth

- PC: wired recommended over Wi-Fi for stability/sync (FAQ troubleshooting). Stream auto-ends
  on unstable network or invalidated permission. Dropped-frame notification + Medium guide.
- Phone: Wi-Fi upload ≫ mobile data stability; 720p30 more stable than 1080p60; close other
  apps; overlays/effects cost resources. CONNECT adds LAN Wi-Fi dependence on top.
- Multistream bandwidth: ⚠️ official docs don't state whether 6 destinations = 6× upload from
  PC or server relay. **(non-official)** one comparison claims encoding/uplinks are local and
  dual output + beauty filters need solid GPU/CPU + upload. Verify by test before advising on
  weak connections. https://trolypage.com/blog/multi-platform-live-selling-lagging-or-watermarked-obs-studio-vs-prism-live-studio-vs-restream

### 4.3 Device requirements

| Platform | Requirement (official) |
|---|---|
| Windows (Classic + V6) | 10/11 64-bit. Classic min: i3-9100/i5-7600, 8GB, GTX 1060 equiv.; general rec: i5-8500, 16GB, RTX 2070; gaming rec: i7-9800/i9-9820, 32GB, RTX 3060Ti. FAQ also: DX11, GTX 960 absolute floor ⚠️ conflicts with 1060 min. V6: same as OBS, DX10.1 GPU, NVENC driver 570+ |
| macOS (Classic + Lens) | Apple Silicon only; 12.3 (guide) vs 13.0 (FAQ) ⚠️; V6 coming soon |
| iOS/iPadOS | 16.0+ (guide updated 2025-07-03; App Store agrees) |
| Android | 10+ minimum, 13+ recommended; performance varies by device |
| Lens | Windows + Mac; no separate spec sheet found ⚠️ |

App-store snapshot **(official listings, volatile)**: Google Play 4.6★ ~148K reviews, 10M+
downloads, updated 19 Oct 2026; App Store 4.6★ ~6.7K ratings, v3.13.2, 331.7 MB, 13+.
https://play.google.com/store/apps/details?id=com.prism.live&hl=en_SG ·
https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339

### 4.4 Battery / heat / permissions / privacy

- Heat: long mobile streams overheat → CPU throttling, quality/delay degradation; remove case,
  close apps, lower res/fps, iOS non-save option reduces storage/heat strain; Android Thermal
  Protection Mode guide exists. Battery: no official runtime figures ⚠️ — plan on charging for
  long sessions **(non-official common advice)**; CONNECT keeps camera+Wi-Fi+encode running.
- Permissions: camera, microphone, photos/storage, notifications, iOS Local Network (CONNECT),
  Facebook App Tracking Transparency prompt (iOS guide). Desktop: mic/camera system toggles,
  firewall allowance.
- Privacy (official policy): social ID/nickname/profile (+optional email) or email/password;
  payment/receipt data for Plus/Credits; IP/device/language/country, usage/abuse records;
  face/body footage and 3D-avatar facial/body tracking **temporarily processed, not stored**;
  no third-party provision currently (exceptions: law); processors NAVER Cloud/NIT/InComms/
  NAVER WEBTOON; Google LLC (US) receives service-use records for AI clip/insight analysis,
  destroyed after task. Age 14+ service, paid 19+ (policy wording ⚠️ region-dependent).
  https://guide.prismlive.com/legal/privacy-policy.md
- Store labels: Apple — Usage Data may track you; Contact Info/User Content/Identifiers/
  Usage/Diagnostics linked to you. Google — may share Photos/Videos; collects Personal/
  Financial info + others; encrypted in transit; deletion requestable.
- Languages (desktop): Korean, English, Indonesian, Portuguese, Spanish, Vietnamese,
  Japanese. ⚠️ No Chinese (Simplified/Traditional) UI listed — relevant for Cat's audience;
  mobile language list not verified ⚠️.

---

## 5. Limitations / quirks / troubleshooting

- **Two-desktop-version trap:** can't co-install Classic+V6; V6 removes Classic, drops Music
  Playlist/Drawing/Remote Control, breaks Lens-app connection + plugin installs (redo both).
  Don't migrate right before a scheduled stream (official advice).
- **macOS second-class:** Classic only, Apple Silicon only, V6 undated; Game Capture and OBS
  plugin guide are Windows-only; Lens audio needs separate source on Mac.
- **Free-tier branding:** ads + watermark + outro (mobile/Lens watermark explicit; desktop
  watermark scope ⚠️ §2.5). Older "100% free / free multistream / hide watermark free" content
  predates Plus (2025-07-28) — ⚠️ many comparison sites still repeat it (see §6).
- **Chat gaps:** no BAND/RTMP chat; can't send to Facebook/CHZZK from All tab; chat lag vs
  stream depends on network/platform.
- **Destination gaps:** no built-in TikTok; Instagram/Kick/BAND via RTMP presets; Facebook
  Groups streaming discontinued (2024); NAVER TV ended; platform auth expiry, YouTube
  channel-auth prerequisites, scheduled-stream "invalid live stream" if another device streams.
- **CONNECT fragility:** same Wi-Fi, firewall, iOS Local Network, special characters/long
  install path, Wi-Fi quality; no USB fallback documented. Lens minimises to tray on X
  (must Exit via profile/tray) — easy to leave running holding the camera.
- **Audio:** echo/howling with monitoring+speakers; sync drift → Sync Offset; breaking audio →
  performance/network, try wired; Lens-source audio selection differs Win/Mac; double-audio if
  CONNECT set to video+audio while PC mic also live (use video-only for avatar).
- **Performance:** low-spec PC → stutter/abnormal termination/repeated broadcast cuts; frame
  drops; virtual background on multiple sources discouraged; browser-feature crashes (V6
  difference guide); unusual resolutions can crash Lens (announcement).
- **Stream-ending quirk:** platform may show ended while PRISM still transmits per RTMP policy —
  always click Finish/Stop in PRISM (Classic FAQ).
- **Subscription friction:** buy/manage only in mobile app (Apple/Google IAP, local currency,
  taxes); desktop-only users still need phone; restart desktop + same account to activate;
  can't delete account with active Plus. Credits mobile-only.
- **Region/platform skew:** CHZZK/SOOP/BAND/NAVER Shopping Live are Korea-centric; some
  features (sponsorship alerts, shopping) irrelevant elsewhere; Plus pricing USD/KRW listed,
  other regions via store pricing ⚠️.

---

## 6. Brief comparison (only where sources support it)

### vs OBS Studio
- V6 *is* OBS-layout/engine + PRISM layer: multistream (Plus, ≤6), Dual Output, account-linked
  channels + broadcast-info editing, unified chat, templates/widgets, Lens filter, Mobile
  source — things OBS needs plugins/services for (e.g. Aitum Vertical/Multistream
  **(non-official)**). OBS remains free with no watermark/ads/channel cap, Linux support, full
  plugin ecosystem first, and no account requirement. PRISM plugin support is real but
  version-gated (§1.7) and **(non-official)** described as partial. Choose PRISM V6 for
  phone+PC creator workflow and built-in multistream/dual-output; OBS for maximum control/
  plugins/Linux/zero branding cost. https://prismlive.com/en_us/desktop.html ·
  https://obs-versions.com/alternatives/prism-live-studio **(non-official)**

### vs Streamlabs Mobile / CameraFi Live **(non-official comparisons; verify pricing)**
- Streamlabs Mobile: scenes/sources/widgets, alerts/tipping ecosystem, Ultra from $15.75/mo
  for multistream + disconnect protection/network features; vendor comparison claims free
  tier has no ads/watermark and unlimited sources/scenes vs PRISM free 1 platform + ads/
  watermark/outro + 1 scene/2 sources/30-min 3D tracking, PRISM Plus ≤6 channels.
  https://streamlabs.com/mobile-app (vendor page — treat competitor claims as marketing ⚠️)
- PRISM's differentiators in comparisons: VTuber/PNGtuber mode, screencast+avatar, beauty/
  Lens effects, phone→PC CONNECT, desktop companion. CameraFi Live: external USB camera +
  scoreboard/manual controls, RTMP/SRT server list; weaker overlays per roundups.
  https://saaspicks.org/blog/best-mobile-apps-for-irl-live-streaming/ ·
  https://streamneo.com/blog/prism-live-studio-mobile-vs-streamlabs-which-is-better-for-youtube-streaming
- ⚠️ Several roundups still claim PRISM free multistream / watermark-free — **outdated**
  post-Plus; official Plus table (§2.5) wins. E.g. https://androidscroll.com/best-live-streaming-apps-android/

---

## 7. Open questions / verify in-app before relying

1. CONNECT max resolution/FPS/bitrate + measured latency (no official figures).
2. USB/tethered CONNECT workaround — undocumented ⚠️.
3. Pure-desktop free-tier watermark presence (§2.5) and current "hide watermark" guide validity.
4. V6 OBS engine version (plugin compatibility ceiling) + V6 macOS date.
5. Multistream upload model (local fan-out vs relay) and per-destination bitrate caps beyond
   1080p multistream note.
6. Mobile UI languages (Chinese?) and regional Plus pricing for Cat's store region.
7. PRISM Credits pricing/AI feature costs; consumer analytics beyond live viewer count.

## Official sources used

- Desktop: https://prismlive.com/en_us/desktop.html
- Plus: https://prismlive.com/en_us/plus.html
- Lens: https://prismlive.com/en_us/lens.html
- Classic FAQ: https://prismlive.com/en_us/faq/faq.html?app=tab1
- Guide index: https://guide.prismlive.com/llms.txt
- V6 getting started: https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop.md
- Switching Classic→V6: https://guide.prismlive.com/desktop/guides/getting-started-with-prism-desktop/switching-from-prism-desktop-classic.md
- PRISM Streaming: https://guide.prismlive.com/desktop/guides/streaming/prism-streaming.md
- Dual Output: https://guide.prismlive.com/desktop/guides/streaming/dual-output.md
- Chat: https://guide.prismlive.com/desktop/guides/streaming/using-chat.md
- Mobile source: https://guide.prismlive.com/desktop/guides/sources/mobile-connect-source.md
- Classic getting started: https://guide.prismlive.com/desktop-classic/guides/getting-started-with-prism-desktop-classic.md
- OBS plugins (Classic): https://guide.prismlive.com/desktop-classic/guides/features/obs-plugins/using-obs-plugins.md
- Lens getting started: https://guide.prismlive.com/lens/guides/getting-started-with-prism-lens.md
- Lens mobile connect: https://guide.prismlive.com/lens/guides/features/prism-mobile-connection/connecting-camera-from-prism-mobile-app.md
- Mobile getting started: https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md
- Plus guide: https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md
- Privacy: https://guide.prismlive.com/legal/privacy-policy.md
- Medium (Lens launch, low-spec PC, mobile stability): https://medium.com/prismlivestudio/windows-prism-lens-v1-0-0-release-eadfc69aa467 · https://medium.com/prismlivestudio/pc-guide-tips-for-using-prism-windows-for-low-spec-pc-74d4ca88b0af · https://medium.com/prismlivestudio/mobile-guide-10-tips-for-making-live-streaming-with-better-stability-and-quality-3a1d6a332450
