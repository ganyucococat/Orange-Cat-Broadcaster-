# OBS Studio — Streaming, Encoders, Audio, Multistreaming, Virtual Camera, Plugins & PNGtuber Integration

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

## 1. Linking OBS to a stream server: RTMP/RTMPS ingest

### 1.1 How it works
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

### 1.2 Stream keys: secrecy, leaks, reset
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

### 1.3 Service presets in OBS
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

### 1.4 TikTok key access restrictions ⚠️ (rules change; check your account)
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

### 1.5 Ingest server selection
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

### 1.6 Bandwidth test mode / testing without going live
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

## 2. Encoder settings

Settings live in **Settings → Output**. **Simple** mode exposes encoder + bitrate + preset and uses
sane defaults (incl. 2 s keyframes); **Advanced** mode splits Streaming / Recording / Audio /
Replay Buffer tabs and unlocks rate control, keyframe interval, B-frames, per-track audio, etc.
Use Advanced for anything in this section.

### 2.1 Encoder comparison: x264 vs NVENC / AMF / QSV (+ Apple VT)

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

### 2.2 Universal streaming settings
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

### 2.3 Bitrate by resolution / fps / platform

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

### 2.4 Canvas / output scaling
- **Base (Canvas) Resolution** (Settings → Video) = the scene you compose (usually your monitor,
  1920×1080). **Output (Scaled) Resolution** = what is encoded/sent (and what Virtual Camera sends).
- Downscaling 1080p canvas → 720p output in OBS is normal and cheap; **Downscale Filter: Bicubic**
  (sharper) or **Lanczos** (sharpest, slightly more GPU). Bilinear is softest/cheapest.
- **FPS:** 60 for fast games, 30 for talk/slow content (halves encoder + bitrate pressure).
  Match capture/source fps where possible to avoid judder; 25/50 only for PAL-specific workflows.
- In Advanced Output there's also per-output **Rescale Output** — that's how recording can be
  1080p while stream is 720p (or a multistream target differs), at extra scaling/encode cost.

### 2.5 Twitch Enhanced Broadcasting (Multitrack Video) ⚠️ newer, evolving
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

### 2.6 Recording while streaming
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

### 2.7 Replay Buffer
- Advanced Output → **Replay Buffer**: keeps the last N seconds (e.g. 60–240 s) encoded in RAM;
  a hotkey (Settings → Hotkeys → Save Replay) dumps it to a file — instant clips without recording
  everything. Uses the recording encoder settings; RAM cost scales with bitrate×duration
  (CQP recordings can make this large — cap duration/memory in the same tab).
- Start/stop it deliberately (Controls dock / hotkey); forgetting it's on wastes RAM/encoder,
  forgetting it's off loses the clip. It is separate from streaming — works offline too.


---

## 3. Multistreaming (simulcasting)

OBS alone sends **one stream to one service**. Multistreaming = same show to several platforms at
once. Two architectures, with opposite cost profiles:

### 3.1 Options compared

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

### 3.2 Bandwidth / CPU-GPU implications (do the maths first)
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

### 3.3 Vertical / dual-format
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

### 3.4 Platform TOS / exclusivity ⚠️⚠️ (rules change — re-check before relying on this)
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

## 4. Virtual Camera, NDI/Teleport, WebSocket

### 4.1 Virtual Camera output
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

### 4.2 NDI (DistroAV) & Teleport — multi-PC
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

### 4.3 OBS WebSocket API / remote control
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

## 5. Audio

### 5.1 Mixer, levels, monitoring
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

### 5.2 Filters (per source, run top → bottom; order matters)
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

### 5.3 Ducking (sidechain compression)
- Put a **Compressor on the background source** (music/game/desktop — *not* the mic) and set its
  **Sidechain/Ducking Source = your microphone**. Music dips while you speak, returns after.
- OBS KB starting point: **Ratio 32:1, Threshold −36 dB, Attack 100 ms, Release 600 ms,
  Output Gain 0 dB**. Threshold controls depth; attack/release control dip/recovery speed.
  Requires music/game and mic as **separate sources**; a muted mic sends silence to the sidechain
  (ducking stops). Don't duck when the music *is* the programme (concert/choir).
Source (official): https://obsproject.com/kb/compressor-filter .

### 5.4 Multi-track recording & Twitch VOD track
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

### 5.5 Sync offset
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

## 6. Plugins relevant to PNGtuber / VTuber workflows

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

## 7. How PNGtuber apps integrate with OBS

Context from Cat's earlier research: **MOZ-3 Anime Studio** (pitch-triggered PNGtuber, Windows),
**Discord Reactive Images by FugiTech** (voice-state, browser source), **PRISM Live** (mobile PNGtuber).

### 7.1 Window/Game capture + chroma key (MOZ-3 and most desktop apps)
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

### 7.2 Transparent browser-source avatars
- Web PNGtuber tools give you a URL; add as **Browser Source** — background is already transparent,
  no capture, no keying, resolution-independent positioning. Some read the mic via OBS WebSocket
  (§4.3) instead of Discord voice state. Keep the URL private; untick "Shutdown source when not
  visible" if the avatar must stay warm across scenes.

### 7.3 Discord Reactive Images (FugiTech)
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

### 7.4 PRISM Live (mobile) → PC/OBS route, briefly
- PRISM Live's PNGtuber/avatar features live in the mobile app (there is also PRISM Live Studio
  for PC, a separate OBS-based broadcaster ⚠️ — don't confuse the two). To get a mobile PRISM
  avatar into OBS on PC: mirror/capture the phone (capture card via HDMI adapter, or a mirroring
  app/window capture), then crop + chroma-key if the app presents a solid background, or capture
  the full phone frame as a deliberate "phone cam" element. Expect extra latency, phone UI/notch
  cropping work, and no true transparency — it is a capture workaround, not an integration.
  If the goal is streaming *from* the phone, PRISM multistreams natively and OBS isn't needed.

### 7.5 Choosing a route (summary)
| Route | Trigger | Transparency | Needs | Best for |
|---|---|---|---|---|
| Desktop app + Game Capture/Spout2 | Mic level/pitch in app | True alpha | App running, window managed | MOZ-3 / veadotube on stream |
| Desktop app + Window Capture + Chroma Key | Mic level/pitch in app | Keyed | Solid bg colour not in art | Apps without alpha/Spout |
| Browser Source (FugiTech Reactive) | Discord voice state | True alpha | Discord voice channel + URL | Discord calls + stream overlay |
| Browser Source (web PNGtuber) | Mic via WebSocket/browser | True alpha | URL (+ WebSocket on) | Zero-install avatar |
| In-OBS (Image Reaction / Move audio filter) | OBS mic level | True alpha (PNGs) | Plugin | No external app, full OBS control |
| OBS Virtual Camera → Discord | (output side) | n/a | Virtual camera started first | Showing any of the above in Discord |

---

## 8. Troubleshooting: Stats window & audio desync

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

## 9. Tutorial inventory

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

### Outdated / caution flags per tutorial ⚠️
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

### Key web sources (official first)
- YouTube live encoder settings (official): https://support.google.com/youtube/answer/2853702?hl=en-GB
- OBS KB — Compressor/ducking: https://obsproject.com/kb/compressor-filter
- OBS KB — Formats: https://obsproject.com/kb/audio-video-formats-guide · Hybrid MP4: https://obsproject.com/kb/hybrid-mp4
- OBS forums — Stats/dropped frames: https://OBSProject.com/forum/threads/what-does-exact-meaning-of-dropped-frames-and-how-it-is-calculated.184013/ · https://obsproject.com/forum/resources/status-indicators-and-what-they-mean.957/
- Restream multistream comparison (vendor): https://restream.io/learn/obs-studio/how-to-multistream-with-obs/
- Twitch simulcasting rules summaries: https://restream.io/blog/twitch-multistreaming-rules-explained/ · https://streamhouse.co/blog/twitch-simulcasting-rules-multistream
- TikTok key access: https://streamer.guide/guides/how-to-go-live-on-tiktok · https://getmucast.com/guides/tiktok-stream-key/
- Encoder/bitrate syntheses checked Dec 2026: https://www.ghacks.net/obs-studio-settings/ · https://castr.com/blog/twitch-recommended-bitrate/ · https://streamer.guide/guides/bitrate-encoder-settings-cheat-sheet
