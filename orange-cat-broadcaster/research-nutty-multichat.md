# Nutty multi-chat research (2026-12-15)

## What Nutty actually uses
- **Nutty's Multichat Overlay** (nutty.gg, free): combined Twitch + YouTube + Kick (+ TikTok via TikFinity)
  chat overlay for OBS browser source. **Display only** — it does not send messages.
  Video: "I Built A Combined Chat Overlay For Twitch & YouTube" https://www.youtube.com/watch?v=_9lQxnn1WYA
  Guide: https://nuttylmao.notion.site/Multichat-Overlay-23a19969b237808eae39ccaaaf765a50
- It **requires Streamer.bot** running on the PC: Streamer.bot connects the platform accounts
  (OAuth login per platform), receives chat events, and exposes a local WebSocket server;
  the overlay widget (widgets.nutty.gg) subscribes and renders merged messages with platform icons,
  BTTV/FFZ/7TV emotes, Twitch Shared Chat, sub/donation alerts (Streamlabs/StreamElements etc.).
- Kick is the exception: just enter Kick username in widget settings (no login needed to read).
- Not StreamElements/Streamlabs chat itself, not Social Stream Ninja in Nutty's own setup.
  His older OBS multi-stream guide used Restream chat; he later moved to Streamer.bot
  ("The Best Way To COMBINE CHAT For Twitch/YouTube").

## Sending one message to all platforms
- **Streamer.bot built-in chat window** merges Twitch/YouTube/Kick into one view.
  Multi-Chat Toggle selects which chats to send to; Enter = selected, **Shift+Enter = all chats**
  (also bot-account variants). Docs: https://docs.streamer.bot/guide/extra-features/chat
- Requires login: Broadcaster Account OAuth per platform is required to monitor chat + send;
  optional Bot Account (limited scope, send only). YouTube: Google OAuth, brand-account caveat
  (sign in with owning Google account first).
- **Social Stream Ninja** (alternative, not Nutty's): browser extension/desktop captures chat pages;
  no login/API key needed to *read* most chats; sending/relay needs logged-in chat windows.
  API `sendChat` sends to all connected platforms; Event Flow Relay Chat mirrors messages
  platform→platform with `[source] username: message` template + reflection filtering to avoid loops.
  https://socialstream.ninja/docs/chat-relay-guide.html , https://socialstream.ninja/docs/commands.html

## Login vs view-only
- Twitch: reading public chat needs no login (anonymous IRC / just channel name);
  sending needs OAuth (chat:read/chat:edit).
- YouTube: public live chat readable with API key only (`liveChatMessages.list`, 5 quota units,
  or streamList push); sending (`liveChatMessages.insert`, 20 units) requires OAuth
  (youtube / youtube.force-ssl scope). Private/members-only chat reading also needs OAuth.
  Default quota 10,000 units/day/project — polling must honour pollingIntervalMillis.
- So Cat's spec maps cleanly: display messages from every connected/viewable platform;
  mirror typed message only to platforms with login.

## Relevance to Orange Cat Broadcaster bubble chat
1. Architecture mirrors Streamer.bot: app is the hub — per-platform connectors feed one merged
   list (platform icon + name + message), one input box, send fans out to all logged-in platforms.
2. Add per-platform send toggles like Streamer.bot Multi-Chat Toggle (default: all logged-in on),
   so Cat can send Twitch-only when wanted. View-only platforms (YouTube without login) show
   messages but are excluded from fan-out, marked view-only.
3. Twitch first: device-code OAuth (Client ID already registered), IRC/EventSub for read,
   Helix/IRC for send. YouTube later: API-key read for view-only, Google OAuth for send.
4. Optional later: relay mode (mirror viewer messages across platforms, SSN-style) — needs
   reflection/loop filtering and `[twitch] name: msg` prefixing; not in Cat's current spec
   (only her own typed message mirrors). Keep off by default.
5. Twitch ToS note: showing merged other-platform chat *on the Twitch stream output* was
   historically barred while simulcasting; enforcement reportedly relaxed Feb 2026 but written
   terms lag. Bubble is private monitoring (not on stream) = fine. If chat widget layer is added
   to scene later, offer Twitch-only filter for Twitch output.
6. Message limits: YouTube 200 chars — truncate/warn on fan-out; Twitch 500.

## Video study (downloaded + watched 2026-12-15, Cat's request)
Local: `research/nutty-multichat/` (mp4 ≤480p, .transcript.txt, frames/*-sheet.jpg)
1. **"The Best Way To COMBINE CHAT For Twitch/YouTube Multistreaming"** — nutty, 2024-08-28, 12:37
   https://www.youtube.com/watch?v=kf3eWcQSN8A
2. **"I Built A Combined Chat Overlay For Twitch & YouTube"** — nutty, 2025-04-28, 11:25
   https://www.youtube.com/watch?v=_9lQxnn1WYA

### Confirmed from video 1 (Streamer.bot chat window = the send/monitor hub)
- Setup: log in Twitch + YouTube in Streamer.bot Platforms tab (YouTube: tick "manage accounts"),
  then Chat button opens a separate modern dark chat window. Twitch+YouTube only (Trovo too);
  Kick/TikTok need Casterlabs/Social Stream Ninja instead.
- Merged single stream: Twitch messages get Twitch icon; YouTube icon + profile picture.
  Multiple YouTube streams (horizontal + vertical) merge too.
- **Tab filter system**: All / per-platform / per-YouTube-stream tabs to focus one audience.
- **Send choice**: send to every stream all at once, or only one platform at a time
  (Multi-Chat Toggle; Shift+Enter = all per docs).
- Click a chatter → viewer card: their messages this stream, timeout buttons, ban
  (incl. YouTube ban), visit channel/viewer card. Works both platforms.
- Slash commands work; `/title` updates title on all streams at once.
- Highlights: colour-code message types (e.g. first-time chatter green).
- Quick Actions: custom shortcut buttons on viewer card / message hover / global bar
  (shoutout, VIP, TTS read, translate, Q&A pop, scene switch, channel points) — mini Stream Deck.
- Chat window is streamer-only monitor; on-screen display is a separate widget
  (StreamUP horizontal chat then; Nutty's own overlay in video 2).

### Confirmed from video 2 (Nutty Multichat Overlay = display only)
- Requires Streamer.bot running + WebSocket server on; widget URL copied into OBS browser source.
  Vertical + horizontal (one-line) versions, same options.
- Per message: profile picture, timestamp, platform icon, badges, pronouns (all toggleable),
  custom emotes (BTTV/FFZ/7TV), gigantify, image embeds from direct links (VIP+ default, permission-gated).
- Alerts inline: Twitch sub purple card, YouTube member red, announcements platform-coloured,
  Streamlabs/StreamElements donations if connected in Streamer.bot.
- Customisation: font (free text), spacing, background colour/opacity, auto-hide after N seconds,
  ignore `!` commands toggle, ignore bot names list, message-type toggles; settings encoded in widget URL,
  load-settings by pasting URL back. Real-time preview beside settings.

### Bubble mapping (Cat: "chat bubbles supposed to do the same")
- Bubble Chat = Streamer.bot chat window role: merged list (platform icon + avatar + name + message),
  filter tabs (All/Twitch/YouTube), one input, send-to-all-logged-in default with per-platform toggle,
  view-only platforms displayed but excluded from send.
- Later/optional: viewer card on tap (history/timeout/ban), highlights (first-time), slash commands,
  quick-action buttons. Overlay features (alerts inline, auto-hide, ignore bots/commands) apply if a
  chat widget layer is added to scenes; bubble keeps full history.
