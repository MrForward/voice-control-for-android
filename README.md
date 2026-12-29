# Voice Control for Android

Control your phone with voice commands or text. Open apps, set timers, search the web and turn a group selfie into a shareable draft. Save an effect and caption once, then reuse them on a new photo.

**Android 9+ · No API key · No account · No Accessibility Service · Apache 2.0**

## Try a command

Tap **Speak**, check the transcript and tap **Run**. You can also type a command and press Enter.

| Say or type | What happens |
| --- | --- |
| Open Spotify | Launches an installed app by its exact launcher label |
| Set a timer for five minutes | Hands the duration to your clock app |
| Search for local events | Sends your query to Android’s search handler |
| Take a selfie | Opens the camera. Switch lenses if needed and press the shutter |
| Give everyone moustaches | Draws an effect on detected faces locally |
| Actually, make it sunglasses | Applies the new effect to the original image |
| Draft a post about DevFest | Fills an editable caption from a template |
| Post it on LinkedIn | Opens review. You choose the destination and finish posting |

## Make a reusable photo routine

1. Choose a bright, front-facing photo and tap **Glasses**.
2. Write a caption such as `Best moment at {event}!` and tap **Save routine**. Name it **Meetup**.
3. Type **Run Meetup**, enter the next event name and choose a new photo.
4. Check the preview and tap **Review draft**. Use **Copy text** if your destination ignores shared captions.

A routine stores the effect and caption, never the previous image or approval. Tap a saved routine to delete it.

## Boundaries

This is an early English command assistant. It uses deterministic rules, one command at a time. It cannot navigate arbitrary apps, tag accounts, listen continuously or publish automatically. Stop discards pending in-app work. It cannot recall a handoff to another app. Android’s face detector can miss people or misplace effects. Use Original to undo.

## Privacy

The app declares no internet, microphone, camera or broad storage permission. Android’s speech provider can process audio online even when offline recognition is preferred. Use typing to skip that provider. Camera, web search and share targets follow their own privacy policies.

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
javac -d build/tests app/src/main/java/dev/voiceflow/local/Command.java tests/CommandTest.java
java -ea -cp build/tests dev.voiceflow.local.CommandTest
```

## Contribute

Found a phrase the assistant missed? [Open an issue](https://github.com/MrForward/voice-control-for-android/issues/new) with the phrase, expected action, actual result and Android version. Leave out private photos and personal data. For a pull request, add a matching command test and a negative example. We especially welcome device compatibility reports and multilingual command sets.

Inspired by the [Dandroid demo](https://x.com/NandySomdipto/status/2134939482931769781). Independent implementation under [Apache 2.0](LICENSE).
