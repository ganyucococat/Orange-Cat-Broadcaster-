# PRISM Live Studio — entire functionality reference notes

Researched 2026-12-14 for Cat (who wrote "Prisma Live"; the product is **PRISM Live Studio**
by **NAVER Corp.**). This expands the earlier PNGtuber-only research
(`~/workspace/pngtuber-research/notes-prism.md`, 12 tutorials) to the whole product:
mobile app, PC app (Classic + Version 6), PRISM Lens/CONNECT, pricing, account/channel,
technical details, and limitations.

**Method:** official sources first — prismlive.com, the full guide.prismlive.com
(enumerated via its llms.txt index, 459 pages), app-store listings, PRISM Medium —
plus YouTube tutorials downloaded and studied via captions/transcripts:
**12 new general tutorials** (20 searches, 205 unique videos found) + **5 reused**
from the prior PNGtuber set + the prior 12 PNGtuber tutorials. Local files in
`~/workspace/prism-research/tutorials/` (288 MB) with cleaned transcripts.
Anything marked ⚠️ is unverified, conflicting, or likely outdated — do not treat as fact.
Tutorial claims from 2021–2024 predate PRISM Plus (launched 2025-07-28); their
"100% free / free multistreaming" claims are stale.

## TL;DR

- PRISM is NAVER's all-in-one live-streaming suite in three linked products:
  **Mobile** (iOS 16+ / Android 10+; Camera Live, Screen Live, VTuber 2D/3D, My Studio
  overlays, CONNECT), **Desktop** (Classic: Windows + macOS Apple Silicon; new
  **Version 6**: Windows-only, OBS-based layout/plugins, macOS "coming soon"; the two
  can't co-install), and **Lens** (virtual webcam / phone-as-webcam via CONNECT).
- **Pricing:** Basic is free — 1 channel, 2 overlays, 1 screencast scene, 30-min 3D
  face tracking, with ads/watermark/outro. **PRISM Plus $9.99/mo or $79.99/yr**
  (2-week trial, one subscription covers Mobile + Desktop + Lens, bought via mobile
  in-app purchase) removes ads/watermark/outro and unlocks multistreaming to **6
  channels**, more overlays/scenes/templates, and a Plus-only Live Caption overlay.
  Separate **PRISM Credits** ($9.99/mo = 120, top-ups $0.99–$29.99) pay for AI Live
  Insights + AI Clip (added 2026-10-12). ⚠️ A legacy guide page says the free
  watermark can be hidden in settings; every newer source says removal is Plus-only —
  unresolved, verify in-app.
- **Destinations:** YouTube, Facebook, Twitch, Kick (login shipped Android 2025-10,
  iOS 2026-01), CHZZK, SOOP, NAVER Shopping Live, BAND, custom RTMP.
  **TikTok is not a built-in destination** — custom RTMP only if the account has a
  stream key ⚠️. NAVER TV was removed (iOS v3.13.1). Multistream ≤6 is Plus-only and
  excludes NAVER Shopping Live; desktop multistream is capped at 1080p.
- **Mobile streaming:** up to 1080p60 marketing (1440p added 2026-07 ⚠️ reconcile),
  bitrate/fps controls with adaptive bitrate (~4,000 kbps @720p, ~6,000 @1080p),
  YouTube scheduling/detailed options, in-app merged chat with gaps (no BAND/RTMP
  chat; can't send to Facebook/CHZZK from the All tab), live viewer counts but no
  consumer analytics dashboard found.
- **Camera/screen:** beauty filters, AR effects/masks/stickers, virtual background /
  chroma key, Screen Live game streaming with layers and layout presets, PiP
  facecam, My Studio scenes/overlays/widgets (chat widget native; alerts/goals are
  **not native** — creators pipe StreamElements/Streamlabs browser URLs in),
  BGM/SFX, waiting/intro screens. Video editing was removed Jan 2025; recording +
  AI clips remain.
- **VTuber:** 2D PNGtuber (emotions × 4 states, mic-volume mouth, tap-to-switch
  emotions live — full detail in prior notes) and 3D avatar (VRM/VRoid import, face
  tracking, Sony mocopi body tracking, pose/camera movement). **Correction to prior
  notes:** in Screencast mode PNGtuber emotions cannot switch live (preset default
  only). **No native PNGtuber creator on PC** — phone avatar reaches PC via CONNECT
  green background + chroma key, or external apps via Spout2.
- **CONNECT/Lens:** officially **Wi-Fi + QR only** (no documented USB mode);
  Camera/Screen/VTuber feeds with adjustable resolution/bitrate. In Desktop V6 the
  separate Lens app is no longer needed (built-in Mobile source + Lens filter);
  standalone Lens (3 virtual cameras) is the route into OBS/Zoom/Classic. Free
  Lens/mobile-sync feed is watermarked; Plus removes it. ⚠️ No official latency or
  max resolution/bitrate figures.
- **Desktop:** OBS-like scenes/sources/filters, templates, built-in multistream and
  merged chat, virtual camera, encoders x264/x265/NVENC/AMD/Intel/AV1-H.265, 4K
  single-stream. V6 drops Music Playlist, Drawing Mode, Remote Control; plugin
  compatibility is OBS-engine-version gated. Tutorials report higher CPU use than OBS.
- **Account/monetisation:** service-link vs RTMP (RTMP = no chat/viewer count),
  per-platform broadcast info, monetisation is platform-native (SuperChat, CHZZK
  alerts, in-app YouTube ad controls on mobile); no PRISM-native tips/analytics
  product for consumers found.

## Feature map by platform / tier

| Area | Mobile | Desktop Classic | Desktop V6 | Lens |
|---|---|---|---|---|
| OS | iOS 16+, Android 10+ (13+ rec.) | Windows, macOS Apple Silicon | Windows only (macOS ⚠️ coming) | Windows/macOS virtual cam |
| Stream/record | Yes, ≤1080p60 (1440p ⚠️) | Yes, 4K | Yes, 4K | No (camera feed only) |
| Multistream | Plus, ≤6 | Plus, ≤6, ≤1080p | Plus, ≤6, ≤1080p | — |
| Scenes/sources | My Studio layers, overlay caps by tier | OBS-like | OBS-like + plugins | Beauty/bg filters |
| PNGtuber create/run | Yes (2D + 3D) | No | No (Mobile source) | No (passes phone feed) |
| Virtual camera | Via CONNECT | Yes | Yes | Yes, 3 cams |
| Free-tier marks | Ads/watermark/outro | ⚠️ scope ambiguous | ⚠️ scope ambiguous | Watermarked feed |

## Key workflows (summary; detail in Parts 1–3)

1. **Mobile go-live:** pick mode (Camera/Screen/VTuber) → arrange layers/overlays in
   My Studio → Ready → choose destination(s) or Custom RTMP → multistream toggle
   (Plus) → quality → Go Live. Chat appears in-app (Android chat bubble; iPhone
   notifications/Superchat TTS per 2024 tutorials).
2. **Overlays/alerts:** native chat widget and templates in My Studio; alerts/goals
   via StreamElements/Streamlabs alert-box URL added as Browser/Web source
   (Control Audio via PRISM) — desktop and mobile.
3. **Phone avatar into OBS:** phone VTuber mode on green background → CONNECT (QR,
   Wi-Fi) → Lens virtual camera or Desktop V6 Mobile source → chroma key in OBS.
4. **Desktop stream:** scenes/sources like OBS → link services or RTMP → broadcast
   info per platform → multistream (Plus) → merged chat panel while live.

## Comparison

- **vs OBS:** PRISM is mobile-first all-in-one (destinations, chat, overlays,
  avatar, multistream built in, subscription-gated); OBS is desktop modular/free
  with far deeper plugin/source control but DIY setup for chat/alerts/multistream.
  PRISM Desktop V6 is literally OBS-engine-based with a friendlier shell.
- **vs Streamlabs Mobile / CameraFi:** brief, non-official comparisons in Part 2;
  pricing claims in roundups are often pre-Plus and stale ⚠️.

## Design-pattern takeaways

1. **All-in-one beats modular on mobile** — destinations, chat, overlays, avatar and
   encoder in one app; the cost is caps and paywalls where OBS has plugins.
2. **Tier gating by count** (channels, overlays, scenes, tracking minutes) rather
   than by feature removal — free tier stays usable, limits bite at growth points.
3. **Watermark/ads/outro as the free-tier tax**, removed by one cross-device sub.
4. **Phone as peripheral**: CONNECT/Lens turns the phone into webcam/avatar source
   for PC — QR pairing, Wi-Fi only, chroma-key transparency instead of alpha.
5. **Avatar modes as stream modes**, not separate apps: 2D image states and 3D VRM
   sit beside Camera/Screen in the same layer system.
6. **Chat aggregation with honest gaps**: merged chat, but per-platform send/read
   asymmetries (RTMP/BAND/Facebook/CHZZK) leak through the abstraction.
7. **AI as a second currency**: Credits separate from Plus for insights/clips —
   usage-based pricing layered on subscription.
8. **Tutorials age fast**: pricing/destination/UI changes (Plus, Kick, NAVER TV
   removal, editor removal) invalidate most pre-2025 tutorial claims.
9. **Regional platform gravity**: CHZZK/SOOP/BAND/NAVER Shopping Live support
   reflects NAVER's Korean ecosystem; TikTok absence is the notable gap.

## How this document is organised

- **Part 1** — official sources: mobile app, pricing, overview (181 source URLs).
- **Part 2** — PC app, CONNECT/Lens, account/channel, technical, limitations.
- **Part 3** — YouTube tutorials: inventory (12 new + 5 reused) and findings.
- **Appendix** — PNGtuber summary and pointer to prior notes, with corrections.

---


# Part 1 — Official sources: mobile app, pricing & overview



Researched 2026-12-14 from **official sources only**: prismlive.com, guide.prismlive.com
(full guide enumerated via its `llms.txt` index; all 155 Mobile + 11 PRISM Plus/Credits +
draft/legal `.md` pages fetched and searched), Apple App Store / Google Play listings,
and the official Medium publication feed. Companion file:
`~/workspace/pngtuber-research/notes-prism.md` covers the 2D PNGtuber in depth — this file
does not redo that detail, and flags where official sources correct/extend it.
Anything marked ⚠️ is unverified, conflicting, or likely outdated — do not treat it as fact.
Prices are USD (US storefront) unless stated; local-currency IAP pricing varies by region.

## TL;DR

- **PRISM Live Studio** by **NAVER Corp.** is an all-in-one live-streaming/recording app
  family: **Mobile** (iOS/Android), **Desktop** (Classic for Windows/macOS + new OBS-based
  Version 6, Windows only), and **PRISM Lens** (PC webcam-effects app).
  https://prismlive.com/en_us/ · https://prismlive.com/en_us/desktop.html
- Mobile modes: **CONNECT, LIVE (Camera / Screen / VTuber), VIDEO, PHOTO, My Studio**
  (overlays). https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md
- **PRISM Basic is free** (1 channel, 2 overlays, 1 screencast scene, 30-min 3D face
  tracking, ads/watermark/outro shown). **PRISM Plus is $9.99/mo or $79.99/yr** with a
  **2-week free trial** for first-time subscribers; one subscription covers Mobile +
  Desktop + Lens; bought only via Apple/Google in-app purchase in the mobile app.
  https://prismlive.com/en_us/plus.html · https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md
- New since the PNGtuber notes: **PRISM Credits** (separate from Plus) pay for AI features
  — **AI Live Insights** and **AI Clip** — launched with iOS v3.13.0 / Android v5.4.0
  (2026-10-12). Credits: $9.99/mo for 120, or top-ups 10/$0.99, 50/$4.99, 100/$9.99,
  300/$29.99. https://guide.prismlive.com/prism-plus-and-credits/prism-credits.md ·
  https://guide.prismlive.com/mobile/feature-update/ios-update.md
- Destinations (current Getting Started list): **YouTube, Facebook, Twitch, KICK, CHZZK,
  SOOP, NAVER Shopping Live, BAND, or any RTMP URL**. **TikTok is not a built-in
  destination** in any official source read; **NAVER TV was removed** in iOS v3.13.1
  (2026-10-22) even though several official pages still list it ⚠️.
  https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
- Multistreaming (up to **6 channels**) is a Plus feature; NAVER Shopping Live cannot
  multistream. https://prismlive.com/en_us/mobile.html
- Headline quality: **1080p 60fps** marketed; **1440p broadcast support added** in
  iOS v3.12.0 / Android v5.3.0 (2026-07) — marketing pages still say 1080p ⚠️.
  https://prismlive.com/en_us/mobile.html ·
  https://guide.prismlive.com/mobile/feature-update/android-update.md

## Corrections / extensions to the prior PNGtuber notes

1. **Screencast PNGtuber emotions cannot be switched live** — official Screencast guide:
   "changing the PNG Tuber's emotions in real time is not supported during game
   streaming. Instead, you can set a default emotion in the avatar settings menu
   beforehand." This resolves the prior notes' conflicting Instagram claim: mid-stream
   emotion switching works in VTuber mode, not in Screencast-overlay mode.
   https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md
2. **Kick now has login integration** (Android v5.0.0, 2025-10-04; iOS v3.10.0,
   2026-01-12), superseding the guide's Custom RTMP page which still says Kick login is
   unsupported ⚠️. https://guide.prismlive.com/mobile/feature-update/android-update.md ·
   https://guide.prismlive.com/mobile/guides/streaming/rtmp/using-custom-rtmp.md
3. **NAVER TV integration removed** (iOS v3.13.1, 2026-10-22, "as the service has
   ended"); mobile FAQ + mobile marketing FAQ still list NAVER TV ⚠️.
   https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
   https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
4. **Video editing was removed** from the mobile app (iOS v3.6.0 / Android v4.6.0,
   Jan 2025), after a Medium discontinuation notice (2024-11-26). FAQ/marketing copy
   still says "record and edit" ⚠️. https://guide.prismlive.com/mobile/feature-update/ios-update.md ·
   https://medium.com/prismlivestudio/notice-the-video-editing-feature-of-the-prism-mobile-app-will-be-discontinued-0b6640d513e9
5. **Live Caption overlay is Plus-only** (new row in the official Plus comparison table;
   Android v5.5.1 "What's new" adds real-time caption overlays, 2026-12-11). The guide
   page for it is still a stub ("guide to be written") ⚠️.
   https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md ·
   https://guide.prismlive.com/mobile/guides/widgets-and-effects/live-caption-widget/using-live-caption-overay.md ·
   https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US
6. **3D VTuber grew**: pose support (2026-05), camera movement (2026-07), Sony mocopi
   full-body mocap (2025-10) — so Getting Started's "*Body tracking and pose to be
   updated by the end of 2025" is stale ⚠️.
   https://guide.prismlive.com/mobile/feature-update/ios-update.md ·
   https://guide.prismlive.com/mobile/guides/vtuber/how-to-use-mocopi-for-motion-capture.md

## The official guide — structure (enumerated 2026-12-14)

Index: https://guide.prismlive.com/llms.txt (GitBook; every page has a `.md` variant).
459 pages total. Top-level sections by page count:

| Section | Pages | Notes |
|---|---:|---|
| Mobile | 155 | Overview, Guides, Help & FAQ, Announcement, Feature Update |
| Desktop Classic | 154 | Classic Windows/macOS app |
| Desktop | 49 | New OBS-based Version 6 |
| Lens | 40 | PRISM Lens PC app |
| prismobs | 27 | ⚠️ appears to be a further/legacy desktop-variant section |
| PRISM Plus and Credits | 11 | Plus + Credits overviews, guides, help, announcements |
| Drafts (mobile/pc/lens) | 11 | ⚠️ draft copies incl. a duplicate Plus page — ignore |
| Legal | 2 | Terms of Use, Privacy Policy |
| Effects / misc | 5 | incl. "How to live stream on YouTube", NDI (Windows) |

Mobile section breakdown: Guides — Error Solution 38, Features 25, Widgets & Effects 21,
Streaming 21, VTuber 5, B2B 2, Getting Started 1 (+ section index pages);
Help & FAQ 13 pages (Account, Live Streaming, My Studio and Effects, External Devices,
Others, App Errors, PRISM Plus Subscription, PRISM Credits, AI Live Insights, AI Clips,
AI Live Insight and AI Clips, AI Feature Errors, FAQ index);
Announcement — General 9, Service Disruption 5; Feature Update — iOS 1, Android 1
(changelogs back to 2024-08). Source for all counts: https://guide.prismlive.com/llms.txt

⚠️ Guide quality is uneven: newest pages (2026) are detailed and version-tagged, while
older FAQ/marketing-derived pages still contain pre-Plus, pre-Kick-login and NAVER TV
material. Where they conflict, this file prefers changelogs + Plus/Credits pages +
store listings, and flags the rest.

## Product overview / developer / platforms / versions

- Developer/seller: **NAVER Corp.** (South Korea); contact prismlive@navercorp.com;
  official Discord https://discord.com/invite/e2HsWnf48R; Medium
  https://medium.com/prismlivestudio. https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
- History: mobile app first released as beta **November 2017**, full release **2019**;
  NAVER claims users in "over 200 countries".
  https://guide.prismlive.com/mobile/guides/b2b/b2b-product-for-utilizing-prism-app-for-corporate-services.md
- App family: **Mobile** (iOS/iPadOS/Android), **Desktop Classic** (Windows 10/11 64-bit;
  macOS Apple Silicon, Ventura 13+), **Desktop Version 6** (new, OBS-based layout/plugins,
  Windows only, macOS "coming soon"; installing it removes Classic — they cannot
  co-exist), **PRISM Lens** (PC face-effects/webcam app; its effects are built into
  Desktop v6 as Lens Filter). https://prismlive.com/en_us/desktop.html ·
  https://prismlive.com/en_us/
- Mobile app identity: iOS "PRISM: Live Streaming App" (bundle `com.navercorp.prism`,
  App Store id1319056339, Social Networking, 331.7 MB, 4.6★ / ~6.7K ratings US);
  Android "PRISM Live Studio: Games & IRL" (`com.prism.live`, 4.6★ / ~148K reviews,
  10M+ downloads, Teen). https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US
- Current versions at research date: **iOS v3.13.2** (2026-11-13, "Bug fixes and
  improvements"; v3.13.1 2026-10-22 removed NAVER TV + Custom RTMP format checks;
  v3.13.0 2026-10-12 added AI Live Insight/Clip + Credits) and **Android v5.5.1**
  (updated 2026-12-11; "What's new": microphone capture using Accessibility, real-time
  caption overlays, AI-clip auto captions/caption editing/auto reframing/range
  adjustment, email shown in My Account). ⚠️ Guide changelogs stop at iOS v3.13.0 /
  Android v5.4.0, so 3.13.1–2 / 5.5.x detail comes from the store listings only.
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US ·
  https://guide.prismlive.com/mobile/feature-update/ios-update.md
- Mobile positioning (store copy): "live streaming tool app that supports camera live,
  game casting, and VTubing broadcasts", enhanced with effects, videos, images, music.
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
- Awards claimed on mobile page: Red Dot winner 2020 (interface design), iF Design
  Award 2020. https://prismlive.com/en_us/mobile.html
- B2B variant: **B2B PRISM Live Studio** via NAVER Cloud Platform (Media category) for
  companies embedding PRISM as their service's streaming tool; Plus page says B2B
  includes all Plus features plus customisation, analytics and dedicated support.
  https://prismlive.com/en_us/plus.html ·
  https://guide.prismlive.com/mobile/guides/b2b/b2b-product-for-utilizing-prism-app-for-corporate-services.md
- Official Medium is effectively dormant for announcements: latest post in the feed is
  2025-04-16 ("Introducing the New User Guide"); Plus (2025-07) and AI/Credits (2026-10)
  were announced in the guide/store listings instead. Older Medium posts remain useful
  for feature history (e.g. PNG Tuber launch 2023-04-27, 3D VRM 2024-10-24, video-editing
  discontinuation 2024-11-26). https://medium.com/prismlivestudio

## Pricing — Basic vs Plus (verified 2026-12-14)

**PRISM Plus: $9.99/month or $79.99/year** (annual = 33.3% off vs 12× monthly),
**2-week free trial for first-time subscribers**. Confirmed identically on the Plus
marketing page, the guide Plus page, and the App Store IAP list (Plus Monthly $9.99 /
Annual $79.99). Korean pricing in the guide: ₩11,900/mo, ₩89,900/yr.
https://prismlive.com/en_us/plus.html ·
https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md ·
https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339

- History: everything was free until Plus launched **2025-07-28** (announced
  2025-06-05); Lens joined Plus **2025-08-25**. Basic features stay free; charges only
  if you opt in. https://guide.prismlive.com/mobile/announcement/general/upcoming-subscription-model-for-prism-live-studio.md
- Subscribe **only in the mobile app** (Plus button top-right → Go to Subscribe), payment
  **only via Apple/Google in-app purchase**; one subscription covers Mobile + Desktop +
  Lens **on the same PRISM account** (Desktop/Lens need an app restart to activate).
  https://guide.prismlive.com/prism-plus-and-credits/prism-plus/guides/start-and-manage-subscription.md ·
  https://guide.prismlive.com/prism-plus-and-credits/prism-plus/guides/help.md
- Trial is **once only**; if ineligible (prior trial/subscription or store policy) you
  may be charged immediately. Cancel stops renewal; benefits run to period end; cancel
  ≥24h before renewal. Refunds go through Apple/Google, not NAVER. Account deletion is
  blocked while a Plus subscription is active.
  https://guide.prismlive.com/mobile/help-and-faq/prism-plus-subscription.md

### Feature comparison (official table, guide + plus.html agree)

| Mobile | Basic (free) | Plus |
|---|---|---|
| Streaming channels (multistream) | 1 | 6 |
| Overlays on screen | 2 | 3+ (per-type caps, see Source limits) |
| Live Caption overlay | — | ✓ |
| Screencast scenes | 1 | Unlimited |
| 3D VTuber face tracking | 30 min | Unlimited |
| Beauty effects | Free version | Premium |
| Remove ads | — (ads shown) | ✓ |
| Remove watermark | — (watermark shown) | ✓ |
| Remove outro | — (outro shown) | ✓ |

Desktop rows: channels 1→6; **dual-output channels 2→6**; scene/text/chat-background
templates free→premium (text templates premium "Coming Soon" in guide ⚠️); ad removal.
Lens rows: face retouch/makeup/advanced facial adjustments/face effects/color filters
free→premium; watermark + mobile-sync watermark removal.
https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md ·
https://prismlive.com/en_us/plus.html

- ⚠️ **Mobile dual output**: the Plus marketing hero also claims Basic "Dual output
  streaming to 2 channels" and Plus "Dual output streaming to 3 or more channels", but
  the comparison table only lists dual output under Desktop, and no mobile guide page
  documents dual (horizontal+vertical) output. Treat mobile dual-output limits as
  marketing-only/unverified. https://prismlive.com/en_us/plus.html
- ⚠️ **Ads/outro mechanics are undocumented**: official sources say Basic shows "ads,
  watermarks, and outros" and Plus removes them, but no guide page explains where ads
  appear, or what the outro contains/how long it is. (Intro, by contrast, is a user-made
  pre-stream video/image sequence — see Scenes.) https://prismlive.com/en_us/plus.html ·
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- ⚠️ **Watermark conflict (unresolved)**: the guide page "Hiding Watermark" still says
  the watermark appears **10 seconds every 50 seconds** by default and can be hidden
  free via My page → Settings → "Conceal watermark" (except Custom RTMP, where it is
  always shown): https://guide.prismlive.com/mobile/guides/features/watermark/hiding-watermark.md
  But the Plus page/table, the 2025-06-05 announcement, the Live Streaming FAQ
  ("Watermark removal is a PRISM Plus feature. Subscribe to Plus, then enable it in
  Settings → Live Settings") and the AI Clip guide ("For Basic users, clips keep the
  watermark… PRISM Plus subscription is required to remove the watermark") all say
  removal is Plus-only. Most likely the Hiding Watermark page is pre-Plus legacy that
  was never updated — but it has not been retracted, so **verify in-app** before
  promising a watermark-free Basic stream, especially via Custom RTMP.
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md ·
  https://guide.prismlive.com/mobile/guides/features/ai/creating-ai-live-insight-and-ai-clip.md

### PRISM Credits (separate from Plus)

- Credits pay per use for AI features (AI Live Insights, AI Clip); **no Plus needed**;
  mobile-only purchase/use (desktop "coming soon"). Subscription **$9.99/mo = 120
  credits** (valid 1 month); top-ups **10/$0.99, 50/$4.99, 100/$9.99, 300/$29.99**
  (~$0.10/credit, valid 5 years). Subscription credits are spent first. Email
  verification required once at first payment. App Store IAP list matches these prices.
  https://guide.prismlive.com/prism-plus-and-credits/prism-credits.md ·
  https://guide.prismlive.com/prism-plus-and-credits/prism-credits/guides/buy-and-manage-prism-credits.md ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://prismlive.com/en_us/credits.html
- ⚠️ Per-analysis credit cost is not published as a fixed number: the app shows the
  estimate before generating; shorter AI Clip analysis ranges cost fewer credits;
  "credit consumption may change". https://guide.prismlive.com/mobile/guides/features/ai/creating-ai-live-insight-and-ai-clip.md

## Account requirements / login methods

- A PRISM account/login is required to use the app (B2B guide contrasts regular users,
  who "sign up with a major social service account or using an email address", with the
  NAVER Cloud B2B login button). https://guide.prismlive.com/mobile/guides/b2b/connecting-b2b-service-product-based-on-naver-cloud-platform.md
- Login methods (Account FAQ): **email, NAVER, LINE, Facebook, Google, Twitch, X**.
  ⚠️ The FAQ does not mention Apple sign-in; whether it is offered on iOS is unverified
  from official text read. https://guide.prismlive.com/mobile/help-and-faq/account.md
- Logging out **removes set broadcast destinations and My Studio sources**; deleting the
  account does the same and is blocked by an active Plus subscription. Email accounts
  can change password / get a temporary password by email.
  https://guide.prismlive.com/mobile/help-and-faq/account.md
- Plus/Credits are bound to the PRISM account used at purchase — logging in with a
  different login method (e.g. Google vs email) will not show the subscription.
  https://guide.prismlive.com/prism-plus-and-credits/prism-plus/guides/help.md
- Terms: under-19/minor users need parent/guardian consent for paid services; accounts
  for children under 14 are restricted. Store age ratings: iOS 13+, Google Play Teen.
  https://guide.prismlive.com/legal/terms-of-use.md ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US

## Mobile live streaming — destinations & multistream

Current destination list (Getting Started, the most up-to-date official list):
**YouTube, Facebook, Twitch, KICK, CHZZK, SOOP, NAVER Shopping Live, BAND, and any
RTMP URL**. https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md

| Destination | Integration | Notes (official) |
|---|---|---|
| YouTube | Login | Deepest integration: scheduling, category, DVR, latency, license, brand accounts, resume, HEVC (iOS, single-stream), ad monetization + extra delay (2026-07), pre-live link sharing (Android 2026-07), Gifts in chat (2026-10). See YouTube section below. |
| Twitch | Login | Detailed options: game/category, stream language, content classification, branded content, emotes-only + followers-only chat. https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-detailed-options-for-youtube-twitch-and-facebook.md |
| Facebook | Login | Title + publish to timeline or Page. **Groups no longer supported** (Facebook API policy, discontinued 2024-04-25). Page streaming has extra permission requirements. https://guide.prismlive.com/mobile/announcement/service-disruption/facebook-group-streaming-discontinued.md |
| KICK | Login (since Android v5.0.0 2025-10 / iOS v3.10.0 2026-01) + Custom RTMP | Guide RTMP page still claims login unsupported ⚠️ outdated. https://guide.prismlive.com/mobile/feature-update/ios-update.md |
| CHZZK | Listed destination | ⚠️ No dedicated mobile guide page; integration method (login vs RTMP) not documented in pages read. Desktop marketing lists CHZZK multistream + unified chat. https://prismlive.com/en_us/desktop.html |
| SOOP | Listed destination; RTMP stream name from SOOP dashboard | SOOP broadcast-quality fixes shipped 2026-05. https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md |
| BAND | Login (store copy lists YouTube/Facebook/Twitch/BAND login integration) | RTMP URL/key also documented. https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 |
| NAVER Shopping Live | Listed destination | **No multistream, no RTMP.** https://prismlive.com/en_us/mobile.html |
| NAVER TV | ❌ Removed iOS v3.13.1 (2026-10-22) | Still listed in mobile FAQ + marketing FAQ ⚠️ outdated. https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 |
| kakaoTV | RTMP only (stream-key instructions in FAQ) | Not in headline destination lists. https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md |
| Custom RTMP | Manual URL + key, preset list of popular platforms | Format checks/guidance added iOS v3.13.1. Watermark always shown on Custom RTMP per Hiding Watermark page ⚠️ (see watermark conflict). https://guide.prismlive.com/mobile/guides/streaming/rtmp/using-custom-rtmp.md |
| TikTok | ❌ Not a built-in destination | No TikTok mention in the 155-page mobile guide, marketing pages, or store copy read. Only route would be Custom RTMP **if** the TikTok account has an RTMP key/URL — ⚠️ unverified, and TikTok key availability is account/region-dependent. |
| Instagram | ❌ No login integration (desktop guide says so explicitly) | RTMP presets exist on desktop; mobile ⚠️ undocumented. |

- Connect flow: Ready → platform selection → sign in (stays connected); add more via
  My Channel → +; disconnect via My Channel or Settings → Live Service Accounts.
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- **Multistream**: Plus only, **up to 6 channels simultaneously**, toggled in My
  Channels (2+ toggles auto-enable multistream mode); NAVER Shopping Live excluded.
  Store copy claims simulcasting "without extra network usage" (server-side fan-out).
  ⚠️ The Live Streaming FAQ describes multistreaming without mentioning the Plus gate
  (pre-Plus copy). https://prismlive.com/en_us/mobile.html ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
- Always end the broadcast from PRISM: the app may keep transmitting after a platform
  appears to end the stream (RTMP policy differences).
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- Background broadcasting: **Android only** (needs "Allow display over other apps");
  iOS does not support it due to OS policy. Android PiP window can be moved during
  background streaming (v4.9.0). https://guide.prismlive.com/mobile/guides/streaming/configuration/broadcasting-live-stream-in-background.md

### Stream settings (resolution / bitrate / fps)

- Marketed maximum: **1080p 60fps** ("availability depends on your device and
  environment"); **1440p broadcast support added 2026-07** (iOS v3.12.0 / Android
  v5.3.0) ⚠️ bitrate/fps caps at 1440p undocumented.
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://guide.prismlive.com/mobile/feature-update/android-update.md
- Encoding options (tap resolution button on prep screen; **cannot change after going
  live**): resolution (360p/720p/1080p named), bitrate, frame rate (30/60fps),
  keyframe interval (1–2s recommended). FAQ bitrate guidance: 360p 1–2 Mbps,
  720p 2–4 Mbps, 1080p 4–6 Mbps; Adaptive Bitrate guide recommends 4000 kbps @720p,
  6000 kbps @1080p for highest quality. At 1080p some effects may be unavailable;
  Facebook may not support 1080p. https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md ·
  https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-adaptive-bitrate.md
- **Adaptive Bitrate Publish (ABP)** on by default: auto-adjusts resolution/bitrate/
  fps/keyframe to network; max bitrate cap adjustable.
  https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-adaptive-bitrate.md
- Orientation: portrait/landscape both supported; set **before** going live (cannot
  change mid-broadcast in Camera/VTuber; Screencast can rotate live). Screen Full/Fit
  option matches streamer view to viewers' 16:9.
  https://guide.prismlive.com/mobile/guides/features/camera/rotating-landscape-and-portrait-screen.md ·
  https://guide.prismlive.com/mobile/guides/features/camera/matching-your-stream-screen-to-viewers-screens.md
- Live status indicator shows fps, bitrate, audio volume, battery during broadcast
  (Camera + VTuber modes). https://guide.prismlive.com/mobile/guides/features/others/using-live-streaming-status-indicator.md
- Audio: separate device/mic volume in Screencast; audio mixer added 2026-01/02;
  external mics supported (3.5mm, USB, Bluetooth — Bluetooth mic support added
  Jan 2025); noise suppressor **Android only** (v5.3.0+); voice changer (chipmunk,
  echo, megaphone, deep, etc., on-device, resets each broadcast; not in Connect/Photo).
  https://guide.prismlive.com/mobile/help-and-faq/external-devices.md ·
  https://guide.prismlive.com/mobile/guides/features/others/reducing-background-noise-noise-suppressor.md ·
  https://guide.prismlive.com/mobile/guides/features/others/using-voice-changer.md

### Scheduled streams, titles, descriptions, thumbnails

- **YouTube scheduling is built in**: view/create/edit schedules in-app, set category,
  DVR, latency, license; copy the scheduled link in advance to share. Android can also
  auto-create a scheduled broadcast just to share the link pre-live (v5.3.0+).
  https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-detailed-options-for-youtube-twitch-and-facebook.md ·
  https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/sharing-your-youtube-link-before-you-go-live.md
- ⚠️ Scheduling for non-YouTube platforms is not documented in the mobile guide.
- Titles: required by YouTube/Twitch (not Facebook); set in-app before Screencast;
  titles auto-save and reuse; "automatically reuse most recent live title" option added
  2025-10/2026-01. Live title can be edited and link shared **while broadcasting**
  (store copy). https://guide.prismlive.com/mobile/guides/error-solution/streaming/check-channel-integration-or-title-settings.md ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339
- Descriptions: ⚠️ barely documented — only that the automatic YouTube description tag
  for Plus subscribers was **removed** (2026-01/02). Whether descriptions are editable
  in-app per platform is unverified from official text.
  https://guide.prismlive.com/mobile/feature-update/ios-update.md
- Thumbnails: ⚠️ no official mobile guide page covers setting a stream thumbnail
  (the word only appears for intro-source/screencast-preview thumbnails). Assume
  platform-side (e.g. YouTube Studio) until verified in-app.

### YouTube-specific (mobile)

- Resume/keep-session: keep the same live link alive across restarts (guide says
  channels with **>50 subscribers**); scheduled lives from YouTube Live Dashboard also
  listed. https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/resuming-youtube-streams.md
- Brand Accounts: permission must be granted via Google Brand Accounts page as
  Manager/Owner (YouTube Studio permissions do not surface in PRISM); new live-enabled
  channels can take up to 24h to appear.
  https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/using-a-brand-account.md
- HEVC/H.265: iOS, auto-applied for **single** YouTube streams only; multistream falls
  back to H.264. https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/enabling-youtube-hevc-h.265-streaming.md
- Ad monetization (YPP channels, Android v5.3.0 / iOS v3.12.0+): pre-roll/display
  toggle, mid-roll automatic/scheduled (6–30 min intervals)/manual, Insert Ad /
  Delay Ads buttons live. https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/managing-youtube-ad-monetization.md
- Extra delay: +30s/+1min black-screen buffer on YouTube only (Normal latency only).
  https://guide.prismlive.com/mobile/guides/streaming/youtube-streaming/adding-extra-delay-to-your-youtube-stream.md
- Super Chat + YouTube Gifts surface in PRISM chat (Gifts notifications added 2026-10).
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/chat-widget/displaying-superchat-widget.md

### In-app chat, moderation, viewer counts, analytics

- Chat is available for **login-connected platforms**; integrated multi-platform chat
  in-app plus the on-screen PRISM Chat widget (4 themes; font/background customisable;
  auto-disappearing messages 5s–2min). **Comment Pick**: long-press a message to show
  it prominently on screen. https://prismlive.com/en_us/mobile.html ·
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md ·
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/chat-widget/automatically-disappearing-chat-messages.md
- Moderation (documented): long-press a viewer's message → actions; YouTube **Block**,
  NAVER TV **Report** (⚠️ NAVER TV removed). Twitch followers-only/emotes-only chat can
  be configured in detailed options. ⚠️ No documented timeout/ban/slow-mode controls
  beyond that. https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- Viewer counts/likes: PRISM's server collects viewer count, likes and chat from the
  platform during broadcast (error-solution pages reference live viewer/like counts
  updating in-app). ⚠️ No dedicated viewer-count widget is documented for mobile
  (desktop has one). https://guide.prismlive.com/mobile/guides/error-solution/streaming/server-connection-failed.md
- Analytics: **My Page** shows past broadcast history + video links. Deeper analytics
  are the paid **AI Live Insights** report (summary, viewers/followers/donations,
  key moments, chat & viewer flow, revenue, transcript, next-broadcast tips;
  cross-platform single report for Plus multistreamers). B2B tier adds "in-depth
  analytics and statistics". https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://guide.prismlive.com/prism-plus-and-credits/prism-credits.md

## Camera modes & effects

- LIVE sub-modes: **Camera, Screen (Screencast), VTuber (2D PNGtuber / 3D VRM)**;
  plus CONNECT, VIDEO (record), PHOTO. Swipe right = Video-only view (chat/prep UI
  hidden), swipe left = My Studio. https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md ·
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- Front/back camera with horizontal flip (front only); detailed rear-camera zoom
  (iOS v3.7.0); Samsung telephoto lens support (Android v4.9.0). ⚠️ **Dual camera
  (front+back simultaneously) is not documented anywhere in the mobile guide** —
  treat as unsupported until verified in-app.
  https://guide.prismlive.com/mobile/guides/features/camera/flipping-front-facing-camera.md ·
  https://guide.prismlive.com/mobile/feature-update/android-update.md
- **Camera Pro**: exposure, manual focus, ISO, white balance, shutter speed; tap/long-
  press focus gestures. https://guide.prismlive.com/mobile/guides/features/camera/using-camera-pro-mode.md
- **Beauty effects**: 5 factors (Shape, Smooth, Eye, Blush, Lipstick), 7 presets
  (K-pop, Glam, Soft, Bold, Natural, Cute, Sharp); free vs premium tiers split by Plus.
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/beauty-effects/using-beauty-effects.md
- **AR/camera effects**: face-tracking masks, background effects (video frames/movie
  filters), color filters, emotion effects (8 categories + RandomTouch/Shopping,
  some face-detected), drawing on screen, GIPHY GIF stickers (search/trending;
  pinch move/resize/rotate), favorites. Effects update weekly per Getting Started.
  https://guide.prismlive.com/mobile/help-and-faq/my-studio-and-effects.md ·
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/emotion-effect/using-emotion-effect.md ·
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/giphy-effect/using-giphy-effect.md
- **Virtual background / chroma key**: Camera Chroma-Key (pick target color, similarity,
  sensitivity; background = own image/video or PRISM-provided). ⚠️ No AI background
  removal/blur for the mobile camera is documented (that is a Lens/Desktop feature);
  VTuber backgrounds are separate (preset/custom/camera/green — see PNGtuber notes).
  https://guide.prismlive.com/mobile/guides/features/camera/using-chroma-key-background.md
- Mic/camera mute mid-stream (camera off shows PRISM logo to viewers).
  https://guide.prismlive.com/mobile/guides/features/others/muting-microphone-and-camera.md
- Webcam/DSLR input to mobile: **not available** ("will be reviewed in the future").
  The phone itself can be a webcam for PC via CONNECT (same Wi-Fi, QR; multiple phones
  to one PC; USB connection "coming soon" ⚠️ undated).
  https://guide.prismlive.com/mobile/help-and-faq/external-devices.md

### Screen Live / game streaming

- Screencast captures the phone screen/game in portrait or landscape, output 16:9 or
  9:16 regardless; iOS via ReplayKit (mic toggle in system sheet), Android with
  floating widget (chat/donations, layout preview, audio, screensaver) + **front-camera
  PiP overlay** (pinch/drag). iOS gets chat/subscription/Super Chat notifications + TTS
  instead of a floating widget. 60fps Screencast added Sep 2025.
  https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md
- **Scene editing**: overlay chat/web/image/2D avatar/3D avatar/QR/text sources on the
  capture, resize/reposition the screen itself, layers with lock + z-order, multiple
  saved scenes per aspect ratio (Basic: 1 scene, Plus: unlimited), preset scenes.
  iOS scene editing + 1080p Screencast limited to iPhone 12+/recent iPads (list in
  guide, as of 2025-07-07); others capped at 720p.
  https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md
- **Screensaver/screen protection**: presets + custom user files (2025-09/10), auto-off
  timer 5s–10min, mute-mic-during-screensaver option — for hiding login screens etc.
  https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md
- Android internal-audio capture uses AccessibilityService so mic stays live while a
  game/call app uses it (store disclosure; mic-capture-via-Accessibility added
  v5.5.1). https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US
- ⚠️ Phone **screen recording** (to file) is explicitly **not supported** on Android
  or iOS — Screencast is live-only (plus save-after-stream, below).
  https://guide.prismlive.com/mobile/help-and-faq/others.md
- Guest/co-host: ⚠️ **no guest, co-host, or invite-a-streamer feature is documented**
  in the mobile guide/marketing/store copy. Closest equivalents: RTMP overlay source
  (another device's feed as a source), CONNECT (phone as PC source), remote control.

## Scenes, layers, assets & widgets (My Studio)

- **My Studio** is the asset library (swipe left): media (gallery images/videos),
  music (own library + PRISM-provided tracks), text, web pages, PRISM Chat widget,
  RTMP video source, QR code, playlists, scoreboard. Assets keep position/size;
  reorder/delete in Edit mode; deleting a source removes it from screens using it.
  https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md ·
  https://guide.prismlive.com/mobile/help-and-faq/my-studio-and-effects.md
- **Overlay limits**: Basic 2 on screen, Plus 3+, with per-type caps (Source Usage
  Limit Guide). Android My Studio: Chat 1, Image 5, Text 3, Web 4, QR 1, RTMP Video 1,
  Play features (music/video/music playlist/video playlist/image playlist) 1 combined.
  iOS My Studio: Chat+Web combined 4 (max 1 chat), Image 5, Text 3, QR 1, RTMP 1,
  Play 1. Screencast Android: Chat 1, Image 3, Text 3, Web 3, 2D Avatar 1, 3D Avatar 1,
  QR 1. Screencast iOS: Chat 1, Image 2, Text 3, Web 2, 2D 1, 3D 1, QR 1.
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/others/source-usage-limit-guide.md
- **Text/motion templates**: 50 informational effects in 6 categories — Title 10
  (incl. marquee banner), Screen Saver 5, Clock & Timer 5 (countdown, timer,
  stopwatch, current time, elapsed/airtime), Social 19, Caption 5, Sticker 6;
  editable size/font/outline/color/alignment, stay-or-disappear; fonts for Korean/
  English/Chinese/Japanese. Current-date + simple-clock effects added 2026-07.
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/text-widget/using-informational-text-widget.md
- **Widgets**: PRISM Chat (above); **web widget** (any URL — StreamElements/Streamlabs/
  donation alerts e.g. Twip; max 4 web sources; on iOS Screencast web overlays are
  viewer-visible only); **QR code** generator; **RTMP overlay** (receive another
  device's RTMP as a source, same Wi-Fi, >1080p60 may be unstable, video only);
  **overlays.uno scoreboards** (130+ sports scoreboards, partner account required,
  2026-07); **live captions** (Plus-only; real-time caption overlays in Android
  v5.5.1; guide page is a stub ⚠️ languages/devices undocumented).
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/web-widget/using-web-browser-widget.md ·
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/rtmp-overlay-widget/using-rtmp-overlay.md ·
  https://guide.prismlive.com/mobile/guides/features/others/using-overlays.uno-scoreboard.md
- ⚠️ **Alerts/goals**: no native alert box or goal widget is documented for mobile —
  the official route is the web widget with a third-party alert URL (donation services
  named). Super Chat/Gifts appear natively in chat.
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md
- **BGM/SFX**: PRISM-provided music in 5 themes (Playful, Sentimental, Action,
  Beatdrop, Retro; tracks via Premiumbeat/contests, "can be used at your disposal
  within PRISM Live Studio" ⚠️ licence scope beyond in-app use undocumented), own
  music files, music/video/image playlists (image playlist added 2025-10; only one
  play-type source at a time). ⚠️ No dedicated SFX/soundboard is documented.
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://guide.prismlive.com/mobile/help-and-faq/my-studio-and-effects.md ·
  https://guide.prismlive.com/mobile/guides/widgets-and-effects/media-playlist/using-media-playlist.md
- **Intro / waiting screens**: user-made **Intro** (My Studio videos/images auto-play
  before broadcast, trim/duration adjustable) + text **Screen Saver** effects +
  Screencast screensaver presets. **Outro** exists on Basic and is removed by Plus,
  but its content is undocumented ⚠️. https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md ·
  https://prismlive.com/en_us/plus.html
- **Templates**: mobile marketing/Plus copy references free vs premium scene/text/chat-
  background templates (chat: 4 themes); screencast preset scenes exist. ⚠️ No mobile
  guide page enumerates a template library the way desktop scene templates are
  documented. https://prismlive.com/en_us/plus.html ·
  https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md
- Layer locking for overlay sources added Sep 2025; z-order/lock in Screencast layers
  menu. https://guide.prismlive.com/mobile/feature-update/ios-update.md

## Recording, editing, clips & AI

- **VIDEO mode** records video (with effects/overlays) to the device; PHOTO takes
  photos. Live streams can be saved: "Save video after streaming" downloads the
  recording to the device after broadcast (Camera/VTuber need no extra setup); iOS
  option to **not** save (temporary storage) for heat/storage. Turning off save is
  recommended on iOS 26.4+ to avoid FPS drops from overheating.
  https://guide.prismlive.com/mobile/help-and-faq/live-streaming.md ·
  https://guide.prismlive.com/mobile/guides/streaming/configuration/setting-non-save-video-option-while-streaming.md
- **Editing: removed.** The in-app video editing feature was discontinued
  (announced 2024-11-26; removed iOS v3.6.0 / Android v4.6.0, Jan 2025). Current
  FAQ/marketing "record and edit" copy is stale ⚠️. Clipping is now AI Clip (below)
  or external editors. https://medium.com/prismlivestudio/notice-the-video-editing-feature-of-the-prism-mobile-app-will-be-discontinued-0b6640d513e9 ·
  https://guide.prismlive.com/mobile/feature-update/android-update.md
- **AI Live Insights** (Credits, 2026-10): post-stream report — Overview (summary,
  viewers/followers/donations, key moments, reactions), Timeline segment summaries,
  Transcript (TXT/SRT/CSV). Requires the broadcast video saved on-device; max 5h
  video; viewer-reaction analysis unavailable for Custom RTMP; limited results if
  chat/viewer data is thin. https://guide.prismlive.com/mobile/guides/features/ai/creating-ai-live-insight-and-ai-clip.md
- **AI Clip** (Credits, 2026-10): auto highlight clips from chat/donation spikes, with
  reaction/Viral Score, titles, AI Picks timeline; choose clip length + analysis
  range; save to photo library; Basic clips keep the watermark. Android v5.5.1 adds
  auto captions, caption editing, auto reframing, range adjustment.
  https://guide.prismlive.com/mobile/guides/features/ai/creating-ai-live-insight-and-ai-clip.md ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US
- **AI Scripts** (older, free/on-device): post-broadcast transcription via NAVER CLOVA
  Speech, TXT/SRT/CSV, **English + Korean only**, not in iOS Screencast; language pack
  downloads on first use. https://guide.prismlive.com/mobile/guides/features/ai/transcribing-ai-script-from-the-broadcast.md
- **PRISM AI Assistant** (2026-05): in-app support chatbot answering from official
  docs, usable during live (invisible to viewers), 512-char questions, device language.
  https://guide.prismlive.com/mobile/guides/features/ai/prism-ai-assistant.md

## VTuber — 3D summary (2D PNGtuber: see companion notes)

- 3D mode uses **VRM** models: PRISM-provided avatars/backgrounds/items free, import
  your own VRM file, or **VRoid Hub** login integration (download own/others' avatars;
  VRoid Studio/Booth named as model sources).
  https://guide.prismlive.com/mobile/guides/vtuber/adopting-3d-vrm-vtuber.md
- **Face tracking** via front camera (expressions/movement, sensitivity + lighting
  controls); Basic caps tracking at **30 min**, Plus unlimited. iOS 3D requires
  TrueDepth/Face ID devices (iPhone 12+, recent iPads; list as of 2025-07-07).
  https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md ·
  https://guide.prismlive.com/mobile/guides/vtuber/adopting-3d-vrm-vtuber.md
- Emotion presets (Joy/Happy/Angry/Sorrow/Fun), items (desk, microphone), backgrounds;
  **motion templates** (2025-09/10), **pose support** (2026-05), **camera movement**
  (orbit/tracking/dolly, 2026-07, 3D only).
  https://guide.prismlive.com/mobile/guides/vtuber/adding-camera-movement-to-your-3d-vtuber.md
- **Sony mocopi** full-body motion capture (6 sensors; second phone running mocopi app,
  same Wi-Fi, IP/port handoff; Android v5.0.0 / iOS v3.9.0+).
  https://guide.prismlive.com/mobile/guides/vtuber/how-to-use-mocopi-for-motion-capture.md
- 2D/3D avatars also work as Screencast overlay sources (2D emotion fixed preset in
  Screencast — see Corrections). Desktop has no native avatar creator; phone avatar
  reaches PC via CONNECT/Lens (companion notes).
  https://guide.prismlive.com/mobile/guides/features/screencast/using-screencast.md

## CONNECT & remote control

- **CONNECT**: phone as webcam/source for PRISM Desktop (QR, same Wi-Fi; camera,
  screencast, VTuber share), multiple phones to one PC; also mobile↔mobile.
  https://guide.prismlive.com/mobile/help-and-faq/external-devices.md
- **Remote control**: second PRISM app (mobile or Windows) controls the streaming app
  via QR/auto-connect on same Wi-Fi; shortcut decks (17 functions, customisable,
  multiple decks), effects from Favorites, desktop scene/source switching from phone.
  https://guide.prismlive.com/mobile/guides/features/remote-control/using-remote-control-for-another-prism-app.md

## Device requirements, languages, region availability

- **iOS/iPadOS 16.0+** (iPhone/iPad; App Store also lists Apple Vision visionOS 1.0+
  ⚠️ likely compatibility listing, not a native Vision app claim); **Android 10+**
  minimum, **Android 13+ recommended** (guide, updated 2025-07-03). New installs on
  Android <10 ended 2025-09-09. Feature gates: 1080p Screencast/scene editing/3D
  avatar need iPhone 12+ class devices; beauty effects/AI are CPU-heavy (test first;
  thermal protection mode on Android suggests lowering resolution/fps/effects).
  https://guide.prismlive.com/mobile/guides/getting-started-with-prism-mobile.md ·
  https://guide.prismlive.com/mobile/announcement/general/end-of-new-installations-for-old-version-app-android-os-below-10.0.md ·
  https://guide.prismlive.com/mobile/guides/features/others/thermal-protection-mode.md
- **Languages**: App Store lists 11 — English, Indonesian, Japanese, Korean,
  Portuguese, Russian, Simplified Chinese, Spanish, Thai, Traditional Chinese,
  Vietnamese. ⚠️ Guide FAQ lists only 9 (no Chinese variants) and says language
  follows device settings (no in-app picker documented).
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://guide.prismlive.com/mobile/help-and-faq/others.md
- **Region availability**: ⚠️ no official country list found. Indirect signals: NAVER
  claims "over 200 countries"; store listings exist across many storefronts (US, SG,
  etc.); Plus/Credits prices localise via IAP with possible regional taxes. Destination
  availability itself is platform/region-dependent (e.g. CHZZK/SOOP/BAND/NAVER Shopping
  Live are Korea-centric services).
  https://guide.prismlive.com/mobile/guides/b2b/b2b-product-for-utilizing-prism-app-for-corporate-services.md ·
  https://guide.prismlive.com/prism-plus-and-credits/prism-plus.md
- Permissions (store disclosures): camera, microphone, photos/storage, notifications,
  Bluetooth (mic), local network (CONNECT/remote), media/Apple Music (import);
  Android AccessibilityService only for Screencast mic capture. iOS data: usage data
  may be used for tracking; contact info/user content/identifiers/usage/diagnostics
  linked to identity. https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US

## Recent timeline (official changelogs)

- 2024-08: AI script extraction (English), YouTube HEVC (iOS).
- 2024-11: 3D VRM VTuber. 2025-01: new beauty effects, Bluetooth mics, QR overlay,
  **video editing removed**.
- 2025-03: vertical screencast. **2025-07-28: PRISM Plus launches** (iOS v3.8.0 /
  Android v4.8.0). 2025-08-25: Plus extends to Lens.
- 2025-09: Screencast 60fps, overlay locking. 2025-10: mocopi, image playlist,
  **Kick login (Android)**.
- 2026-01/02: audio mixer, **Kick login (iOS)**, 60fps streaming (Android), title
  reuse, Plus YouTube description tag removed.
- 2026-05: 3D pose, AI chatbot, screencast chat view. 2026-07: **1440p**, noise
  suppression (Android), voice changer, overlays.uno scoreboards, 3D camera movement,
  YouTube monetization/latency/delay, pre-live link sharing (Android).
- **2026-10-12: AI Live Insights + AI Clip + PRISM Credits** (iOS v3.13.0 / Android
  v5.4.0), YouTube Gifts in chat. 2026-10-22: NAVER TV removed (iOS v3.13.1).
  2026-11-13: iOS v3.13.2. 2026-12-11: Android v5.5.1 (captions, AI-clip upgrades).
  Sources: https://guide.prismlive.com/mobile/feature-update/ios-update.md ·
  https://guide.prismlive.com/mobile/feature-update/android-update.md ·
  https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US

## ⚠️ Conflicts / outdated / unverified — consolidated

1. **Watermark**: free "Conceal watermark" toggle (Hiding Watermark page) vs Plus-only
   removal (Plus page/table/FAQ/AI Clip guide). Verify in-app; Custom RTMP always
   watermarked per the old page.
2. **NAVER TV** still listed as a destination in mobile FAQ + marketing FAQ despite
   removal in iOS v3.13.1; **Kick login** denied by Custom RTMP guide despite shipping
   2025-10/2026-01; FAQ multistream text omits the Plus gate; FAQ language list (9)
   vs App Store (11); "record and edit" copy vs editing removal (Jan 2025);
   Getting Started "body tracking by end of 2025" vs shipped pose/mocopi.
3. **Marketing vs guide**: 1080p60 headline vs 1440p support (2026-07); mobile dual-
   output limits (Basic 2 / Plus 3+) only in Plus hero copy; desktop text-template
   premium "Coming Soon" in guide table.
4. **Undocumented** (absence in official sources read, not proof of absence in app):
   TikTok/Instagram built-in destinations, dual camera, guest/co-host, native alerts/
   goals/SFX soundboard, stream-thumbnail setting, per-platform description editing,
   non-YouTube scheduling, ads/outro mechanics, live-caption languages/devices,
   CHZZK/SOOP integration method, Apple sign-in, country availability list,
   per-analysis AI credit cost.
5. Guide contains **draft sections** (mobile-draft/pc-draft/lens-draft, prismobs) that
   duplicate or lag live pages — do not cite them as current.

## Source index (official only)

- Site: https://prismlive.com/en_us/ · https://prismlive.com/en_us/mobile.html ·
  https://prismlive.com/en_us/plus.html · https://prismlive.com/en_us/desktop.html ·
  https://prismlive.com/en_us/credits.html
- Guide index: https://guide.prismlive.com/llms.txt — key pages cited inline above
  (Getting Started, Streaming/Configuration/YouTube/RTMP, Features/Camera/Screencast/
  AI/Others/Remote Control/Watermark, Widgets & Effects, VTuber, Help & FAQ,
  Announcement, Feature Update, PRISM Plus and Credits, Legal).
- Stores: https://apps.apple.com/us/app/prism-live-streaming-app/id1319056339 ·
  https://play.google.com/store/apps/details?id=com.prism.live&hl=en_US
- Medium: https://medium.com/prismlivestudio (feed latest 2025-04-16; feature-history
  posts cited inline).

# Part 2 — PC app, CONNECT / PRISM Lens, account/channel, technical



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

# Part 3 — YouTube tutorials (general functionality)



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

---

# Appendix — PNGtuber (2D Avatar) summary

Full detail: `~/workspace/pngtuber-research/notes-prism.md` (12 tutorials studied).
Summary: VTuber mode → 2D Avatar; model = emotions × 4 states (eyes open/closed ×
mouth open/closed), auto-blink, mic-volume threshold mouth, 5 default emotions
(custom avatars can add more, cap undocumented ⚠️), 12 preset characters, GIFs
supported, `.prismvt` export/import, motion forms per emotion for talking/idle,
emotions switchable mid-stream by tapping emoji buttons **in VTuber mode**.
**Correction (2026-12-14 official-guide check):** in **Screencast** mode emotions
cannot switch live — preset default only. Created/run on mobile only; PC via
CONNECT green-screen capture (Part 2). Free tier: 1 channel with ads/watermark/
outro; Plus removes marks and unlocks multistream ≤6.
