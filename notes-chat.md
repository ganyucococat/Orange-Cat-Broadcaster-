# OBS Studio — Chat on Screen, Alerts, and Chat Aggregation

Research slice for Cat, 2026-12-14. Method: YouTube tutorials downloaded (≤480p) + auto-sub transcripts cleaned/studied, cross-checked against OBS/service docs and web sources. ⚠️ = outdated or likely outdated. *Unverified* = pricing/login-gated or only found in secondary/marketing sources.

## 0. Core principle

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

## 1. Methods for chat on screen

### 1.1 Browser-source chat widgets (StreamElements / Streamlabs / custom)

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

### 1.2 Pop-out chat window (Browser source or Window Capture) + keying

**How it works:** Load the platform's own pop-out chat page directly, or capture a chat window, then make its solid background transparent with Custom CSS (Browser source) or a Color Key / Chroma Key / Luma Key filter (Window Capture).

- **Twitch:** `https://www.twitch.tv/popout/<channel>/chat` in a Browser source (e.g. 400×800) or as a Custom Browser Dock (streamer-only). Twitch also documents an embed iframe `https://www.twitch.tv/embed/<channel>/chat?parent=<domain>` (+`&darkpopout`), but what `parent` should be inside OBS is undocumented — pop-out URL is the practical route. Raw pop-out brings the full Twitch UI: opaque background, header, message input box, possibly cookie prompt. Fix with Custom CSS (community gists strip header/input, force transparency, add text shadow) — brittle: breaks when Twitch changes class names. Browser extensions (7TV/BTTV/FFZ) don't run inside OBS's CEF, so third-party emotes won't render this way.
- **YouTube:** pop out chat from YouTube Studio/live dashboard and copy the URL into a Browser source; crop with Alt-drag. ⚠️ Key annoyance (SpycyShark): **each stream has a unique chat URL**, so the source must be updated every stream (scheduling the stream ahead lets you grab it early). No native transparency; blend modes/filters (e.g. Subtract) distort emotes. The popular fix is pasted Custom CSS ("chat v2" style generators, free or paid) targeting YouTube's chat DOM — ⚠️ YouTube page updates periodically break it (Aug 2024 incident; fixed by OBS update in a day or two per the tutorial).
- **Kick:** pop-out at `https://kick.com/popout/<name>/chat` (per secondary guide) — same full-UI/solid-background/CSS-brittleness issues.
- **Window Capture + key:** capture Chatty/browser pop-out window, add Filters → Color Key (pick background colour, tune Similarity/Smoothness), Chroma Key (for a solid blue/green background — Gauging Gadgets' 2020 Restream tutorial keys out Restream's blue this way ⚠️ now unnecessary, Restream has opacity settings), or Luma Key (keys on brightness; good for white text on black). Pros: works with any chat client, no account/widget service. Cons: window must stay open/not minimised, capture can break on window resize/occlusion (OS-dependent), keying eats anti-aliased text edges and any message content matching the key colour, scaling is raster (blurry if enlarged).
- Sources: https://gist.github.com/Bluscream/83083d0cd483b3563b5e2b4d55519003 ; https://streamchime.com/blog/how-to-add-a-chat-overlay-to-obs ; https://streamui.fun/blog/how-to-add-chat-widget-to-obs/ ; https://obsproject.com/forum/threads/how-to-add-a-chat-overlay.6969/ (⚠️ 2013, method still valid, UI dated)

### 1.3 Third-party aggregators / clients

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

### 1.4 Styling / customisation (common knobs)

Font family/size/weight, username colours (platform colour or role-based: broadcaster/mod/VIP/sub), badges on/off, platform source icons, avatars, background/bubble opacity, message limit, fade/hide-after seconds, entry animation, alignment (newest at bottom vs top), timestamps, hide bots, hide `!` commands, ignore-list, bad-word filter, chat delay (to sync with stream delay), emote sets (native + 7TV/BTTV/FFZ where supported), custom CSS/HTML/JS for anything beyond presets. Readability guidance from guides: ~22–28px on a 1080p canvas, bold font, text shadow/outline or translucent backing so text survives bright gameplay; keep chat clear of HUD elements and alert area.

### 1.5 Moderation visibility

- **Deleted messages:** depends entirely on whether the widget listens for moderation events. Twitch-native pop-out and well-built Twitch widgets remove deleted/timed-out/banned users' messages within ~a second (CLEARMSG/CLEARCHAT events). Kick widgets similarly claim removal on delete/ban/timeout/clear. But some aggregators explicitly do **not**: e.g. InstiBot docs say messages deleted directly on the platform stay on the overlay until fade-out; Darpabot notes Kick doesn't report arbitrary manual single-message deletions. **Check per tool — never assume.**
- **Mod tools on screen:** the overlay itself is read-only; moderation happens in the platform dashboard, dock, Chatty, SSN dock, or aggregator monitor (All-Chat monitor: delete/timeout/ban applied on source platform for Twitch/Kick/Discord, timeout/ban for YouTube, none for TikTok). Never window-capture a mod dashboard — mod-only info (deleted message text, user notes, IPs/emails in some tools) would go to air/VOD.
- **Delay as protection:** a chat delay / moderation buffer (some tools default ~3s, adjustable 0–10s; Streamlabs Chat Delay; StreamElements Message Delay) gives bots/mods time to remove abuse before it renders. Trade-off: chat feels less live and desyncs from streamer reactions. Anything already rendered is in the broadcast/VOD — retraction can't un-show it.
- Sources: https://obs-versions.com/tools/twitch-chat-overlay ; https://darpabot.tv/guide/chat-overlay ; https://kickbot.com/docs/widgets/chat-overlay ; https://beta.allch.at/docs

### 1.6 Multi-platform aggregation & latency

Aggregation options ranked by mechanism: (a) service-side merge of connected accounts (Streamlabs Chat Box, Restream), (b) local capture of each platform's chat page (SSN), (c) custom widget reading extra platforms itself (paid widgets + API key/bridge), (d) multiple separate chat boxes side by side (simple, eats screen, audiences can't see each other). Relay (reposting messages into other platforms' chats) is separate from display aggregation and only some tools/platforms support it (Restream Relay, SSN two-way).

Latency sources: platform chat itself (Twitch near-real-time IRC; YouTube API polling interval/quota or push stream; TikTok unofficial connection, can take ~90s to connect per InstiBot docs), service relay hop, intentional chat/moderation delay, stream output delay (viewers see chat overlay later than chatters sent it — chat delay can re-sync). ⚠️ Restream free-plan 15s delay claim is from 2020 and *unverified* now. No tool publishes a guaranteed overlay latency; test live.

### 1.7 Pros/cons comparison

| Method | Setup | Styling | Multi-platform | Moderation sync | Main risks |
|---|---|---|---|---|---|
| StreamElements widget | Easy; OAuth + overlay editor | Good; custom widgets unlimited | Weak built-in (primary platform); paid widgets merge | Varies by widget | Service downtime; YouTube offline preview limits ⚠️; URL token leak |
| Streamlabs Chat Box | Easy; widget URL | Good; custom HTML/CSS | Twitch/YT/FB/Kick/X in one box ⚠️ recheck; no TikTok | Varies | Old docs; account/platform changes |
| Pop-out URL + Custom CSS | Fastest, no account | Poor–medium, CSS hacks | One platform per source | Native (platform UI) | CSS breaks on platform redesign; YouTube URL changes per stream; no 7TV/BTTV/FFZ |
| Window Capture + key (Chatty etc.) | Medium; window management | Client-dependent | Twitch only (Chatty) | Native in client | Window occlusion/resize, keying artefacts, raster scaling |
| Social Stream Ninja | Medium; app/extension + sources | Very flexible, CSS/themes | Best breadth (100+ incl. TikTok) | Capture-dependent | Page-change breakage, ToS/multistream rules, link changes on every tweak, session link privacy |
| Restream Chat | Easy if already multistreaming via Restream | Themes/opacity, less custom | Good, but no TikTok; only Restream channels | Filters; relay | Tied to Restream workflow; pricing/delay *unverified*; refresh cache after changes |
| DIY widget | Hard (esp. YouTube quota) | Unlimited | Build it yourself | Build it yourself | API quota, maintenance |

## 2. Alerts (follow / sub / donation / raid)

### 2.1 How alert services connect

You connect your streaming account to the provider (OAuth). The provider subscribes to platform event APIs — e.g. Twitch **EventSub** (`channel.follow`, `channel.subscribe`, `channel.subscription.gift/message`, `channel.cheer`, `channel.raid`, each needing specific OAuth scopes), YouTube Live Chat/API events (Super Chat/Sticker, new/gifted memberships, subscribers), Kick events (follows/subs/KICKs/hosts) — plus its own tip page (payment processor → webhook → alert) and third-party integrations (e.g. Fourthwall purchase alerts into StreamElements/Streamlabs). When an event fires, the provider pushes it to your alert-box web page; OBS Browser source renders the animation + sound. The dashboard page does **not** need to stay open (Cpaws tutorial) — but if it is open during testing you'll hear the alert twice (dashboard + OBS echo).
- Sources: https://obsproject.com/kb/stream-tutorial-2-alerts ; https://streamelements.com/youtube ; https://help.fourthwall.com/manage-my-shop/apps-features-and-integrations/streamelements-streamlabs-alerts

Event types by platform (typical): Twitch — follow, sub/resub, gifted subs, Bits cheer, raid, host, channel-point redemption; YouTube — subscriber, member/gifted membership, Super Chat/Sticker, tip; Kick — follow, sub/gifted, KICKs, host/raid; plus provider tips/donations on all. StreamElements' YouTube page lists Super Chats, members, gifted memberships, subscribers, tips; overlays/alerts/chatbot/SE.Live stated free, tips carry payment-processor fees only. Streamlabs core alerts also free per secondary sources; Ultra/premium tiers exist — pricing *unverified*.

### 2.2 Alert box configuration

- **StreamElements:** AlertBox widget inside an overlay (can share the overlay/Browser source with chat). Per event: enable/disable, image or video (animated alerts usually WebM with alpha transparency), sound upload, layout (e.g. Text Over Image), message template with variables (`{name}`, `{amount}`…), alert duration, text font/size/colour/highlight/shadow + advanced margins, enter/exit animation, TTS (voice, volume).
- **Streamlabs:** Alert Box widget with its own Widget URL. Per platform/event: image (PNG/GIF/JPG/WebP/WebM/MP4), sound (MP3/OGG/WAV), duration, text delay, general **Alert Delay** (Streamlabs recommends 2–5s) and **Alert Parries** (whether a new alert interrupts the current one).
- **Variations:** alternate versions of the same event, selected by **condition** (e.g. amount at least X — bigger alert for ≥$25 tip / 2500 Bits / 5 gifted) or **randomly by weighted chance** (StreamElements: weights are relative, needn't sum to 100; Cpaws shows 50% split). ⚠️ If using random variations, disable/zero the default alert or both may play (secondary guide).
- **Queue/delay/TTS safety:** alerts queue one at a time; delay can sync to stream delay; TTS needs minimum amount, profanity/blocked-word filter, character limit, and a skip control to limit abuse. Donation/tip moderation (bad-word replacement, anti-spam, manual approval) sits in the provider's tipping settings.
- Sources: https://visionsthestudio.com/guides/animated-alerts-obs-streamlabs/ ; https://pixelslucky.com/en-de/blogs/tutorials/how-to-set-up-random-alert-variations-in-streamelements ; https://getrektlabs.com/blogs/guides/streamlabs-streamelements-setup-guide-for-3d-chest-alerts

### 2.3 Test alerts

- StreamElements: overlay editor → **Emulate** → pick event (follower, tip, …); tick **Preview Live on Stream** to see it in OBS, not just the editor. Emulate the correct variation/amount to trigger conditional alerts. Save first — unsaved changes don't reach OBS.
- Streamlabs: test buttons/menu on Alert Box page (follow/sub/bits/raid/donation); Streamlabs Desktop also has Test Widgets.
- Always test **each** event type, check sound in OBS mixer, position/size (alert box at top of Sources list, above game/camera), and that duration matches animation length (too short cuts it off; too long blocks the queue).

## 3. Step-by-step: adding chat + alerts to an OBS scene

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

## 4. Limitations & quirks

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

## 5. Tutorial inventory

| Title | Channel | URL | Date | Covered | Local file |
|---|---|---|---|---|---|
| How to Combine Twitch, YouTube & Kick Chat in OBS (2026 Guide) | LAS Curry | https://www.youtube.com/watch?v=-UCMKNTB2gg | 2025-06-28 ⚠️ title says 2026 | Social Stream Ninja standalone app; add YouTube (+Shorts)/Twitch/Kick/TikTok by username; customise (hide icons/timestamps/`!`/bots, dark mode, fade top); link changes per tweak; OBS Browser source; featured overlay; ToS/icon discussion | `tutorials-chat/-UCMKNTB2gg-How to Combine Twitch, YouTube & Kick Chat in OBS (2026 Guid.webm` (+ .txt transcript) |
| Add Chat Overlay to YouTube Stream - 3 Methods on OBS | SpycyShark | https://www.youtube.com/watch?v=lOBBIPAy9YQ | 2024-09-12 | YouTube: (1) pop-out URL Browser source + Alt-crop, per-stream URL, no transparency; (2) Custom CSS chat-v2, breakage Aug 2024; (3) StreamElements chat, live-only preview, no custom emotes ⚠️; cache-reset troubleshooting | `tutorials-chat/lOBBIPAy9YQ-Add Chat Overlay to YouTube Stream - 3 Methods on OBS.webm` (+ .txt) |
| HOW TO SET UP ALERTS IN OBS STUDIO 2026 (StreamElements Alerts Tutorial) | Cpaws Music | https://www.youtube.com/watch?v=Hts4LSuHfeg | 2024-01-19 ⚠️ title says 2026 | StreamElements AlertBox end-to-end: overlay 1080p, per-event image/video/sound/layout/text/duration, variations (random %), TTS, Emulate + Preview Live, OBS Browser source 1920×1080, Control audio via OBS vs Desktop Audio echo, top-of-sources rule. Sponsored overlay-pack segment | `tutorials-chat/Hts4LSuHfeg-HOW TO SET UP ALERTS IN OBS STUDIO 2026 (StreamElements Aler.webm` (+ .txt) |
| Add Restream Chat Overlay to Your Stream in OBS Studio - Restream Tutorial | Gauging Gadgets | https://www.youtube.com/watch?v=n4ZP3J_Wn2s | 2020-07-29 ⚠️ old, sponsored | Restream embed URL → OBS Browser source ~600×700; chroma-key blue background ⚠️ superseded by opacity setting; desktop app embed settings (theme, transparency, alignment, hide-after 30–180s); refresh cache after changes; ⚠️ free-plan 15s delay claim unverified now | `tutorials-chat/n4ZP3J_Wn2s-Add Restream Chat Overlay to Your Stream in OBS Studio - Res.webm` (+ .txt) |
| How to Setup & Customize Chat Widgets in StreamElements \| Full Tutorial | fievlystudios | https://www.youtube.com/watch?v=TSCMcOXC0iM | 2026-03-08 | Custom widget install: paste HTML/CSS/JS/Fields into StreamElements Custom Widget editor, size ≥800×800, Emulate test, left-panel customisation, overlay link → OBS Browser 1920×1080. Sparse narration (mostly music) | `tutorials-chat/TSCMcOXC0iM-How to Setup & Customize Chat Widgets in StreamElements ｜ Fu.webm` (+ .txt) |

Searches run (yt-dlp ytsearch): "OBS chat overlay tutorial", "StreamElements chat widget OBS", "add Twitch chat to stream OBS", "Social Stream Ninja chat overlay OBS", "Restream chat OBS setup", "OBS alerts setup StreamElements Streamlabs". 5 tutorials downloaded ≤480p with auto-subs; transcripts cleaned (timestamps/tags stripped, consecutive duplicates removed) as `.txt` beside each video. Note: first download pass hit YouTube HTTP 429 on subtitles for 2 videos; retried with `en-orig` only and succeeded.

## 6. Unverified / gaps

- Current pricing/plan limits for Restream (incl. any free-plan chat delay), Streamlabs Ultra, InstiBot Premium, OWN3D — login/pricing pages not confirmed; do not quote prices from these notes.
- StreamElements Kick/TikTok alert coverage and Streamlabs Chat Box current platform list — secondary/old sources; verify in dashboards.
- Whether StreamElements YouTube chat now previews offline / renders custom emotes (2024 tutorial said no).
- No live test was performed (no accounts/OBS instance in this slice); all steps are from tutorials/docs.
