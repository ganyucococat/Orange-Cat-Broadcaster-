# MediaProjection crash research (2026-12-15, for 0.07)

Cat 0.06 test: capture works, no crash on permission, Preview screenshot works.
Crashes: (1) End recording from bubble Settings, (2) Record target change.

## Sources
- Android Developers, Media projection: consent per session; a session is a
  single createVirtualDisplay() call; token single-use; Android 14+
  SecurityException if consent Intent passed to getMediaProjection() more
  than once or createVirtualDisplay() called more than once on same
  instance; register onStop callback, release virtual display/surface when
  stopped; stopped session cannot create new virtual display.
  https://developer.android.com/media/grow/media-projection
- Android Developers, Android 14 behaviour changes: same single-use rules;
  callback required or createVirtualDisplay throws IllegalStateException;
  resize/setSurface for config changes instead of second createVirtualDisplay.
  https://developer.android.com/about/versions/14/behavior-changes-14?authuser=4
- Android Developers, FGS background-start restrictions: microphone/camera/
  location are while-in-use; creating a microphone FGS while app in
  background throws SecurityException on Android 14+ even with permission
  granted; must start while visible activity.
  https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- Android Developers, Troubleshoot FGS: startForegroundService() service has
  a few seconds to call startForeground() or
  ForegroundServiceDidNotStartInTimeException crash.
  https://developer.android.com/develop/background-work/services/fgs/troubleshooting
- GitHub issue (react-native-notify-kit #44): defensive startForeground()
  on STOP path while backgrounded, reusing manifest types incl. microphone,
  crashes SecurityException on Android 14+; fix: don't re-assert
  while-in-use types on stop path / use safer type.
  https://github.com/marcocrupi/react-native-notify-kit/issues/44
- GitHub PR screentinker #27: mediaProjection FGS type cannot be asserted
  without consent token; start mediaProjection service only after consent,
  enter foreground with that type before getMediaProjection(); register
  callback before createVirtualDisplay().
  https://github.com/screentinker/screentinker/pull/27
- GitHub commit vezir-android: callback before createVirtualDisplay on
  API 34+, unregister on teardown, onStop graceful finalise.
  https://github.com/pretyflaco/vezir-android/commit/5cf4957c1de33c1a8970c9ff02f8ade92ec9da50
- Teardown order guidance: stopping state/atomic flag, disable frame
  listener, release VirtualDisplay before ImageReader/Surface, close
  Images, generation token so old session callbacks don't touch new
  resources, unregister callback then projection.stop(), idempotent.
  https://pcnmobile.com/how-to-fix-bufferqueue-abandoned-errors-with-android-mediaprojection/
  https://github.com/ichintansoni/skills-master/blob/HEAD/skills/android/code/media-camera-ml/media-projection/SKILL.md
- Android Developers, capture audio playback: token loss stops virtual
  displays/audio streams; register callback and stop recording on onStop,
  else silence/black. AudioPlaybackCapture needs RECORD_AUDIO + consent.
  https://developer.android.com/media/platform/av-capture
- GitHub issue WiFiAudioStreaming #2: AudioRecord.stop() on uninitialised
  AudioRecord IllegalStateException crash; check state before stop/start.
  https://github.com/marcomorosi06/wifiaudiostreaming-android/issues/2
- AndroidX Media issue #1781: muxer APIs single-threaded model; feeding
  audio+video from different threads needs synchronised wrapper.
  https://github.com/androidx/media/issues/1781

## Mapping to 0.06 code
1. End recording: hideBubbleService()/cleanupCapture() call
   startForegroundService() from background; BubbleService then re-asserts
   startForeground() with microphone (no projection) or
   mediaProjection|microphone types on the STOP/HIDE path. Per docs +
   issue #44 that throws SecurityException from background; our catch
   swallows it, so the startForegroundService() obligation may never be
   satisfied -> DidNotStartInTime crash. Also saveRecordingFile() copies
   the MP4 (Cat's file was ~370 MB) on the UI thread -> ANR, and
   showStreamMode() rebuilds canvas + opens mouth mic while encoder/
   recorder mic still stopping (concurrent layer/player access).
2. Record target: service re-asserts mediaProjection|microphone from
   background before getMediaProjection(); stopCaptureInternal() stops old
   projection, whose async onStop callback then nulls Engine.projection —
   possibly the NEW projection (no identity/generation check). Recorder
   capture/web AudioPlaybackCapture threads keep the OLD stopped
   projection. onCaptureReady() rebuilds canvas while recording.
3. Recorder.stop()/stopRecordingFile() not idempotent; encoder threads can
   throw IllegalStateException after codec release; muxer stop races
   drain writes (muxerLock held for writes but stop sequence vs EOS drain
   unordered); AudioRecord.stop() on uninitialised records.

## Fix applied in 0.07
- Never re-assert FGS types on hide/stop/retarget when service already
  foreground; update notification only. Use startService() (not
  startForegroundService) when BubbleService already running, so no new
  5-second obligation from background. Assert microphone type only when
  first going foreground while activity visible; mediaProjection type
  only after consent, before getMediaProjection().
- Projection identity/generation checks: onStop only clears state if it is
  still the current projection; clear Engine fields before stop();
  unregister callback; teardown order listener off -> VirtualDisplay
  release -> ImageReader close -> unregister -> projection.stop();
  idempotent, Throwable-guarded.
- Recorder.updateProjection(): restart playback-capture threads on new
  projection after retarget; capture loops exit on generation change.
- End sequence serialised on background thread: stop file muxer -> stop
  encoder (idempotent, joins) -> save/copy file off UI thread -> hide
  bubble -> bring activity front. No canvas rebuild / mouth mic until
  encoder fully stopped. Double-End guarded.
- Layer list snapshots for recorder draw/level/web-capture iteration.
- Recorder loops/drain/stop Throwable-guarded; AudioRecord state checks.
