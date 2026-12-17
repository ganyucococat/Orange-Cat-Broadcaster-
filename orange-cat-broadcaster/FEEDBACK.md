# Orange Cat Broadcaster — queue
- 0.01 base built 2026-12-15 morning (build started 05:33, finished in morning look): splash black->orange white cat, menu 4, Scene Setup (1080p canvas left, grey right, Add image/video, layers drag-rearrange, double-tap transform + pinch, video Loop/Mute/Volume, image Opacity/Replace, scene saved), Connection (Twitch/YouTube KIV note, Custom RTMP profiles save/list/double-tap edit/delete). Stream/Record + Settings placeholder. No GitHub, no Drive upload (not triggered).
- KIV: OAuth only when Cat says connect Twitch / connect YouTube, one at a time.
- Later: PNGtuber module extraction (queued), scenes register/multiple, screen capture/camera/chat/alerts, background RTMP, MP4 record, floating bubble.
- 0.02 built 2026-12-15 (Cat: "Now build"): rounder buttons; Connection centre-aligned; RTMP default bitrate 3000; PNGtuber-style transform (box, 8 dots corner-proportional/edge-stretch, outside rotate, pinch, double-tap in/out incl. layer); Fit to screen (no stretch) + confirm on all layer properties; Add Image/Video/Music/Web/PNGtuber model (music Loop/Mute/Volume plays; web OBS browser-source props URL/W/H/CSS/shutdown/refresh/control-audio/mute/volume/opacity, transparent WebView; PNG model grid + Add Still Image, mic mouth/blink/emote auto); Model Editor first on menu, editor Main 2x2 + expressions Active/Silent +Add/Delete/Duplicate/Delete model, saves DCIM/Orange Cat Broadcaster/PNGtuber/Models, Import Model copies from DCIM/Orange Cat PNGtuber/Models; PNG layer properties Animation/Emotes/Hotkeys copied (hotkey assigning only, no hover resize/opacity, non-working accepted); scene list add/rename/delete/duplicate/up/down, select->Edit Scene; Save Scene + Back above Add, confirm/unsaved prompts, no silent auto-save, 0.01 scene migrates as Scene 1. No GitHub, no Drive (not triggered).
- 0.02 gaps/simplified: pitch auto-switch uses crude autocorrelation (not PNG Camera exact), hotkeys assign-only, web audio mute via JS media elements, editor no Auto Resize/Trashcan choice (delete removes files after confirm), import needs Photos permission to see other app's DCIM models, Stream/Record + Settings still placeholder, OAuth KIV.
- Awaiting Cat device test: transform dots/rotate/pinch, fit, music/web/PNG layers, editor save/import, scene save/back prompts.
- 0.03 built 2026-12-15 (Cat: "Rebuild" after 0.02 test): menu order Stream/Record, Scene Setup, Model Editor, Connection, Settings. Crash fix: transform double-tap confirm crashed PNGtuber/PNG/video — root cause TransformOverlay.onTouchEvent called gestures.onTouchEvent (double-tap -> exitTransform set transform=null) then continued into ACTION_DOWN handle geometry dereferencing transform (NPE). Fixed bail-out after gesture/scale, null guards geometry/handlePoints/ACTION_MOVE, exitTransform hides overlay before clearing. No GitHub/Drive. Awaiting Cat device test.
- 0.04 built 2026-12-15 (Cat: "built this version"): PNG animation synced exactly to standalone (bounce coefficients were 10x: 2.5/1.2/300px -> 0.25/0.12/30px, popping 2.0->0.20, float 50*amount, breathing 0.012/3.2s, blink 10-30s/250ms/double 1-in-5..10, mouth hold 140ms, tick 33ms; defaults 10% amounts). Active emotes: OG same-name model Active/Silent merged on add/open, scene Set Active writes emotes.txt to Broadcaster model + OG model where exists. Layers ☰ rename/duplicate/move/delete. Add Screen Capture hexagon placeholder layer. Scenes Set/Unset Active (multiple, new active bottom, persisted, rename/delete sync). Stream/Record: Active/Background choice; Active warning no capture, editor-like layout, Record/Stream/Streaming Options placeholders, Mute Mic left of Back, Back warn + disabled monochrome while recording, active scenes right arrange ↑↓ saved, double-tap switch; Record composites scene (image/video frame/PNG/web cached/screen hexagon in Active) 1920x1080 H264 + mic/music-decoded mix AAC MP4. Background: overlay permission ask, MediaProjection single-app/whole-screen prompt if screen layer, FGS (mediaProjection|microphone) + Messenger bubble, tap -> Chat placeholder (OAuth KIV)/Scenes/End (+mute), recording continues incl capture feed, End saves + returns. Main Settings recording folder picker, default DCIM/Orange Cat Broadcaster/Recordings. No GitHub/Drive.
- 0.04 gaps: Stream/options + chat placeholders (OAuth KIV); video-layer and web audio not mixed into recording (music+mic only), music mix does not switch when scene switched mid-record, video frames in recording refreshed ~2fps via retriever, web frames cached ~2fps and freeze in background, background scene switch recreates views offscreen (untested), OG emotes.txt write may fail if Android blocks other app's DCIM files. Not device-verified: background bubble/projection/FGS on Cat's tablet, recording A/V sync, music mixing, hexagon placeholder, active scene flow.
- Cat device test 2026-12-15 ~10:58 +08: during Record, media audio and mic both did not capture, in both Background and Active mode. QUEUED only — Cat has not said build yet; do not build until she explicitly says so. Note 0.04 known gap: video-layer/web audio not mixed (music+mic only), so check mic path and media/music path separately on next authorised build.
- Drive link given to Cat 2026-12-15 ~10:58 +08 at her request: Broadcaster 0.04 https://drive.google.com/file/d/1dSvGjd-V3lbwbbtlcFrS2vweDNd1fBeW/view?usp=drivesdk (supersedes earlier "no Drive" note for 0.04). No GitHub.
- 0.05 built 2026-12-15 (Cat: "Build both Broadcaster and Thumbnail"): recording-audio fix. Diagnosis of 0.04 mic+media both missing (Active+Background): mixer was mic-driven (music mixed only inside `if(micRead>0)`, so dead mic = no audio samples queued at all); mouth-mic AudioRecord released without joining its reader thread then recorder immediately opened a second AudioRecord (commonly uninitialised/silenced, state never checked, read errors swallowed); only music layers mixed (video-layer audio never decoded); no internal/device audio capture; webControlAudio muted web elements everywhere. Fixes: sample-clock mixer always queues AAC (silence-padded), stopMicAndWait joins mouth-mic thread before recorder opens mic, verified mic creation with MIC/VOICE_RECOGNITION/CAMCORDER + 48k/16k fallbacks and read-error recreation, music+video audio decoded into mix (start-pos sync, loop/mute/volume, scene-switch swaps sources mid-record), AudioPlaybackCapture internal audio in Background when projection granted (screen-capture layer), web audio no longer self-muted + interval re-apply, sample-count audio PTS, encoded samples buffered until muxer starts, live Mic/Media/Internal level bars + error line in stream status, silent-recording warning toast on stop, logcat tag OCBRecorder. versionCode 5, same package/cert as 0.04 (verified SHA-256 match), updates in place. No GitHub/Drive.
- 0.05 gaps: web-layer audio still cannot be mixed directly in Active (WebView has no audio tap; plays aloud only) and in Background playback-capture likely excludes own-app WebView audio; internal audio needs a Screen Capture layer + projection grant, and apps can opt out of playback capture (DRM/some games = silence); music/video decoder sync is approximate (drift/loop gap vs layer player); level meter visible in Active only (Background gets silent-warning toast after stop); not device-verified — Cat to test mic+music+video in Active, and mic+game/internal audio in Background with screen layer.

## Twitch link (2026-12-15)
- Twitch developer app registered under caturteerdev: Orange Cat Broadcaster, Public client, redirect http://localhost, Application Integration.
- Client ID: ry44n9iz2sqepf9n540cqoc0brix2p (public, no secret)
- Next build queue: Background immediate screen/app permission if scene has Screen Capture; capture at Record/Stream; no prompt if no capture layer, hexagon on switch; fix MediaProjection crash (service-owned sequence); bubble End→Settings (Mute Mic / Record target re-trigger permission / End recording); Preview tab between Scenes and Settings (grey screen, double-tap screenshot refresh, save DCIM/Orange Cat Broadcaster/Screenshots); web audio mix attempt; Twitch device-code OAuth login (chat + stream key scopes), RTMP stream, chat monitor.
- 0.06 built 2026-12-15 (Cat: "Build" after Nutty multi-chat research/video study): versionCode 6, same package/cert SHA-256 as 0.05, 133K. Crash fix: BubbleService owns MediaProjection sequence (startForeground mediaProjection first, then getMediaProjection, callback, createVirtualDisplay on bg handler, ~15fps frame cap), try/catch visible toast + state reset, fresh consent per request, cleanup on leave/end. Background select immediately triggers screen/app permission if current scene has Screen Capture (live feed in canvas), no prompt if no capture layer, switching mid-record to capture scene without projection shows hexagon, Record/Stream triggers permission if needed. Bubble tabs Chat/Scenes/Preview/Settings; Settings Mute Mic / Record target (re-triggers permission, choose different app, returns to background) / End Stream (if streaming) / End Recording. Preview grey screen, double-tap composite screenshot + save DCIM/Orange Cat Broadcaster/Screenshots, double-tap refresh. Twitch: device-code OAuth (Client ID ry44n9iz2sqepf9n540cqoc0brix2p, scopes chat:read chat:edit channel:read:stream_key user:read:email), tokens AES-GCM Android KeyStore encrypted in prefs, account shown + logout in Connection, stream key fetched via Helix never shown/logged. Stream button RTMP publish rtmp://live.twitch.tv/app (hand-written RTMP/AMF0 client), record+stream share one encoder (late file muxer waits keyframe). Bubble Chat Nutty-style merged list (platform icon, Twitch TLS IRC irc.chat.twitch.tv:6697), input sends to all logged-in (Twitch toggle; YouTube toggle disabled view-only future), own message echoed. Add Chat Box overlay: font, chat size, new-top/from-below, text colour, drop shadow toggle+opacity/distance/size, outline colour+thickness, opacity/fit; renders in editor/record/stream. Web audio attempt: own-app AudioPlaybackCapture (matching own UID, ALLOW_CAPTURE_BY_ALL + manifest allowAudioPlaybackCapture) separate from internal capture (excludes own UID), decoder mix skipped when web+projection to avoid double-count. No GitHub/Drive.
- 0.06 gaps/not device-verified: MediaProjection crash fix + immediate permission + Record target on Cat's tablet; Twitch device-code login/chat/RTMP stream end-to-end (hand-written RTMP, encoder bitrate record-quality up to 16Mbps may exceed Twitch ingest guidance, no ingest picker/title/category); YouTube not connected (toggle disabled, view-only display future); web audio capture may be blocked by newer WebView policy; chat emotes/badges/viewer-card/filter tabs not implemented; bubble chat keyboard over other apps untested; record+stream simultaneous untested; screenshot composite uses cached video/web frames.
- Cat device test 0.06 2026-12-15 ~18:44 +08: screen capture works (Preview recursive screen+PNG), no crash on permission, Preview screenshot saved DCIM/Orange Cat Broadcaster/Screenshots. Crashes: End recording from bubble Settings; Record target change. Cat: fix these 2 first, research online first (Reddit/GitHub/forums/Android docs), not blind fix.
- 0.07 built 2026-12-15: research notes research-mediaprojection-crashes.md (Android docs single-use token/callback/FGS while-in-use mic/DidNotStartInTime; GitHub notify-kit #44 stop-path startForeground mic crash, screentinker PR27, vezir callback fix, teardown-order guidance, AudioRecord uninitialised stop, muxer single-thread). Fixes: never re-assert FGS types on hide/stop/retarget when already foreground (notification update only), startService instead of startForegroundService when BubbleService already running, mic type only first promotion while visible, mediaProjection only after consent; projection onStop identity check + clear-before-stop + unregister + teardown order listener->VirtualDisplay->ImageReader->unregister->stop, idempotent; Recorder.updateProjection restarts playback-capture on new projection after retarget (generation check); End serialised bg thread muxer->encoder->save copy off UI thread (0.06 copied ~370MB on UI) -> hide bubble -> bring front, double-End guard, no canvas rebuild/mouth mic until encoder stopped; layer snapshots for recorder threads; Recorder stop idempotent + Throwable guards + AudioRecord state checks. versionCode 7, cert SHA-256 matches 0.06, updates in place. No GitHub/Drive. Awaiting Cat retest End + Record target, then rest of checklist.
- Cat device test 0.07 2026-12-15 ~23:29 +08: crashes stopped (End + Record target); capture works if starting scene has capture. Issues: start scene without screen record = no prep permission, Record/Stream MUST trigger perms; after End stream canvas black with tiny capture top-left, display last used scene properly; Twitch login device code + Authorize in browser succeeded (caturteer) but app polling failed "Unable to resolve host id.twitch.tv".
- 0.08 built 2026-12-15: (1) Background Record AND Stream always trigger screen permission if no projection held, regardless of starting scene layers (prepared for switching to a capture scene later; cancelling permission aborts start). Active mode unchanged (capture unavailable warning). (2) Canvas-after-End fix: root cause layers left at initial 200x112dp top-left because layoutLayers ran while canvas had zero size (activity returning from background) and never retried. Fixes: layoutLayers retries (120ms, up to 50) until canvas sized, canvas OnLayoutChangeListener relayouts on size change (scene edit + stream mode), onResume relayouts, bringToFrontAndShowStream reloads last used scene fresh + delayed relayouts, in-app Stop Stream relayouts. (3) Twitch login: INTERNET permission was already present; failure was transient DNS during polling and a single IOException killed the whole login after Authorize. Fixes: ACCESS_NETWORK_STATE added; device-code request retries 6x backoff, token polling retries network/5xx with backoff until code expiry, profile fetch after tokens retries 7x, Helix GET retries 4x, clear DNS error message (check Wi-Fi/VPN/Private DNS), connection disconnect on failure. versionCode 8, cert SHA-256 verified identical to 0.07 (2ec705bb...), updates in place, 137K. No GitHub/Drive. Awaiting Cat retest: start no-capture scene -> Record prompts; End -> last scene full canvas; Twitch sign-in completes.
- 0.08 REBUILT 2026-12-16 (Cat scrapped first 0.08, collected full queue, "Ok now build"): keeps 0.08 fixes (Background Record/Stream always permission, End last scene full canvas, Twitch DNS retry). Added: bubble Audio tab before Preview (OBS panel: mic level/dropdown Auto USB>Device>Bluetooth + refresh, gain, peaking, per-source level/mute/volume; mute music stops, unmute restarts from start); mic gain slider above transition window on prep page; transitions (Scene Setup Transition settings beside Add Scene, Back top-right, Add Image top-left/Back right, 3-per-row grid, long-press delete, DCIM/Orange Cat Broadcaster/transitions, fill-crop 1080p, random fade 500ms/hold >=1s/fade 500ms, black fallback, same audio file continues with Scene B volume, preload active scenes, prep window bottom-right fade/hold/Test/off=cut); Fit to screen/height/width (image/video), Reset position resets everything, web reset only, all confirm; orientation toggles H default on/V off (both=device, both-off warning keeps state); Undo Ctrl+Z + button bottom-right x5 (add/delete/transform/properties) + Redo; music auto bottom layer no visual; multi-layer drag; autosave draft; storage warning <2GB before record; Chat Box mock cat-talk messages every second (Chat A Meow/B NYA/C Meow?, randomised) in setup/prep only, real chat when live. versionCode 8, cert SHA-256 matches 0.07, updates in place. No GitHub/Drive.
- BACKUP REMINDER: remind Cat about backup/export scenes+settings after she reports first actual stream tested and works with no errors.
- 0.08 gaps/not device-verified: audio panel per-source levels approximate (shared media/capture meters), USB hot-plug switch, transition smoothness under encoder load, undo coverage of every property path, autosave timing, mock chat timing, orientation vertical untested (Cat: much later), storage warning threshold.
- Cat device test 0.08 2026-12-16 ~00:26-00:52 +08: fade-to-black transition does not work; screen capture works; audio mic bar insensitive (shout to move), music bar janky/out of sync; Twitch connected caturteer. Spec: Connection Twitch/YouTube/Custom buttons each page like Scene Setup Back top-right Add Account list multiple accounts (same YouTube/RTMP); Model Editor 3-per-row, transition thumbnails smaller 3-per-row; mock chat cat Twitch emotes; Twitch chat connect even recording only, Chat Box real chat streaming or recording; recording quality Low/Medium/High (current High) same pixels Settings+prep sync; prep recording explanation -> quality dropdown, Stream opens options not immediate, Streaming Options -> Stream Outputs list connected on/off feed sent, Stream tab Record VOD toggle default on follows quality sync settings, Stream Now popup platforms 1/line OK/Cancel; chat ticks -> click popup toggles User (Platform), hide unconnected, YouTube read-only no toggle / sendable toggle; build YouTube connection next, no other testing till YouTube sorted.
- 0.09 built 2026-12-16: versionCode 9, cert SHA-256 matches 0.08 (2ec705bb...), 168K, updates in place. No GitHub/Drive. Fade-to-black root cause Paint.setColor(BLACK) reset alpha set before it (preview + encoder composite) — colour first now. Audio bars dB scale (-50..0dB, normal voice moves) + 50ms smoothing fast-attack/slow-release. Accounts store (Accounts.java) migrates caturteer Twitch login + Custom profiles; Connection Twitch/YouTube/Custom pages Add Account/Back top-right/list/remove, multiple Twitch accounts (per-account tokens/chat/stream key), multiple Custom profiles. Model gallery 3-per-row thumbnails, transition thumbs 110dp 3-per-row. Mock chat adds CoolCat/GlitchCat/CatBag/Kappa/PogChamp/LUL. All chats connect on app start/prep/record/stream (recording-only included); Chat Box real chat when recording or streaming, mock only prep/setup. Recording quality Low 4Mbps/Medium 8/High 12.4 same 1920x1080, dropdown prep + Settings synced via prefs. Prep: Stream opens Stream tab (Record VOD default on, quality-following, synced Settings; Stream Now -> popup list -> OK/Cancel), Stream Outputs toggles per account, multi-output RTMP fanout (Twitch keys, Custom server/key, YouTube ingest), VOD stops+saves with stream. Bubble chat Send-to popup User (Platform) toggles, unconnected hidden, YouTube read-only no toggle.
- YouTube (0.09): OAuth2 PKCE public client, no secret, scope youtube only, redirect com.orangecat.broadcaster:/oauth2redirect (manifest), tokens KeyStore-encrypted per account, channels mine, live chat poll (pollingIntervalMillis) + send, prepareStream reuses/creates liveStream+broadcast (auto-start/stop, public) + bind + RTMP ingest, read-only chat via API key + liveChatId. BLOCKER: Google Cloud Android OAuth client must be registered by Cat (browser login/consent hers): enable YouTube Data API v3, Auth platform External/Testing + test user + scope youtube, Android client package com.orangecat.broadcaster SHA-1 4A:8A:DF:8D:98:D0:6E:3D:07:F1:9F:4C:B0:68:8E:66:1E:BA:69:FF, enable Custom URI Scheme, paste Client ID in Connection > YouTube > Add Account setup dialog. Testing-mode refresh tokens expire 7 days; quota 10k/day (chat list 5, send 20). Not device-verified: YouTube login/chat/stream (needs Client ID), multi-output, VOD, fade, bars, account migration.
- 0.10 built 2026-12-16: versionCode 10, versionName 0.10, cert SHA-256 matches 0.09 (2ec705bb...), 172K, updates in place. No GitHub/Drive. YouTube registration done by Cat (browser): Google Cloud project orange-cat-broadcaster, YouTube Data API v3 enabled, Auth platform External/Testing, test users caturteer.toku@gmail.com + caturteer@gmail.com, scope youtube, Android OAuth client package com.orangecat.broadcaster + SHA-1, Custom URI Scheme enabled. Client ID 7298734871-mm9p7rhj0bc5j801oa3d5o3en8vuo3o6.apps.googleusercontent.com baked in as DEFAULT_CLIENT_ID (YouTubeClient.clientId() falls back to it; override dialog kept via Connection > YouTube > "YouTube setup / override Client ID", blank override = built-in default; API-key read-only path unchanged). Add Account goes straight to Google sign-in. Home label fixed to 0.10.
- YouTube multiple channels (Cat 2026-12-16): 1 channel = 1 account entry in YouTube list; same Google login can be added multiple times choosing a different channel each time. OAuth prompt=select_account consent so Google account/brand-channel picker shows every Add Account / Switch channel (token is bound to channel chosen at consent). After OAuth: channels?part=snippet&mine=true&maxResults=50 plus managedByMe=true best-effort (content-partner-only per Google docs, error ignored), deduped; if >1 returned Cat picks in-app ("Choose YouTube channel" dialog, cancel drops half-added entry), channelId+title stored on entry and shown as card subtitle. Duplicate channelId on another entry: new duplicate dropped, "already added" toast. Each YouTube card has Switch channel (re-login same entry, pick different account/channel). Chat/stream prefer liveBroadcast/liveStream whose snippet.channelId matches chosen channelId; if none match, none used rather than wrong channel. LIMITATION: API normally returns only the one channel bound to consent (managedByMe needs YouTube content partner + onBehalfOfContentOwner), so extra channels are added by Add Account again / Switch channel and choosing that channel in Google's picker. Not device-verified: YouTube sign-in/channel pick/chat/stream, Testing-mode 7-day refresh expiry, quota.
- 0.11 built 2026-12-16 (Cat device test 0.10): prep Record/Stream/Stream Outputs are proper tabs (root cause tabs broken: Stream/Outputs panels were stacked below quality row inside fixed-height props box and clipped off bottom, Stream Now cut off). Now one scrollable panel per tab, selected tab highlighted, action button bottom-right of panel (Record tab ● Record/Stop, Stream+Outputs tabs Stream Now/Stop Stream). Model Editor true 3-per-row cards like Thumbnail project card (preview, name, Main+N expressions, Open + ☰ Edit/Duplicate/Delete), spacers keep 1/3 width (was 2-per-row, single model stretched full width). YouTube OAuth redirect fix: consent succeeded (Caturteer-Channel) then google.com homepage, not added. Root cause: redirect com.orangecat.broadcaster:/oauth2redirect is path-only (single slash, no host) but manifest filter declared host=oauth2redirect, which never matches; also Google Android clients expect reversed-client-ID scheme. Now redirectUri derived from client ID: com.googleusercontent.apps.7298734871-mm9p7rhj0bc5j801oa3d5o3en8vuo3o6:/oauth2redirect, manifest scheme-only filters (reversed ID + old package scheme fallback), exact redirect stored at auth start and reused in PKCE token exchange, state validated. Override Client ID note: manifest only registers baked-in ID scheme, so a different override ID's redirect will not return to app until manifest updated. versionCode 11, cert SHA-256 matches 0.10, updates in place. No GitHub/Drive. Not device-verified: YouTube sign-in return/channel add, prep tabs, model cards.
- 0.11 REBUILT 2026-12-16 (Cat: "auto load it also"): YouTube entries actually had added twice as unnamed "YouTube (YouTube)", visible only after reopen. Root cause: 0.10 saved a placeholder entry BEFORE OAuth, so each attempt left one even though redirect landed on google.com; channel title never fetched. Fixes: no placeholder (entry created only on OAuth success in saveChannel); auto-load — redirect launch skips splash and lands on YouTube list, onResume refreshes connection list, ok/err reshows + refreshes; refreshYouTubeAccounts removes token-less unnamed placeholders, sequentially fetches channel title/id for entries missing it (needsChannelRefresh/refreshChannel), dedupes same channelId (saveChannel synchronized); channel fetch retries 4x; duplicate redirect intent/code ignored; pending account cleared. Existing duplicate placeholders on Cat's tablet should clean up on opening Connection > YouTube; if tokens exist, names auto-fill (e.g. Caturteer-Channel) and same-channel duplicate drops. versionCode 11, cert SHA-256 matches 0.10, 176K. Not device-verified.
- Cat device test 0.11 2026-12-16 ~01:30 +08: YouTube working (Caturteer-Channel, deduped); multi chat lists Twitch + YouTube; recording, Twitch chat receiving, entering a reply CRASHED. Spec: Twitch chat works streaming and not; YouTube chat capture+send only when streaming.
- 0.12 built 2026-12-16 (Cat: "Rebuild"): chat reply crash root cause TwitchClient.sendMessage wrote to IRC socket on UI thread (bubble Send) -> NetworkOnMainThreadException (RuntimeException, not caught IOException). Fix: send on bg thread, catch Throwable, ChatStore echo only after successful write; bubble send handler wrapped Throwable, Twitch not-connected triggers connect + "connecting" toast. Twitch chat always: connectAllChats connects Twitch on app start/prep/record/stream, never disconnected on stream stop. YouTube chat streaming-only: connectChat no-op unless Engine.streaming, disconnectChat (generation-guarded poll loop exits on stream stop) called when not streaming / stream stops / all outputs fail; startStream connects YT chat after streaming=true (even if YT output off); sendMessage skips with "only when streaming" when not live, bubble skips YT + toast if only YT selected, status line "chat inactive (streaming only)" / "live chat". versionCode 12, versionName 0.12, cert SHA-256 matches 0.11 (2ec705bb...), updates in place. No GitHub/Drive. Not device-verified: reply send while recording, YT chat start/stop with stream.
- Cat device test 0.12 2026-12-16 ~01:40 +08 (screenshot): multi chat bubble over My Files, caturteer (Twitch) chat connected, Caturteer-Channel (YouTube) chat inactive (streaming only) as specced, her sent message "nyaaa nyaaa" shows in chat — reply send works, no crash reported. QUEUED spec, not built (Cat has not said build): Enter to send — keyboard Enter in the multi chat message input should send, same as tapping Send.
- 0.13 built 2026-12-16 (Cat: "Now rebuild"): Enter to send in bubble multi-chat input (IME_ACTION_SEND + Enter key, same as Send button). Bubble panel + chat preview follow bubble head while dragging. Messenger-style chat preview bubble for new chats while minimised (platform icon + user: text, 2 lines, tap opens Chat, auto-hide 4.5s, latest replaces). Tap outside bubble window auto-minimises (FLAG_WATCH_OUTSIDE_TOUCH + ACTION_OUTSIDE, not in lock mode). Press-hold bubble head (500ms) toggles lock mode: panel stays open 50% opacity + FLAG_NOT_TOUCHABLE touch-through, head solid/touchable, hold again returns normal; lock preserved across tab rebuilds, cleared on minimise. Per-channel settings (tap Twitch/YouTube card or Settings button): rename display name (displayName field, Accounts.label prefers it, blank = real name; applies Twitch + YouTube, shown in lists/chat status/Send-to/outputs). YouTube channel RTMP output choice (rtmpOutputId): Automatic YouTube ingest (default) / a Custom RTMP profile (stream sent via that server/key, prepareStream skipped, broadcast must be started manually for chat) / None (no video, excluded from enabledOutputs, chat only while streaming elsewhere). versionCode 13, versionName 0.13, cert SHA-256 matches 0.12 (2ec705bb...), updates in place. No GitHub/Drive. Not device-verified: outside-tap vs keyboard interaction, lock touch-through, preview bubbles, Enter send, custom-RTMP YouTube routing.
- Cat device test 0.13 2026-12-16 ~01:56 +08: TokuCatSu YouTube channel added, per-channel settings shown, but app does not pull existing RTMP settings (YouTube Studio shows Base Stream / Default stream key / Vertical Stream keys). Cat: "Rebuild".
- 0.14 built 2026-12-16 (Cat: "Rebuild"): per-YouTube-channel settings now pull existing stream keys via liveStreams.list?part=id,snippet,cdn,status&mine=true&maxResults=50 (filtered to chosen channelId when present), listed as radio options "YouTube stream key: <title>" + ingestion address + resolution/frameRate + streamStatus, with Refresh stream keys button and loading/error status (Automatic/Custom/None still available on error; save before load preserves previous choice). Choice stored rtmpOutputId="yt:<liveStreamId>" ("" automatic first/default, "none" chat-only, otherwise Custom profile id). prepareStream uses exactly the chosen stream (clear error if it no longer exists, no silent fallback), prefers broadcast already bound to that stream (contentDetails.boundStreamId, active then upcoming), binds broadcast to chosen stream, bind failure surfaced for chosen key. Stream key values (streamName) never shown in UI, stored, or logged — listStreams deliberately does not read streamName; it is fetched fresh in prepareStream only for the RTMP URL. versionCode 14, versionName 0.14, cert SHA-256 matches 0.13 (2ec705bb...), 185K, updates in place. No GitHub/Drive. Not device-verified: pulled key titles on Cat's channels, chosen-key stream/broadcast binding end-to-end.
- Cat device test 0.14 2026-12-16 ~02:01 +08: 2 YouTube channels connected (Caturteer-Channel, TokuCatSu, both in Connection > YouTube) but Stream Outputs showed only caturteer (Twitch) + Caturteer-Channel (YouTube). Cat: "Rebuild".
- 0.15 built 2026-12-16 (Cat: "Rebuild"): Stream Outputs lists every connected account/channel with count header "Stream Outputs (N connected)", each row own toggle (multiple YouTube/Twitch/Custom, no per-platform collapsing; read-only listed disabled, YouTube RTMP-None listed "chat only"). Prep panel auto-refreshes onResume when not recording/streaming so channels added in Connection appear without re-entering. Accounts store hardened: all load/save/list/upsert/remove synchronized, save commit() not apply() (new channel survives immediate update/kill), newId UUID (timestamp ids could collide and merge channels), output toggle setOutputOn by id load-modify-save (toggling one channel cannot overwrite another from stale snapshot). enabledOutputs dedupes by account id only, never platform, excludes read-only/RTMP-None; startStream fanout already per enabled output, so both YouTube channels + Twitch stream when toggled on. versionCode 15, versionName 0.15, cert SHA-256 matches 0.14 (2ec705bb...), 181K, updates in place. No GitHub/Drive. Not device-verified: both YouTube channels in outputs + dual-YouTube fanout end-to-end.
- 0.16 built 2026-12-16 (Cat queue + updates): (1) Audio meters much more sensitive both bubble + Main: levelFrac/levelBar -70..-10dB (was -50..0 / rms*6), bubble smoothing inverse updated, Main bar 10 blocks. (2) Bubble Settings panel width −/+ buttons (40dp steps, 320-760dp clamped to screen), persisted bubblePanelWidthDp, applied immediately to panel layout. (3) Mic watchdog: Recorder watchdog thread (read stalled >2s stops record to unblock, micLoop recreates on preferred device), read-error threshold 25, sustained exact-zero frames >2.5s recreate (10s cooldown), PNG mouth driven every mixer frame from recorder level so it revives without scene change; Main mouth mic refactored to recreating reader thread (errors/zero) + pngTick stall restart >2s. USB hot-plug (Cat update): AudioDeviceCallback in Recorder + Main — USB/preferred device added re-acquires automatically (even same id), removal falls back to device mic and keeps watching for USB return; debounced, no unplug/replug or scene change. Background mic (Cat update): root cause BubbleService asserted mediaProjection FGS type only and never microphone, so Android silenced mic when other apps foreground; now microphone type always asserted while activity visible (projection consent / record-stream start before moveTaskToBack), plus ACTION_MIC_FGS mic-only foreground service started in ensureEncoder (Active recording backgrounded too, stopped when idle/no projection). Recorder updates Engine.micLevel + mouth on its own threads, bubble Audio poll runs in service — independent of MainActivity lifecycle. (4) Screen capture stale/black: BubbleService tracks frame time + 9x9 near-black sample + last good frame; Engine.captureStaleOrBlack (no frame >1.5s or near-black); composite + ScreenView preview draw orange 12-segment rotating spinner + "Loading…" over dimmed last good frame instead of black. (5) Bubble Settings Start Recording when not recording (incl. while streaming, VOD-style on same encoder via startRecordingFromBubble reusing startRecordingInternal; End Stream then saves it) and End Recording when recording (endRecordingFromBubble: while streaming ends only recording, recording-only keeps end-session flow). (6) Stream Outputs: all accounts (Twitch + every YouTube + Custom) with count header, scrollable panel reset to top on tab show (retained scroll could hide Twitch row), enabledOutputs unchanged all-enabled fanout. (7) + button per output row: Twitch dialog loads current title/category/tags (GET helix/channels), category search (search/categories, tap result), tags max 10, PATCH helix/channels title/game_id/tags; scopes channel:manage:broadcast + moderator:read:followers + channel:read:subscriptions added to device-code login, 401/403 gives clear re-login message + Re-login buttons (dialog + channel Settings, preserves account fields). YouTube dialog: reuse previous (liveBroadcasts mine + completed, deduped, category/privacy/madeForKids enriched via videos.list), title, description, category dropdown (videoCategories.list SG assignable, fixed fallback), thumbnail pick/preview + thumbnails.set upload (JPEG ≤1280x720), playlists multi-check (playlists.list mine + playlistItems.insert), made-for-kids, visibility, schedule date/time pickers or go-now; liveBroadcasts.insert (snippet title/desc/categoryId/scheduledStartTime, status privacy/selfDeclaredMadeForKids, contentDetails enableAutoStart/Stop) + videos.update category/privacy + liveBroadcasts.bind to chosen stream key from channel settings (Automatic first key / yt:<id> chosen; Custom/None not bound with warning); broadcastId stored pendingBroadcastId/title, prepareStream prefers it and consumes it so Stream Now uses it; output row shows "broadcast ready: title". Custom + edits profile (save returns to outputs; stream key never shown/prefilled, blank keeps existing). (8) Highlights: ChatStore highlight flag+kind, rendered orange band/⭐ in bubble chat + preview and scene Chat Box (ChatRenderer). Twitch EventSub websocket wss://eventsub.wss.twitch.tv/ws (minimal RFC6455 client, session_welcome/reconnect/keepalive, channel.follow v2 + channel.subscribe; 403 missing scopes logs + stops retrying 30min) plus IRC USERNOTICE sub/resub/subgift/submysterygift fallback, deduped 60s between paths. YouTube newSponsor/memberMilestone/membershipGifting/superChat/superSticker highlighted; NO plain new-subscriber event exists in YouTube API (honest limit, noted in dialog). versionCode 16, versionName 0.16, cert SHA-256 matches 0.15 (2ec705bb...), 218K, updates in place. No GitHub/Drive. Stream keys never shown. Not device-verified: everything — esp. Twitch re-login for new scopes then title/category/tags save + follow/sub EventSub, YouTube broadcast create/schedule/bind/thumbnail/playlists + Stream Now using it, USB hot-plug re-acquire, background mic/meter/mouth with other apps foreground, capture spinner on stale/black, bubble Start Recording while streaming, Twitch row visible in outputs.
- 0.17 built 2026-12-16 (Cat: bubble open/click-out triggered Loading; streamed screen must be persistent, Loading last resort only). Root cause: 0.16 captureStaleOrBlack() = spinner after 1.5s without a frame OR instantly on a near-black frame; opening the bubble pauses single-app capture (frames stop / turn black), so it tripped immediately. Fix: Engine capture state machine — last good frame frozen full-opacity while paused/black; spinner only if (a) no good frame ever 4s after capture start, (b) continuous near-black 30s, or (c) no frames at all 90s after last good. Any good frame returns to live + resets timers. Retarget/stop clears frozen frame (no wrong-app freeze). versionCode 17, versionName 0.17, cert SHA-256 matches 0.16 (2ec705bb...), 218K, updates in place. No GitHub/Drive. Not device-verified: bubble open/click-out during CSP single-app stream stays frozen (no Loading), long switch-away eventually shows spinner, return to app resumes live instantly. Thresholds (30s black / 90s no-feed) are judgement calls, tune on Cat feedback.
- 0.18 built 2026-12-16 (Cat: bubble Settings opacity bar for locked mode only, default current, max 100; resize +/- must scale whole window, not just thinner width). Locked opacity slider in bubble Settings: default 50% (old fixed value), range 10-100% (min 10 so locked panel never fully invisible), persisted bubbleLockedOpacityPercent, applies only in lock mode (unlocked always 100%), dragging previews alpha live and release restores. Resize reworked: panel content laid out at base width (440dp cap screen-16), root view scaled by percent (60-170%, step 10, capped by screen width), overlay window sized base*scale in both width and height so text/buttons/padding scale proportionally; old bubblePanelWidthDp migrated (440dp=100%) and kept in sync; window re-measured/refit on tab open and Send-to popup toggle, position clamped on screen incl. follow-head drag. versionCode 18, versionName 0.18, cert SHA-256 matches 0.17 (2ec705bb...), 222K, updates in place. No GitHub/Drive. Not device-verified: +/- scaling feel/clipping on tablet, scaled touch targets, chat keyboard with scaled window, locked opacity preview/apply, Send-to popup refit.
- 0.19 built 2026-12-16 (Cat: everything working, do backup; backups in DCIM > Orange Cat Back Ups as json zip/single file only; backup in main screen Settings menu). Main Settings (now scrollable) Backup section: "Backup now" / "Restore from backup" with progress + result dialogs, blocked while recording/streaming. Single zip OrangeCatBroadcaster-Backup-yyyyMMdd-HHmmss.zip in DCIM/Orange Cat Back Ups containing backup.json (scenes, active scenes, transitions refs, settings allowlist, sanitised accounts), assets/ (layer image/video/music/still + transition images, deduped, missing reported), models/ (PNGtuber model state images + Emotes + emotes.txt from DCIM/Orange Cat Broadcaster/PNGtuber/Models, Trashcan skipped). Excluded: Twitch/YouTube tokens, stream keys, Custom RTMP key, YouTube API key, OAuth verifier/state, recording-folder SAF grant. Restore lists zips in that folder (newest first, date/size), confirm-overwrite, extracts assets to DCIM/Orange Cat Broadcaster/Restored Assets (audio to Music/Orange Cat Broadcaster/Restored Assets), transitions back to transitions folder, models back to models folder, rewrites scene/transition uris (original uri fallback), applies settings, replaces account list preserving this device's Custom key/pending broadcast for matching ids (tokens untouched, same-device logins keep working; new device re-login/re-enter key). versionCode 19, versionName 0.19, cert SHA-256 matches 0.18 (2ec705bb...), 230K, updates in place. No GitHub/Drive. Not device-verified: backup zip creation in DCIM/Orange Cat Back Ups on Cat's tablet, restore round-trip (scenes/assets/models), large video/music asset backup time/size.

## 0.20 (2026-12-16)
- Cat: Broadcaster exports models importable into PNG Camera, and PNG
  exports importable into Broadcaster; same DCIM > Orange Cat Back Ups.
- Built 0.20 (code 20, same cert, updates in place). Shared model zip
  format with PNG Camera 0.34: OrangeCatModel-<name>-<stamp>.zip,
  model.json + models/<Model>/ states/Emotes/emotes.txt/hotkeys.txt.
- Export Model (zip) + Import from zip in Model Editor; Export also in
  model card menu; both also in main Settings under Backup.
- Import accepts model zip OR either app's full backup zip (models
  only), renames on clash "Name (2)", never overwrites. Picker lists
  DCIM/Orange Cat Back Ups + "Pick zip file..." SAF (scoped storage
  hides the other app's zip from MediaStore listing).
- 0.19 full backup/restore unchanged (models already included).
  Home label 0.20. No GitHub/Drive.
- Not device-verified: cross-import both ways on Cat's tablet.

## 0.21 (2026-12-16)
- Cat device test: Backup failed "Primary directory DCIM not allowed
  for content://media/external/file; allowed directories are
  [Download, Documents]". Cat: export to Documents then.
- Built 0.21 (code 21, same cert 2ec705bb..., updates in place).
  BACKUP_DIR now Documents/Orange Cat Back Ups for full backup,
  model export, restore/import listing (SAF "Pick zip file..." kept
  for cross-app). UI text updated. Home label 0.21. No GitHub/Drive.
- Not device-verified: backup zip creation in Documents on tablet.

## 0.22 (2026-12-16)
- Cat: remove model export from Settings; Model Editor only 1 import
  button, no top Export Model button (export via hamburger).
- Built 0.22 (code 22, same cert, updates in place). Settings keeps
  Backup now / Restore only. Model Editor top row: + Make New Model /
  Import Model; Import opens chooser "From Orange Cat PNG Camera" /
  "From zip file..." (both old routes kept). Export via card hamburger
  Edit/Duplicate/Export (zip)/Delete (unchanged).
- No GitHub/Drive. Not device-verified: import chooser routes.

## 0.23 (2026-12-16)
- Cat: zip importing not working; import list stale (deleted Model 01
  still offered); importing model or zip triggers rename popup,
  original name prefilled but editable.
- Root causes: deleted PNG models only hidden via hidden-models.txt
  (files remain in DCIM) and Broadcaster import list ignored it; SAF
  picker filtered application/zip only; import used ZipFile cache copy
  and silently swallowed extraction failures; duplicate-suffix state
  filenames ("closed-open (1).png") are ignored by model loaders.
- Built 0.23 (code 23, same cert, updates in place). Import list
  excludes hidden PNG models. Zip import: broad mime picker +
  persistable grant, peek model names first, rename popup per model
  (prefilled, clash note, Cancel aborts), streaming ZipInputStream
  extraction handling nested/backslash/root-state entries, normalised
  state filenames, insert retries, detailed failure report. Direct
  "From PNG Camera" import also rename popup. Export normalises state
  filenames. No GitHub/Drive.
- Verified: builds, cert identical to 0.22, dex strings, synthetic zip
  peek/normalise simulation. Not device-verified: zip import on tablet.

## 0.23Stable (2026-12-16)
- Cat: compile once more, update repo, build as stable.
- Built 0.23Stable (code 23, same cert, updates in place).
- Repo Orange-Cat-Broadcaster- updated at Cat trigger, source added
  under orange-cat-broadcaster/, commit 3d69546. Binary icon excluded.
- Drive Output anyone-with-link:
  https://drive.google.com/file/d/18catL8Jm1uwsTlgdew50_D1DD8Ocyn_M/view?usp=drivesdk
  Old Broadcaster 0.04 Drive APK left in place (Cat only named PNG
  APK for deletion).

## Linux 0.01 (2026-12-17, Steam Deck)
- Cat asked Broadcaster for Steam Deck/Linux. Built portable tar.gz:
  linux/Orange-Cat-Broadcaster-Linux-0.01.tar.gz (118MB, sha256
  9bf208f1...), PySide6 6.8.1 + static FFmpeg 7.0.2 bundled, system
  python3, data/ beside app. Scenes/layers image/video/music/PNG
  model/webcam/screen/text/chat box, drag+wheel scale, record MP4,
  RTMP Twitch/YouTube/Custom (key local only), Twitch chat read.
  720p default. No OAuth/chat-send/YouTube chat/bubble in Linux v1.
  Screen layer Desktop/X11 only, not Game Mode.
- Verified offscreen selftest: frame render + MP4 record (h264/aac).
  Not verified on Steam Deck: Game Mode launch, mic ALSA/PipeWire,
  webcam, RTMP live, video/music playback backend on Deck.
- Drive Output uploaded file id 17O-25cEHDCf_mCyOD3Z6576EpyfK9huD;
  anyone-sharing approval timed out, sharing not confirmed.

## 0.24 (2026-12-18)
- Cat: Add Replace Video option in Properties; same for music. Build.
- Built 0.24 (code 24, same cert 2ec705bb..., updates in place over
  0.23Stable, 238,078 bytes, sha256 49bc75f6...). APK here only:
  no Drive upload, no GitHub/repo touched.
- Video layer Properties now has "Replace video" under Volume;
  music layer Properties has "Replace music" (same spot, matching
  existing "Replace image"). Picker is the same system document
  picker as Add (video/* or audio/*, persistable read grant).
- Replace keeps the layer in place: same layer order, position,
  rotation, opacity, Loop/Mute/Volume. Video keeps its width and
  centre; height follows the new video's aspect (same as Replace
  image). Layer name updates to the new file name. Scene marked
  dirty (autosave draft + Save Scene as usual); Undo restores the
  old file (pushUndo added to replace, incl. image).
- Old playback stopped before swap: VideoView stopPlayback, music
  MediaPlayer stop/release, cached video frame cleared — otherwise
  rebuildCanvas reuses the player and old audio would keep playing
  under the new file. New video/music starts playing in editor
  (music respects Mute: stays silent until unmuted, as before).
- Verified: builds, badging vc24/0.24, cert identical to
  0.23Stable, "Replace video"/"Replace music" strings in dex.
- Not device-verified: replace video/music on Cat's tablet (old
  audio fully stops, new file plays, size/position kept, undo).

## 0.25 (2026-12-18)
- Cat bug report: during recording, scene audio playing aloud but not
  recorded in; both music (audio) and video layers affected. Rebuild.
- Built 0.25 (code 25, same cert 2ec705bb..., updates in place over
  0.24, APK here only: no Drive, no GitHub/repo).
- Mix is mic + music layers + video layers (+ internal/web capture in
  Background as before), all decoded into the one AAC track.
- Root-cause fixes (several paths could each silence scene audio):
  (1) mediaSpecs() no longer returns empty when a web layer is present
  in Background — music/video always decoded into the mix; own-app
  web capture only when web layer and no music/video (no double-count).
  (2) updateMediaSpecs() no longer keeps a dead decoder by uri match.
  (3) Decoder watchdog in mixer: errored/finished-early/stalled
  (>5s no frames, ring empty) music/video decoders restart, bounded
  retries/backoff; non-loop finished normally stays finished.
  (4) Extractor opens via ParcelFileDescriptor first (SAF/content),
  then context uri, then file path. mediaError always set/cleared.
  (5) Record/stream start re-syncs media specs to current scene even
  if encoder already running; Replace video/music while recording
  re-syncs; Properties Volume/Loop now sync to recorder mix.
  (6) Muxer per-track pts rebased at recording-file start (late-start
  recording after streaming begins near 0 on both tracks; RTMP pts
  unchanged). (7) Stop order: encoder drains final samples into
  muxer before muxer stop (streaming case still closes file only).
- Verified: builds, badging vc25/0.25, cert identical to 0.24,
  watchdog strings in dex.
- Not device-verified: Cat retest — record Review scene (video +
  music playing), check recorded file has video-layer audio, music
  and mic; Media meter in record status should move; also
  stream-then-record and Background modes.

## 0.26 (2026-12-18)
- Cat spec: (1) Edit Model Active = "Default" when model loaded;
  Default button at bottom of scene Set Active (auto-switch mix)
  resets scene Active from model default; model editing must save
  Active properly. (2) Mic noise suppression in bubble Settings:
  toggle + amount bar + Get Noise Profile (10s mic capture,
  countdown on screen, re-tap re-records, profile resets when app
  closes); bubble during recording/streaming. (3) Hotkeys bubble
  tab between Audio and Preview, PNGtuber triggers, blank
  "Coming soon" for now.
- Built 0.26 (code 26, same cert 2ec705bb..., updates in place over
  0.25, APK here only: no Drive, no GitHub/repo).
- Active/Default split: Expression.active = model default (Edit
  Model "Active (Default)", emotes.txt). Scene layer activeEmotes =
  that scene's mix only; scene checkboxes no longer overwrite the
  model (previously they wrote emotes.txt immediately, and OG PNG
  Camera Active overwrote Broadcaster's on load — both removed).
  Freshly loaded model starts with model-default Active; saved
  scene mix is preserved on scene load; Default button re-reads
  emotes.txt fresh and resets the scene mix. saveEditor writes
  emotes.txt, reads it back and verifies, toasts if Active did not
  save; same-name PNG Camera model emotes.txt kept in sync.
- Noise suppression (new NoiseSuppressor.java): bubble Settings
  (now scrolls) toggle + "Noise removal amount" bar (both persist)
  + Get Noise Profile with on-screen "Stay quiet — Ns" countdown.
  Capture taps raw mic (recorder mic while recording/streaming,
  mouth mic otherwise), 10s, average spectrum. Profile memory-only
  (resets on app close), re-tap re-records/replaces. Default
  without profile: Android NoiseSuppressor effect on recorder mic
  + amount-controlled downward expander in mixer. Profile when
  captured: spectral subtraction (1024 FFT, 50% overlap-add, gain
  smoothing) replaces expander; mic only, music/video/capture
  untouched; mouth/meter follow suppressed mic.
- Hotkeys tab: Chat / Scenes / Audio / Hotkeys / Preview /
  Settings; Hotkeys body is "Coming soon" only.
- Verified: builds, badging vc26/0.26, cert identical to 0.25,
  feature strings + new methods in dex. Synthetic JVM test of
  NoiseSuppressor: default quiet noise -14.3dB, voice ~0dB;
  profile noise-only -23.4dB, voice+noise ~0dB; disabled
  untouched. (Test caught+fixed a short[]/float[] arraycopy bug in
  the profile path before delivery.)
- Not device-verified: Cat test — Edit Model Active saves and a
  newly loaded model starts with it; scene Active changes do not
  change model default; Default button restores; noise toggle/
  amount/profile countdown + recorded/streamed mic quality (fan
  reduced, voice not eaten/warbly), profile gone after app close;
  Hotkeys tab placement with 6 tabs on her tablet.

## 0.27 (2026-12-18)
- Cat device test 0.26 (screenshot + uploaded recording): recording
  started in Active mode but bubble did not appear; video playback
  super laggy; status warned "No audio track in ... Episode
  Montage.mp4". Build. APK here only: no Drive, no GitHub/repo.
- Uploaded recording inspected: 7.66s 1920x1080 H.264 + AAC stereo
  (audio track EXISTS), but mean -49.4dB/max -36dB constant =
  faint mic/fan only, music not audible in mix; video 188 frames =
  24.6fps avg, irregular 32-47ms intervals (target 30fps).
- Bubble: showBubbleForSession() on record start and first stream
  output in ANY mode (was Background only); hides when recording+
  streaming both end. Needs overlay permission, toast once if not
  granted.
- Lag root causes: (1) recorded video layer frame came from
  MediaMetadataRetriever seek+full-res decode every 500ms (2fps in
  recording, CPU thrash vs encoder/preview). Now TextureView +
  preserved MediaPlayer; composite grabs actual playing frame
  scaled to layer size, up to 30fps adaptive (66ms if grab >12ms).
  Retriever only as Background fallback, scaled/single-flight/250ms.
  Stale SurfaceTexture callbacks generation-guarded. (2) Software
  composite scaled full-res image/PNG bitmaps with filtering every
  frame: pre-scaled cache per layer (1:1 blit). (3) Web-frame
  capture posted a UI runnable 30x/s unconditionally: now only
  when a web layer is due. (4) Encoder keyframe 1s -> 2s, realtime
  priority + operating rate 30. (5) Video loop cadence stays on
  30fps grid instead of phase-shifting after slow frames.
- Audio: montage has no audio track by design, so that warning was
  technically true but masked real failures (single shared
  mediaError string; music decode error could be overwritten by
  the montage warning). Now per-decoder errors aggregated; silent
  video layer logs only, music no-audio/decode failure warns.
  Decoder configure fallback (plain format, findDecoderForFormat)
  if PCM_ENCODING/extractor format rejected. Revive has no hard
  5-retry cap: backoff 3-30s, retries reset after sustained frames.
- Built 0.27 (code 27, same cert 2ec705bb..., updates in place over
  0.26, 250,366 bytes, sha256 7b7f3095...).
- Not device-verified: bubble appears on Active record/stream and
  hides at end; video layer smoothness in preview + recording
  (TextureView grab), Background-mode video fallback; music audible
  in recording + Media meter moving; no false montage warning.

## 0.27Stable + Test fork (2026-12-18)
- Cat: "I want to set this version as stable first and I want you
  to create the same app but another fork. Label it as a test
  version" + "Stay Test until Cat says main."
- 0.27 promoted to 0.27Stable (vc27, same cert 2ec705bb..., updates
  in place over 0.27; only versionName + home note changed).
  APK here only: no Drive, no GitHub/repo. 250,366 bytes,
  sha256 4b35260e...
- Fork created at ~/workspace/orange-cat-broadcaster-test/ :
  Orange Cat Broadcaster Test, package
  com.orangecat.broadcaster.test, 0.27Test vc27, same cert,
  installs side-by-side with stable (own prefs/accounts/scenes).
  Own external folders DCIM/Orange Cat Broadcaster Test/...
  (models/recordings/screenshots/transitions) so test builds
  cannot touch stable data; Documents/Orange Cat Back Ups and
  DCIM/Orange Cat PNGtuber stay shared, backup format unchanged
  (cross-import both ways). Purple launcher icon. Own OAuth
  scheme com.orangecat.broadcaster.test; reversed-client-ID
  YouTube filter removed (belongs to stable package) — YouTube
  login in Test likely needs its own OAuth client.
- RULE: Broadcaster work stays on the Test fork until Cat says
  main. Stable line frozen at 0.27Stable.

## 0.28Stable (2026-12-18) — icon only
- Cat correction: "Stable apps stable next icon only." Normal
  Broadcaster is stable, so 0.28Stable (vc28, same cert
  2ec705bb..., updates in place over 0.27Stable, 348,993 bytes,
  sha256 309e0bc4...) changes ONLY the launcher icon (Cat's new
  Orange Cat Broadcaster icon, all densities mdpi–xxxhdpi;
  source kept at icon.png, build.sh regenerates densities from
  it) plus versionName/home-note labelling. NO ghost drag or any
  other code change in normal — verified no GhostDrag in dex.
  Ghost drag went to the Test fork only (0.29Test).
- APK here only: no Drive, no GitHub/repo (coordinator handles).
- Not device-verified: new icon on launcher, update-in-place.

## Linux 0.02 (2026-12-18)
- Cat: build all apps with new icons. Linux 0.02: new Broadcaster
  icon (icon.png 512px in bundle root, window/app icon), version
  bump, ghost drag added to scene + layer lists (lifted
  semi-transparent row follows cursor, dimmed placeholder, other
  rows shift live, Esc cancels; ↑/↓ buttons kept). Same portable
  structure as 0.01 (PySide6 + static FFmpeg, data/ beside app).
- linux/Orange-Cat-Broadcaster-Linux-0.02.tar.gz, 123,126,101
  bytes, sha256 d9f8df20..., 438 entries, no data/ shipped.
- Verified: py_compile; offscreen --selftest from the 0.02 dist
  (frame render + MP4 record h264/aac, 262,192-byte recording;
  needed a test-only libEGL stub on this VM — libEGL is absent
  here and not bundled, SteamOS provides it; first attempts under
  parallel Android-build load produced a 48-byte MP4, reruns
  passed twice, 0.01 dist passed the same way); programmatic
  GhostList test (mid-drag order shifts, scene/layer reorder
  handlers keep active scene identity, window icon set).
- Not verified on Steam Deck: Game Mode launch, icon in Steam
  library, drag feel with trackpads, mic/webcam/RTMP as before.
