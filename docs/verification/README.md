# Voice Control for Android 0.2.0 verification

The [signed Android 10 test](https://github.com/MrForward/voice-control-for-android/actions/runs/52563736519) used the public APKs for both versions. The [Android 15 test](https://github.com/MrForward/voice-control-for-android/actions/runs/52563722598) built from commit `da60f05`. Both passed.

| Step | What the test checked |
| --- | --- |
| Update | Created a routine in 0.1.0, installed 0.2.0 over it, replayed the old caption without attaching a photo. |
| Capture | Returned a fixed English transcript and a color stripe JPEG from separate Android activities. The app applied grayscale, drafted a caption and opened review. |
| Cancel and replay | Cancelled the handoff, saved the effect and caption, restarted the app and replayed with a fresh camera capture. |
| Share | Selected a test receiver in the Android Sharesheet. It read the granted URI, decoded the 800 × 600 JPEG and verified four descending gray levels and the event name in the text. |
| Delete | Restarted the app, deleted the new routine and checked the deletion confirmation. |

<p>
  <img src="upgrade.png" width="23%" alt="Caption restored from the previous release">
  <img src="review.png" width="23%" alt="Review of test chart and draft">
  <img src="replay.png" width="23%" alt="Replayed grayscale routine">
  <img src="received.png" width="23%" alt="Test app confirms the shared image and text">
</p>

The speech transcript and camera image were simulated. The test exercises inter-app data delivery, not microphone accuracy, camera focus, face detection quality or a live social account. The Android 15 smoke test covers typing, drafting, review, cancellation and saving. For a physical phone, also check camera orientation, face placement and whether your destination preserves shared captions.
