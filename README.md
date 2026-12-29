# Voice Control for Android

![Give everyone sunglasses. A voice command to edit a group photo.](docs/voice-control.svg)

**[Download the Android APK](https://github.com/MrForward/voice-control-for-android/releases/download/v0.4.0/Voice-Control-for-Android-0.4.0.apk)** · [Release notes and checksum](https://github.com/MrForward/voice-control-for-android/releases/tag/v0.4.0) · [Build it yourself](#build-from-source)

An open-source Android voice assistant. Find a button on the screen, scroll a page by voice or turn a group selfie into a shareable draft. Use the floating controls in another app or keep Accessibility off and use shortcuts from the home screen.

**Android 9+ · Optional AI provider · No app account · Optional screen controls · Apache 2.0**

## Bring your own AI

Ask a model to interpret a request, suggest a caption or answer a question. **Run** still uses the built-in command parser without asking a model. **Ask AI** works from the home screen and the floating screen panel.

1. Tap **Ask AI**. Select a preset or enter your own trusted HTTPS base URL. Enter an exact model ID available to your provider account. A consumer chat subscription alone does not supply an API key.
2. Enter a provider API key or short-lived gateway token. Leave it blank only if your own endpoint accepts unauthenticated requests. Tap **Continue**.
3. Check the destination and text. Tap **Send** to make one request. Provider usage charges and retention policies apply.
4. Review the suggestion. **Load command** puts it into the editable command box. Tap **Run** to carry it out. **Use caption** only changes the draft. Answers are read-only.

| Provider | Chat Completions base URL |
| --- | --- |
| [OpenAI](https://developers.openai.com/api/reference/resources/chat) | `https://api.openai.com/v1` |
| [Gemini](https://ai.google.dev/gemini-api/docs/openai) | `https://generativelanguage.googleapis.com/v1beta/openai` |
| Custom gateway or [Ollama](https://docs.ollama.com/api/openai-compatibility) behind trusted TLS | Your HTTPS endpoint, usually ending in `/v1` |

Use a provider that accepts OpenAI-style non-streaming Chat Completions, system and user messages, and a Bearer token when authentication is required. The app appends `/chat/completions` to the base. Native Anthropic Messages, plain HTTP endpoints and providers requiring special headers need a compatible gateway. On a phone, localhost means the phone itself.

Try “Give me five minutes to steep this tea” on the home screen, or “Move further down the page” in screen controls. Only supported local actions can be loaded. The model gets no screen labels or images, so include any necessary context in your message. It cannot browse apps, see prior prompts or verify a completed action.

**Key safety** — Use a trusted gateway or a limited token with a spending cap. Never use a shared production secret. Enter keys only in the masked field, never in the URL, prompt, source code or GitHub issues. Check the destination before sending. Settings stay in memory for a 15-minute session shared by both panels. **Ask AI → Disconnect** drops the session. **End session** on the floating panel stops screen controls separately.

## Use voice controls inside another app

Tap **Screen controls** on the home screen. Read the access disclosure. If you want this feature, enable **Voice Control screen controls** in Android Accessibility settings. Return to the app, open **Screen controls** again and tap **Start session**. If your phone restricts sideloaded services, the other features work with the service off.

Switch to another app and tap the floating **Voice** button. Long-press it to switch sides. Use the navigation buttons or speak or type a command, then tap **Run**.

| Screen command | What to expect |
| --- | --- |
| “What can I tap?” | See up to eight visible button labels. |
| “Find Blueberry” | Outlines a unique exact match for about two seconds. You tap the actual button. |
| “Scroll down” or “Scroll up” | Requests one scroll when the screen has a single visible scrollable region. |
| “Go back” | Requests Android Back once. |
| “Stop” | Ends the session and removes the floating button. |

**Dismiss** closes the panel. **End session** removes the floating control. Sessions last up to ten minutes. To revoke access, disable the service in Android settings.

The panel reads the accessibility tree when you open it and rechecks the app and window before acting. Some apps expose few labels. The panel skips this app and common Android settings, permission controller and system UI packages. Device-specific screens may differ. If a label is missing or ambiguous, use the app directly. This feature neither sees video nor operates arbitrary apps autonomously.

## One request, four steps

> Take a selfie then grayscale then draft a post about DevFest and review.

Confirm the words, press the shutter and check the black-and-white photo and caption together. Choose **Cancel** to keep editing or **Choose app** to open Android sharing. The command never posts on its own.

On v0.3.0 already? Install the new signed APK over the old version to keep your routines.

## Try a command

Install the signed APK on a phone running Android 9 or newer. Tap **Speak**, check the transcript and tap **Run**. Or type a command and tap **Run**. Try `Draft a post about DevFest` first. It works without a photo or a speech provider.

| Say or type | What happens |
| --- | --- |
| Open Spotify | Launches an installed app by its exact launcher label |
| Set a timer for five minutes | Hands the duration to your clock app |
| Search for local events | Sends your query to Android’s search handler |
| Take a selfie | Opens the camera. Switch lenses if needed and press the shutter |
| Choose a photo and make it black and white | Opens the picker and edits the selected image locally |
| Add glasses then review | Opens review after applying the effect to your current photo |
| Give everyone moustaches | Draws an effect on detected faces locally |
| Actually, make it sunglasses | Applies the new effect to the original image |
| Draft a post about DevFest | Fills an editable caption from a template |
| Post it on LinkedIn | Opens review. You choose the destination and finish posting |

<p align="center">
  <img src="docs/home.png" width="29%" alt="Home screen with speech and typing controls">
  <img src="docs/draft.png" width="29%" alt="Draft a post about devfest fills the caption">
  <img src="docs/review.png" width="29%" alt="Review with Copy text, Cancel and Choose app">
</p>

## Make a reusable photo routine

1. Choose a bright, front-facing photo and tap **Glasses**.
2. Write a caption such as `Best moment at {event}!` and tap **Save routine**. Name it **Meetup**.
3. Type **Run Meetup**, enter the next event name and choose a new photo.
4. Check the preview and tap **Review draft**. Use **Copy text** if your destination ignores shared captions.

A routine stores the effect and caption, never the previous image or approval. Tap a saved routine to replay or delete it. **Use caption only** restores the saved text and clears the current photo.

## Can I control my phone entirely by voice?

You still tap to start speech recognition, confirm the transcript and finish actions in other apps. The photo routine saves repeated editing steps. Photo runs start with a new picture. A text-only routine can skip the camera entirely.


The local English parser supports up to four photo steps in order — source, effect, caption and review. Join them with “and” or “then”. You can omit a step. Use separate commands for launches, web searches and timers. The assistant cannot tag accounts, listen continuously or publish automatically. Stop discards pending in-app work. It cannot recall a handoff to another app. Android’s face detector can miss people or misplace effects. Use Original to undo.

## Privacy

Screen controls are off by default. Android Accessibility grants broad access to window contents. The service skips nodes marked as passwords or editable and does not log or upload screen labels. Other apps can still expose sensitive text in ordinary labels. Use the feature only on screens you are comfortable inspecting. The panel blocks screenshots and the service does not capture screen images. Ending a session does not revoke Android's permission.

Internet access is used for optional AI. When you press Send, the configured provider receives your edited prompt, built-in instructions, model ID and authorization header if configured. The app does not automatically send photos, screen labels, saved routines or message history. Cancelling cannot recall data already sent. The app requests no microphone, camera or broad storage permissions. Android’s speech provider can process audio online even when offline recognition is preferred. Use typing to skip that provider. Camera, web search and share targets follow their own privacy policies.

Drafts live in memory. Saved routines use private app preferences. Camera captures and shared JPEGs use private cache files, cleaned up on launch after 24 hours. Clearing the preview does not erase cache files. Clear app storage to remove routines and cache immediately. Copies made by other apps remain with those apps.

## Build from source

Use JDK 17 and Android SDK 35 with Build Tools 35.0.0. Set ANDROID_HOME or configure local.properties in Android Studio.

```sh
git clone https://github.com/MrForward/voice-control-for-android.git
cd voice-control-for-android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Run the parser checks with just a JDK.

```sh
bash tests/check.sh
```

## How we test releases

[Android 15 AI integration](https://github.com/MrForward/voice-control-for-android/actions/runs/52609776565) and [Android 10 signed upgrade](https://github.com/MrForward/voice-control-for-android/actions/runs/52609911670) passed for v0.4.0.

The [AI integration test](tests/ai) uses an isolated HTTPS stub with synthetic credentials and fixed responses. Its temporary localhost certificate is trusted only in an opt-in debug build. Regular debug and signed release builds use Android’s normal trust settings. The fixture checks transport and review controls, not live provider billing, model availability or inference quality.

[Android 15 source build](https://github.com/MrForward/voice-control-for-android/actions/runs/52606272221) and [Android 10 signed upgrade](https://github.com/MrForward/voice-control-for-android/actions/runs/52607017653) passed for v0.4.0. Both emulator runs exercised navigation in a separate test app. Speech and camera inputs were simulated. Physical device behavior remains unverified.

[See the earlier 0.2.0 test results and screenshots](docs/verification/README.md).

The [screen test](tests/camera/Navigation.java) uses a separate Android app and a fixed speech result. It checks visible controls, scrolling, dismissal and manual interaction.

The [Android workflow](.github/workflows/android.yml) builds the source and checks draft creation, review, cancellation and saving on an Android 15 emulator.

The [signed upgrade workflow](.github/workflows/release-test.yml) runs on a disposable Android 10 emulator. It downloads both signed APKs, checks their SHA-256 hashes and installs the update over a saved v0.3.0 routine. A separate [test app](tests/camera) supplies a fixed speech transcript and a four-color camera image. The receiver checks the shared caption, JPEG format, dimensions and grayscale pixels. These test activities are excluded from the production APK. This test covers Android handoffs. Real speech accuracy, physical cameras and third-party posting need device-specific checks.

## Contribute

If you keep a routine on your phone, star the repo and [tell us what to automate next](https://github.com/MrForward/voice-control-for-android/issues/new?template=command.yml).

Found a phrase the assistant missed? [Open an issue](https://github.com/MrForward/voice-control-for-android/issues/new/choose) with the phrase, expected action, actual result and Android version. Leave out private photos and personal data. For a pull request, add a matching command test and a negative example. We especially welcome device compatibility reports and multilingual command sets.

Inspired by the [Dandroid demo](https://x.com/NandySomdipto/status/2134939482931769781). Independent implementation under [Apache 2.0](LICENSE).
