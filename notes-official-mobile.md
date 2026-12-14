# PRISM Live Studio (NAVER) — official sources: mobile app, pricing & overview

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
