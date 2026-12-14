# PRISM Live Studio (NAVER) — general (non-PNGtuber) YouTube tutorial notes

Researched 2026-12-14. Companion to the PNGtuber notes in
`~/workspace/pngtuber-research/notes-prism.md` (12 PNGtuber tutorials already downloaded there;
not re-downloaded here — the ones reused for general features are marked **reused** below).
New downloads are in `tutorials/` (≤480p MP4 + info JSON + caption VTT), cleaned transcripts in
`tutorials/transcripts/`. Anything marked ⚠️ is outdated, conflicting, sponsored, or unverified.

**Headline:** PRISM is three linked products — **Mobile app** (Camera / Screen / VTuber live modes,
My Studio overlays, CONNECT), **Desktop app** (OBS-like scenes/sources, Windows-first), and
**PRISM Lens** (virtual webcam with beauty/background/colour effects; also the bridge that brings
the phone camera/VTuber into a PC as a capture device). Almost every tutorial from 2021–2024
sells it as "100% free, free multistreaming" — ⚠️ that ended with **PRISM Plus (launched
2025-07-28, $9.99/mo)**: free tier is now 1 channel with ads/watermark/outro, multistreaming
(up to 6) is a Plus feature. See ⚠️ section.

## 1. Tutorial inventory

### Searches run and coverage limits (honest)

20 yt-dlp `ytsearch15` queries (English), 2026-12-14:
"PRISM Live Studio tutorial full guide setup walkthrough";
"PRISM Live Studio stream to YouTube Twitch from phone tutorial";
"PRISM Live Studio multistream tutorial multiple platforms";
"PRISM Live Studio overlays widgets alerts chat on screen tutorial";
"PRISM Live Studio screen live game streaming tutorial screencast";
"PRISM Live Studio camera effects beauty filter AR tutorial";
"PRISM Live Studio 3D VTuber VRM avatar tutorial";
"PRISM Live Studio mocopi motion capture VTuber";
"PRISM Lens CONNECT phone as webcam tutorial";
"PRISM Live Studio desktop PC tutorial OBS alternative";
"PRISM Plus review watermark subscription worth it";
"PRISM Live Studio tips best settings bitrate resolution tutorial";
"PRISM Live Studio beauty mode face effects stickers filters mobile";
"PRISM Live Studio official tutorial mobile app features";
"\"PRISM Live\" 3D avatar face tracking VTuber mode";
"\"PRISM Plus\" live studio subscription";
"remove watermark PRISM Live Studio outro";
"\"PRISM Live Studio\" camera live beauty effect background";
"PRISM Live Studio chat widget show chat overlay stream";
"PRISM Live Studio tutorial 2025 update new features".

- 290 results returned, **205 unique video IDs**; a large share were irrelevant (the
beauty/AR and Plus queries mostly returned Snap Camera/Facebook-filter and unrelated
"Prism" videos), duplicates across queries, Shorts (<~90 s), or non-English
(Hindi, Indonesian, Portuguese, Spanish, Filipino, Tamil, Thai, Russian, Arabic…).
- **Downloaded 12 new substantive tutorials** below, chosen for feature coverage, length
(>2 min, mostly >5 min), view count and recency. Excluded: Shorts, near-duplicate
"stream mobile games" videos, non-English except where noted (the only Plus-specific
video found was Russian; the only mocopi video is a 1:29 Sony promo with burned-in
English subtitles and no caption track).
- ⚠️ **Coverage gaps in English YouTube tutorials:** no dedicated English "PRISM Plus
review" (only a Prism Lens $9.99 review and a Russian news-style video); no substantive
English tutorial dedicated to the **3D VTuber/VRM** mode (searches return PNGtuber
videos or other apps — MASCOZ, Hyper Online); beauty/AR is covered only inside
Lens/desktop/mobile-tour videos, not as its own tutorial. Most general tutorials are
2022–2024 and therefore pre-Plus.
- Several creators are **PRISM-sponsored** (disclosed in-video): MidnightMan, Michael
Feyrer Jr., Brandon/Darkened Cyrus, Vela, Cpaws. Treat "free/game-changing" claims
accordingly.

### New downloads (12)

| Title | Channel | URL | Date | Lang | Duration | What covered | Local file |
|---|---|---|---|---|---|---|---|
| NEW Live Streaming Software for PC \| Prism Live Studio \| Full Tutorial | MidnightMan | https://www.youtube.com/watch?v=LxkmWXR6dVs | 2022-12-15 | en | 17:00 | Sponsored. Desktop full tour: settings/output/encoder, scenes/sources, capture card, PRISM Camera (virtual bg, beauty), text/chat/viewer/sticker/music/visualizer/background/clock widgets, drawing, multistream go-live, mobile remote deck, CPU-usage caveat | `tutorials/LxkmWXR6dVs-*.mp4` |
| How to Live Stream Mobile Games on Twitch and YouTube with Overlays (NO COMPUTER) | MidnightMan | https://www.youtube.com/watch?v=zuNdhjrP99s | 2023-11-14 | en | 7:40 | Screen mode canvas, layers (chat/web/image/VTuber), layer order, orientation switch, destinations + Custom RTMP (Kick/Instagram/TikTok keys), multistream toggle, title/quality/thumbnail, Android chat bubble vs iPhone, facecam status then | `tutorials/zuNdhjrP99s-*.mp4` |
| OBS is now on Android & iPhone with FREE Multistreaming! \| Prism Live | Brandon \| Darkened Cyrus | https://www.youtube.com/watch?v=C12nttknsFE | 2023-11-14 | en | 12:12 | Sponsored. Mobile full tour: CONNECT/Live/Video/Photo, camera/screen/VTuber, multistream beta (≤6), quality/bitrate/fps/keyframe settings, My Studio media/widgets/text/playlist, Camera Pro (ISO/WB/focus), beauty filters live, chroma key, save-to-camera-roll, portrait lock | `tutorials/C12nttknsFE-*.mp4` |
| Prism Live Studio - Adding Alerts for Follower, Subscriber, Donation | Michael Feyrer Jr. | https://www.youtube.com/watch?v=mVwGPGMKrzQ | 2023-11-03 | en | 20:38 | Sponsored. Desktop alerts via StreamElements: alert box (sub/member/Superchat/tip), labels (latest sub/tipper), chat widget, per-scene overlays, copy overlay URL → PRISM Browser source 1920×1080, Control Audio via PRISM, emulate/test | `tutorials/mVwGPGMKrzQ-*.mp4` |
| Free Overlays For Prism Live Studio! | Michael Feyrer Jr. | https://www.youtube.com/watch?v=E4ocKeQxTcc | 2023-08-25 | en | 20:51 | Sponsored. Desktop profiles/scene collections, StreamElements free overlay themes (game/talk/BRB/starting/ending scenes as Browser sources), camera + display capture layering, audio sources, scrolling text + scroll filter, drawing tool | `tutorials/E4ocKeQxTcc-*.mp4` |
| Live Stream With Chat on Mobile! | Michael Feyrer Jr. | https://www.youtube.com/watch?v=25BgsLNTflU | 2023-03-24 | en | 5:46 | Sponsored. PRISM Chat widget on mobile: styles/fonts/opacity, drag/pinch/rotate, toggle on/off by swipe, two chat widgets with different styles, multi-platform chat merged | `tutorials/25BgsLNTflU-*.mp4` |
| PRISM Live Studio Green Screen Live Streams From Your Phone | David Walsh Online | https://www.youtube.com/watch?v=i18b3fGFMQU | 2021-09-28 | en | 7:28 | Camera Chroma Key on mobile: colour pick, Similarity/Sensitivity sliders, preset/moving/custom backgrounds, flip; green-screen lighting/distance/width tips; "zero subscribers" YouTube claim ⚠️ | `tutorials/i18b3fGFMQU-*.mp4` |
| What is Prism Lens and how to use it | Hawkdive | https://www.youtube.com/watch?v=_CCulBP-0o4 | 2023-07-26 | en | 9:59 | Lens v1 as virtual webcam: install, camera device properties (resolution/fps/MJPEG), background blur/remove/preset, beauty (Sharp/Cute/Natural + eye/nose/chin/cheek/skin sliders), mobile linkage (phone as camera), colour correction/filters, add to OBS + Discord | `tutorials/_CCulBP-0o4-*.mp4` |
| Prism Lens $9.99 Review: Is it Worth It? | CREATE with JAY | https://www.youtube.com/watch?v=yNmF5Pa_-e4 | 2025-09-29 | en | 6:37 | Post-Plus. Phone-as-webcam via Lens, $9.99/mo watermark-removal surprise, 1080p landscape output, watermark behaviour, OBS/StreamYard tests, audio conflicts, "just buy a webcam" verdict | `tutorials/yNmF5Pa_-e4-*.mp4` |
| 5 AMAZING New Features of PRISM Live Studio Mobile App (2024) | MidnightMan | https://www.youtube.com/watch?v=MG5fjmnPno4 | 2024-06-10 | en | 7:31 | Sponsored. 2024 mobile update (iOS v3.1.0/Android v4.2.0): layout presets, phone screencast to PC via Lens, iPhone chat notifications + Superchat TTS, Android stream preview, Android facecam return, iOS disable live-recording storage | `tutorials/MG5fjmnPno4-*.mp4` |
| Easy mobile streaming with facial and full-body tracking! | Sony \| mocopi \| RAYNOS-chan | https://www.youtube.com/watch?v=zfvBwB0sEc8 | 2025-11-04 | en (burned-in subs; no caption track) | 1:29 | Official promo: mocopi motion data into PRISM mobile VTuber mode = facial + full-body tracking on phone; links official mocopi guide | `tutorials/zfvBwB0sEc8-*.mp4` |
| Prism Live — приложение для IRL стримов переходит на подписку. Что ждёт стримеров на Twitch (PRISM Live moves to a subscription; what awaits Twitch streamers) | Mellonn21 | https://www.youtube.com/watch?v=0dxyhGJyDHI | 2025-08-30 | ru | 2:16 | Only Plus-specific video found: PRISM Plus paywalling formerly-free features, free tier being cut back, impact on Twitch IRL streamers | `tutorials/0dxyhGJyDHI-*.mp4` |

### Reused from prior PNGtuber research (not re-downloaded)

| Title | Channel | URL | Date | Lang | Duration | General features reused for | Local file |
|---|---|---|---|---|---|---|---|
| How to be a PNGTuber Mobile edition \| PRISM Live Studio App Step by Step Tutorial | Vela | https://www.youtube.com/watch?v=47E8cN7og_Y | 2023-11-06 | en | 9:33 | **Reused:** chat widget customisation + integrated multi-platform chat, alerts via web link, timer/socials/text, drawing, GIF stickers, copyright-free music playlist, multistream + Custom RTMP, phone→PC via CONNECT/Lens (beauty/colour options, video-only), remote-control deck | `../pngtuber-research/prism/47E8cN7og_Y-*.mp4` |
| How To PNGTuber Stream On Twitch (iOS Android Tutorial) | Cpaws Music | https://www.youtube.com/watch?v=JgGlG_fP3C0 | 2023-05-25 | en | 6:29 | **Reused:** Camera/Screen/VTuber mode split, My Studio text/widget swipe, PRISM Chat widget, Ready→destination→title/category→Go Live, portrait-vs-landscape + rotation lock, save/download stream after | `../pngtuber-research/prism/JgGlG_fP3C0-*.mp4` |
| How To VTube With Prism Live Studio | How to VTuber | https://www.youtube.com/watch?v=YLBJuBcjfqA | 2023-08-10 | en | 5:34 | **Reused:** Desktop install + Lens install, game capture with transparency, Spout2 plugin manual install into PRISM folder (OBS plugins work), CONNECT QR → VTuber Share → Video Capture Device (PRISM Lens) + chroma key | `../pngtuber-research/prism/YLBJuBcjfqA-*.mp4` |
| How to Be a VTuber on Mobile (100% FREE) \| Prism Live Studio | MidnightMan | https://www.youtube.com/watch?v=lhKp45ep1Fo | 2023-07-21 | en | 5:45 | **Reused:** Camera/Screen/VTuber tabs, Ready to stream vs VIDEO to record, phone→PC via Lens "Connect PRISM Mobile" QR + green background + chroma key | `../pngtuber-research/prism/lhKp45ep1Fo-*.mp4` |
| The BEST Feature in Prism Live Studio for Vtubers! \| Mobile Streaming | NeoMawz | https://www.youtube.com/watch?v=o-WrNVw4Hbo | 2024-10-18 | en | 3:32 | **Reused:** RTMP Source widget in My Studio (two-device overlay trick), quirks/black bars, re-add source fix | `../pngtuber-research/prism/o-WrNVw4Hbo-*.mp4` |

### Found but not downloaded (examples; shorts/duplicates/non-English)

- Full tours: Wild4Games "Ultimate Streaming App For Twitch & YouTube" (2019-09-23, 17:15,
https://www.youtube.com/watch?v=-NKTz9-ak70 — too old); Boss Lucio "Complete Tutorial
For New Streamers 2024" (21:00, Filipino, https://www.youtube.com/watch?v=7Krj56hmBaM);
The Whiskey Ranch "Beginners Guide" (2022, 25:25, https://www.youtube.com/watch?v=0UNrlcmq2rs).
- Multistream: AJaytheCEO (2024-01-17, 36:11, https://www.youtube.com/watch?v=tk0J6sinSUo);
Michael Feyrer Jr. "How To Multi Stream On Mobile" (4:44, https://www.youtube.com/watch?v=_KCwkphsi6c).
- Overlays/chat: Doug Hewson "Widgets and Alerts" (2020, https://www.youtube.com/watch?v=iz9Hw5DS-qk);
RACCOON IS LIVE StreamElements animated overlay (https://www.youtube.com/watch?v=OCRjyDrNDSw)
and transparent chat [Hindi] (https://www.youtube.com/watch?v=yLlMbVynLEQ);
ELIANDER chat+alerts for Kick [Spanish, 2025-02-16] (https://www.youtube.com/watch?v=ydG_-jEaW9k).
- Official channel: "Streaming to YouTube with the PRISM Mobile App (Part 1)"
(https://www.youtube.com/watch?v=sy3vEKl9GI0), "Features of the PRISM Mobile App"
(https://www.youtube.com/watch?v=bVnpLbX5cw4), "Introducing PRISM Lens"
(https://www.youtube.com/watch?v=BHCObAM7aRA), media overlay
(https://www.youtube.com/watch?v=S8jPWsmh1U0).
- Desktop: Michael Feyrer Jr. "PRISM Live Studio FIXED!" (2023-07-21, 26:18,
https://www.youtube.com/watch?v=Zj8ekFTpSMg) and "Prism For Mac" (https://www.youtube.com/watch?v=ZHasLvYY6zM).
- Watermark: Mitanshu Thakur "How to remove watermark" (https://www.youtube.com/watch?v=PLSQ7riYloY);
ALDEV TM outro watermark [Indonesian, 2022] (https://www.youtube.com/watch?v=xHX5CrVeNdU).
- Lens/CONNECT: Paul Techie phone camera connect (https://www.youtube.com/watch?v=uNG-3YkVKHY);
PJ RESUS phone-as-webcam 2021 (https://www.youtube.com/watch?v=CrlWSOr6SM4).

## 2. Findings by feature area

### Streaming setup workflows (step by step)

**Mobile — Screen/game streaming (MidnightMan zuNdhjrP99s; Brandon C12nttknsFE; Cpaws reused):**
1. Install PRISM, log in with YouTube/Facebook/Twitch (login ≠ necessarily the streaming
account; it creates the PRISM user ID and links destinations).
2. Bottom tabs: **CONNECT** (QR to desktop), **Live**, **VIDEO** (record), **PHOTO**.
In Live: **Camera** (IRL/facecam), **Screen** (screencast/game), **VTuber**.
3. Screen mode: pick portrait or landscape canvas first (match the game); screen capture
is layer 1. **+** adds layers: Chat, Web (URL), Image, VTuber. Drag to position;
+/- in the box resizes chat font. Layer icon → hamburger-drag to reorder; X deletes.
Orientation icon flips portrait/landscape without dumping sources (rearrange after).
4. Swipe left in Camera/VTuber modes for **My Studio**: media (photo/video), playlist
(music/video), text templates, widgets (PRISM Chat, RTMP source, web browser),
stickers/GIPHY, drawing. Swipe right for a clean preview. Tap an item to toggle it
on/off live; long-press/hold to delete (Feyrer 25BgsLNTflU).
5. **Ready** → add destinations (connect/authorise YouTube/Twitch/Facebook, or
**Custom RTMP** URL+key for Kick/Instagram/TikTok etc.) → toggle **Multistreaming**
on → per-destination title/category/visibility → stream quality (360/480/720/1080p;
Brandon shows adaptive vs fixed, max bitrate 4000, fps 30, keyframe 2) → optional
custom YouTube thumbnail → **Go Live** → **Start Broadcast**.
6. While live: Android shows chat as a floating bubble; floating PRISM icon opens chat
log + game/mic audio controls + hide-overlay. iPhone: return to the PRISM app for
chat/controls (or end broadcast from iOS control settings). ⚠️ Facecam-over-screencast
was "coming early 2024 for Android, no iPhone timeline due to developer limitations"
in Nov 2023 — check current state before promising it.
7. End in-app; app offers **save stream to camera roll** immediately (Brandon) for
clipping/Shorts. Cpaws: watch back / download in-app.
8. **2024 screencast update** (MidnightMan MG5fjmnPno4, iOS v3.1.0/Android v4.2.0):
**layout presets** — multiple named layouts per orientation (portrait/landscape
layouts kept separate), 5 preset templates, rename/copy/delete, switch layouts live
(e.g. gameplay layout ↔ just-chatting layout with big VTuber + chat); **iPhone chat
notifications** while screencasting (⋯ → Screencast notification; all chat /
subscribers-only / Superchats-only; YouTube Superchat text-to-speech; must also
enable iOS screen-sharing notifications — ⚠️ and disable Messages notifications or
private texts show on stream; no TTS test option); Android floating-widget
**stream preview**; **Android facecam returned** (floating widget → camera, drag/
resize, tap to hide/show; ⚠️ still not on iOS in June 2024, "limitations continue");
iOS option to **disable temporary storage of live-stream recordings** (saves phone
CPU/storage while gaming; download VOD from YouTube/Twitch instead). CONNECT also
screencasts phone screen/VTuber/camera to PC via Lens with "minimal latency"
(creator-tested) into OBS or PRISM Desktop.

**Mobile — Camera/IRL (Brandon; David Walsh i18b3fGFMQU):** front/rear camera switch,
0.5×/1×/2× lenses, filters/effects/stickers, handwriting/drawing overlay, beauty
presets (Sharp/Cute/Natural — visibly reshapes face), colour filters (e.g. Vivid),
**Camera Pro**: ISO lock, white balance, manual focus, exposure (some marked "available
soon" in 2023; iPhone-dependent). **Camera Chroma Key** (⋯ menu): on/off, colour picker
(green/blue/etc.), Similarity + Sensitivity sliders (higher = more of you disappears;
~8/8 worked for Walsh; shadows/fuzzy hairline trade-off), then BG backgrounds: preset,
moving/video backgrounds, or your own photo, with flip controls.

**Desktop (MidnightMan LxkmWXR6dVs; Feyrer E4ocKeQxTcc/mVwGPGMKrzQ):**
1. Download from prismlive.com PC tab (Windows 10/11 64-bit in 2022; ⚠️ macOS came later),
install, sign in. Layout is OBS-like: scenes left, sources centre, audio mixer,
channel banner top (log into Twitch/YouTube/Facebook/Twitter/custom RTMP), Go Live +
Record, PRISM widgets right panel. Turn **Studio Mode off** if two preview screens
overwhelm.
2. Settings: General (⚠️ 2022 advice "make sure watermark is not enabled" — pre-Plus);
Output (1920×1080, output-settings guide auto-applies Twitch/YouTube/Facebook
recommendations, 60 fps if PC allows, simple mode, ~6000 kbps video bitrate,
**GPU encoder over software/CPU encoder**; if lagging: advanced → preset superfast/
ultrafast, lower bitrate); Recording (path, high quality, MP4 for editor compatibility
despite corruption risk, optional replay buffer); Audio (mic/aux devices, desktop
audio); Video canvas 1920×1080; Hotkeys (scene/source toggles, pairable with Elgato
Stream Deck).
3. Scenes/sources like OBS: Video Capture Device (webcam/capture card), Display Capture
(full or drawn partial area), Window Capture, Image, Video/Music, Web (browser URL),
Text, plus PRISM sources (below). Profiles + scene collections (Feyrer creates fresh
"game stream" profile/collection, disables default audio devices to pick his own).
OBS plugins can be installed manually into the PRISM folder (Spout2 — reused
How to VTuber); standard OBS audio/video filters apply to sources.
4. Audio routing trick: add capture-card audio as Mic/Aux 2 **in Settings** so it applies
across all scenes (as a source it would be scene-only); monitor-and-output to hear
game audio; if desktop audio duplicates it, set capture source to monitor-only + mute
output so only one path records.
5. Go Live → per-channel stream info in the popup → Go Live again. Chat icon opens
merged multi-platform chat; reply in-app. Stop ends all channels.

### Overlays / widgets / alerts

- **Built-in PRISM widgets (desktop + mobile):** PRISM Chat (merged chats, styles, font
size), viewer-count, text templates (social banners, captions, graphical titles;
detailed settings for font/bold/italic/size/colour), PRISM stickers + GIPHY stickers
(search/trending; pair with hotkey to toggle), music playlist (local files or PRISM's
copyright-free music), audio visualizer (transparent, stretches across scene),
background templates, clock/countdown timer, drawing tool, QR/socials, media/playlist.
(LxkmWXR6dVs, C12nttknsFE, Vela reused.)
- **Alerts are not native** — route is a **web/browser source URL** from StreamElements
or Streamlabs (mobile: Web layer/widget link; desktop: Web/Browser source at
1920×1080 with **Control Audio via PRISM** ticked so alert sounds play).
Feyrer's desktop workflow (mVwGPGMKrzQ, E4ocKeQxTcc): screenshot each PRISM scene →
StreamElements overlay at stream canvas size → upload screenshot as hidden guide layer
→ add Alert Box (subscriber/member/Superchat/tip for YouTube; follower etc. for
Twitch), customise image/video, duration, volume, text layout/fonts, variations,
TTS for donation messages, in/out animation → add labels (latest subscriber/tipper/
Superchat), chat, goals/countdown/event lists as needed → **Copy Overlay URL** → paste
into PRISM Browser source per scene → test with StreamElements **Emulate**. Edits only
appear in PRISM after **Save** in StreamElements. Free overlay themes give ready-made
game/talk/BRB/starting/ending scenes, each its own Browser source; social handles are
edited in the overlay's rotator widget. Scrolling text: PRISM Text source + Scroll
filter (right-click → Filters → +).
- Mobile image layer = transparent PNG overlays/logos (zuNdhjrP99s). Animated overlays
on mobile likewise via StreamElements web URL (RACCOON, not downloaded).

### Chat on screen

- **PRISM Chat widget** (mobile My Studio → Widgets; desktop PRISM Chat source): shows
chat **on the stream itself**, merging all multistream platforms' chats into one box
(Vela: Facebook/YouTube/Twitch integrated; preview per platform). Customise style
(e.g. Style 1/Style 4 disappearing messages after ~15 s), font, opacity, text colour,
background/theme. Drag/pinch-resize/rotate; toggle by tapping in My Studio; can keep
**two chat widgets** in different styles/positions and switch (25BgsLNTflU).
- Reading chat privately while live: Android floating bubble/PRISM icon; iPhone back in
app; desktop merged chat panel with reply (zuNdhjrP99s, LxkmWXR6dVs).

### Camera / screen modes, effects, beauty, AR

- Modes: Camera Live, Screen Live (screencast scenes can include chat/web/image/VTuber
layers — ⚠️ Cpaws 2023-05 said game+VTuber couldn't combine; by Nov 2023 MidnightMan
adds a VTuber layer over gameplay, so that limitation is outdated), VTuber (2D PNG /
3D avatar), VIDEO record, PHOTO.
- Beauty: presets **Sharp / Cute / Natural** + sliders (skin smoothing, eyes, nose,
chin, cheekbone) in mobile Camera mode, desktop PRISM Camera source, and Lens
(C12nttknsFE, LxkmWXR6dVs, _CCulBP-0o4). Colour filters/correction (gamma/contrast/
saturation/hue, colour multiply) in Lens; ⚠️ Hawkdive quirk: no reset-to-default —
values must be typed back to zero manually.
- Virtual background: desktop PRISM Camera + Lens: blur, remove background (no green
screen; "not perfect"), preset backgrounds. Mobile: Camera Chroma Key with real
green/blue screen + preset/moving/custom backgrounds (i18b3fGFMQU). Green-screen tips:
light the screen evenly (multiple lights/panel), matte not gloss, iron creases,
stand 2–3 ft+ from screen to avoid shadows, widest screen possible (3 m+ fabric).
- Stickers/GIPHY/drawing are the "AR-ish" layer; no dedicated AR-mask tutorial found.

### 3D VTuber / VRM / mocopi

- ⚠️ **Thin tutorial coverage.** No substantive English tutorial dedicated to PRISM's 3D
Avatar (VRM import, face tracking) was found in 20 searches; results were PNGtuber
videos or other apps. What tutorials do show: VTuber mode avatar reacts to mic/face
(Brandon: "listen to your microphone and adjust and jump up and down" — that's the 2D
avatar), preset/custom avatars downloadable in-app, VTuber layer over screencast.
- **mocopi (Sony, zfvBwB0sEc8, 2025-11-04):** official promo — mocopi motion-capture
data transfers to the PRISM mobile app, combining **facial tracking (PRISM VTuber
mode) + full-body tracking (mocopi sensors)** for phone streaming; description links
the official guide "how-to-use-mocopi-for-motion-capture". Promo only — no setup
steps, pricing, or limitations shown. Prior notes: 3D face tracking is capped at
30 min on free tier (Plus unlimited) — ⚠️ verify current cap.

### PRISM Lens / CONNECT (phone as webcam)

- **Lens = virtual webcam app (PC/Mac)** taking a webcam or phone input, applying
beauty/background/colour effects, and exposing **PRISM Lens 1/2/3** (three presets/
cameras) as a capture device to OBS, Discord (Settings → Voice & Video → camera),
StreamYard, PRISM Desktop, etc. Setup gotchas (Hawkdive): set camera device
properties first — default may be YUY2, 5 fps, low res; set 1280×720/1920×1080,
30 fps, MJPEG. Output resolution/quality selectable.
- **CONNECT / mobile linkage:** in Lens (or Desktop PRISM Mobile source) choose
"Connect PRISM Mobile" → QR code → phone PRISM app CONNECT tab → scan → choose what
to share (Camera / VTuber Share / screen), video-only option avoids double audio,
beauty/colour options for webcam use. In Desktop it arrives as **Video Capture
Device (PRISM Lens)**; green phone background + Chroma Key filter for transparent
avatar (Vela, How to VTuber, MidnightMan — reused). Same Wi-Fi assumed.
- **Remote control / stream deck:** phone CONNECT also remote-controls Desktop stream —
toggle chat/stickers/music/avatar, custom decks of one-tap actions (LxkmWXR6dVs,
Vela reused).
- **Post-Plus Lens experience (CREATE with JAY, 2025-09-29):** phone-as-webcam works,
best at **1080p landscape** output (Settings → landscape 1080, "crispy"); three
camera slots (Lens 1/2/3); blur available. ⚠️ Watermark that "was free at first"
now costs **$9.99/mo** to remove; quirk: watermark may **not show in Lens preview
but appears in the destination app** (bottom of frame in StreamYard/Zoom-style
calls; in his OBS test it was off — inconsistent), and he had to re-dismiss/
re-toggle it repeatedly. Audio quirk: don't use the phone/Lens as audio source in
call apps or it conflicts ("camera being used as audio source somewhere else").
Verdict: pay only if heavy long-term call/stream use, otherwise a dedicated webcam
(Logitech Brio/Elgato Facecam) may be smarter despite higher upfront cost.

### PRISM Desktop (PC)

- OBS-alternative positioning: OBS-like scenes/sources/filters/plugins **plus** built-in
multistream, merged chat, templates/widgets, Lens/phone integration, drawing —
"jam-packed", easier settings (output guide auto-configures per platform).
Caveat from MidnightMan himself: **uses more CPU than OBS**.
- 2022 tutorial: Windows-only, "Mac hopefully soon" ⚠️ (Mac version exists later —
Feyrer "Prism For Mac", not downloaded; prior notes: Classic Win+macOS Apple Silicon,
v6 Windows-only OBS-based). Desktop has **no native PNGtuber/3D avatar creator** —
avatar comes from phone via CONNECT/Lens or external app capture/Spout2 (reused).

### PRISM Plus / watermark experience

- Pre-Plus tutorials (2021–2024) uniformly: "100% free", "free multistreaming, no
catches", "completely free… grand total price of free" (zuNdhjrP99s, C12nttknsFE,
E4ocKeQxTcc, 25BgsLNTflU, i18b3fGFMQU, LxkmWXR6dVs). ⚠️ All stale since 2025-07-28.
- Post-Plus evidence in tutorials: CREATE with JAY (2025-09-29) — Lens watermark
removal $9.99/mo, framed as a surprise paywall; Mellonn21 (2025-08-30, Russian,
transcript studied) — Plus is **€9.99/mo or €89.99/yr in his region** (prices vary
by region); what was taken from free: **multistreaming** (⚠️ his still worked —
possibly grandfathered/bug because destinations were connected pre-Plus; other
streamers told him multistream is blocked without Plus), **on-screen sources cut
from unlimited to 2** (multichat/alerts/GIF/music etc. — he calls this + multistream
the critical losses for customising a stream), some **bitrate/quality options**
reduced/paid, some **fonts** paid. He still calls the app "really great/important"
and the subscription unsurprising — only the price was in question. No English
creator review of Plus itself found; pricing/feature split must come from official
Plus page (prior notes: $9.99/mo or $79.99/yr US, 2-week trial, covers
Desktop+Mobile+Lens; free = 1 channel, ads/watermark/outro, 2 mobile overlays,
1 screencast scene).
- Watermark history is messy: 2022 desktop tutorial says just disable watermark in
General settings; older mobile videos show outro watermark removal tips
(ALDEV TM 2022, Mitanshu Thakur — not downloaded); official "Hiding Watermark" guide
vs Plus page conflict already flagged in PNGtuber notes. ⚠️ Do not promise
watermark-free free streaming in 2026 without in-app verification.

### Troubleshooting / quirks / limitations reported by creators

- **Orientation lock:** cannot change portrait/landscape after Go Live; rotating
mid-stream messes resolution — set + lock rotation before going live (C12nttknsFE,
Cpaws reused). Portrait on Twitch/YouTube = black bars.
- **iOS vs Android:** chat bubble/floating controls Android-only; iPhone must return to
app. Facecam-over-screencast timeline differed by OS (2023). Camera Pro features
device-dependent.
- **Audio duplication:** capture-card/desktop double audio — monitor-only fix (desktop);
phone-share double audio — use video-only (CONNECT); Lens audio conflicts in
OBS/StreamYard (2025 review).
- **Performance:** Desktop uses more CPU than OBS; use GPU encoder, superfast/ultrafast
preset, lower bitrate if lagging. Mobile: adaptive quality/bitrate settings for
on-the-go networks (Brandon: 720p, adaptive, 4000 kbps max).
- **Lens defaults:** wrong device format/fps/resolution until manually set (MJPEG,
30 fps); colour-correction has no reset button; background removal imperfect.
- **StreamElements alerts:** must Save overlay before PRISM updates; test via Emulate;
screenshot-guide layer must be hidden or it shows on stream.
- **RTMP source widget:** black bars beside model, "a little scuffed"; if it won't
connect, delete + re-add source and Go Live again (NeoMawz, reused).
- **Sponsored-creator bias:** most polished tutorials are sponsored; limitations are
under-reported. Independent/post-Plus voices (CREATE with JAY, Mellonn21) are
notably more critical, mainly about the paywall.
- **"Zero-subscriber YouTube mobile streaming"** claim (Walsh 2021, Vela 2023) ⚠️ —
platform rules change; verify before relying on it. TikTok/Instagram streaming is
via Custom RTMP stream key if the account has one, not a built-in destination
(zuNdhjrP99s) ⚠️.

## 3. ⚠️ Outdated / conflicting claims

- ⚠️ **"100% free / free multistreaming" (every 2021–2024 tutorial)** — stale since
**PRISM Plus launched 2025-07-28**. Multistream (≤6), watermark/ad/outro removal,
extra overlays/scenes are now Plus ($9.99/mo). Any workflow above that toggles
multistreaming assumes Plus today.
- ⚠️ **Watermark:** "just disable it in settings" (2022 desktop) vs outro-watermark
removal-tip videos (2022) vs official hiding-watermark guide vs Plus-page
"removal is a Plus feature" vs 2025 Lens review ($9.99/mo to remove). Conflicting;
verify in current app per surface (mobile/desktop/Lens/custom RTMP).
- ⚠️ **Desktop platforms:** "Windows only, Mac coming soon" (2022) is outdated;
Classic/v6 split (prior notes) postdates these tutorials. Check which desktop
version a tutorial shows before following UI steps.
- ⚠️ **Game + VTuber combined:** impossible (Cpaws, 2023-05) → VTuber layer over
screencast (MidnightMan, 2023-11) → revamped screencast (2024 update). Use the
newest workflow.
- ⚠️ **Facecam over mobile screencast:** "early 2024 Android, iPhone unknown"
(2023-11) → Android facecam returned June 2024, iOS still blocked by limitations
then (MG5fjmnPno4). Current iOS status unverified by these tutorials.
- ⚠️ **Multistream "beta", ≤6 destinations** (Brandon 2023) vs later Plus marketing
"up to 6" — count consistent, but free-vs-paid status flipped.
- ⚠️ **YouTube subscriber threshold / TikTok destination** claims — see above;
single/sponsored sources, platform-dependent.
- ⚠️ **Sponsored tutorials** (MidnightMan ×3 here, Feyrer ×3, Brandon, Vela, Cpaws):
feature demos are reliable, value judgements ("game-changing, free") are not —
especially post-Plus.
- ⚠️ **3D VTuber/VRM + mocopi:** only a 1:29 official promo; no creator tutorial
verifying setup, tracking quality, VRM import limits, or the free-tier 30-min
face-tracking cap. Treat as marketing until tested.

## Sources

New downloads and reused videos are cited inline by URL in the inventory tables above.
Official references (from prior research): https://prismlive.com/en_us/mobile.html ·
https://prismlive.com/en_us/desktop.html · https://prismlive.com/en_us/plus.html ·
https://guide.prismlive.com/mobile/guides/vtuber/how-to-use-mocopi-for-motion-capture
(linked from Sony mocopi video description).
