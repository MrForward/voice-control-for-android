package dev.voiceflow.local;

/** No Android SDK, network, or test framework required. */
public final class CommandTest {
    private static int count;

    private static void expect(String input, String action, String value) {
        Command result = Command.parse(input);
        if (!action.equals(result.action) || !value.equals(result.value)) {
            throw new AssertionError(input + " expected [" + action + ", " + value
                    + "] but got [" + result.action + ", " + result.value + "]");
        }
        count++;
    }

    public static void main(String[] args) {
        expect("Open Spotify.", "open", "Spotify");
        expect("Launch Google Maps", "open", "Google Maps");
        expect("  Could  you   please open YouTube Music? ", "open", "YouTube Music");
        expect("open app Phone", "open", "Phone");
        expect("open camera, take a selfie", "selfie", "");
        expect("Open the camera and take a selfie", "selfie", "");
        expect("Take a group selfie with everyone here.", "selfie", "");
        expect("SELFIE", "selfie", "");
        expect("choose an image", "pick", "");
        expect("pick a photo from my gallery", "pick", "");
        expect("open gallery", "pick", "");
        expect("Give everyone moustaches", "effect", "moustache");
        expect("draw a mustache on each face", "effect", "moustache");
        expect("Add glasses", "effect", "glasses");
        expect("Actually, make them all wear sunglasses instead.", "effect", "glasses");
        expect("Actually make it sunglasses!", "effect", "glasses");
        expect("put sunglasses on everyone", "effect", "glasses");
        expect("remove all effects", "effect", "none");
        expect("undo", "effect", "none");
        expect("restore the original photo", "effect", "none");
        expect("draft", "draft", "");
        expect("draft a LinkedIn post", "draft", "");
        expect("Draft a LinkedIn post about the hackathon", "draft", "hackathon");
        expect("Write a funny LinkedIn caption about today’s hackathon", "draft", "today's hackathon");
        expect("make a caption for DevFest 2026", "draft", "DevFest 2026");
        expect("Post it on my LinkedIn", "share", "");
        expect("Okay, so post it right now", "unknown", "");
        expect("post it right now", "share", "");
        expect("Share the photo", "share", "");
        expect("review draft", "share", "");
        expect("Save this whole process as Hackathon Mode", "save", "Hackathon Mode");
        expect("save as Event 1", "save", "Event 1");
        expect("Save that as Work Mode", "save", "Work Mode");
        expect("save routine Friends", "save", "Friends");
        expect("run my routine Hackathon Mode", "run", "Hackathon Mode");
        expect("Run Friends", "run", "Friends");
        expect("Please STOP!", "stop", "");
        expect("never mind", "stop", "");
        expect("cancel that", "stop", "");
        expect("Search for museums in Bengaluru", "search", "museums in Bengaluru");
        expect("look up Kotlin and Android", "search", "Kotlin and Android");
        expect("search Android 15", "search", "Android 15");
        expect("set a timer for 30 seconds", "timer", "30");
        expect("start a five-minute timer", "timer", "300");
        expect("timer 3m", "timer", "180");
        expect("set timer for an hour", "timer", "3600");
        expect("timer for 24 hrs", "timer", "86400");
        expect("timer 1s", "timer", "1");

        for (String unsupported : new String[] {
                null, "", "  ", "?", "what does this do", "dont open Spotify",
                "don't take a selfie", "don’t share", "never post it", "do not cancel",
                "post it if ready", "stop and launch Maps", "Open Spotify then post it",
                "draft about work and tag Localhost", "share and take a selfie",
                "open Spotify, play music", "open Spotify; search for jazz",
                "search for jazz and then open Maps", "open Camera and post to LinkedIn",
                "take a photo and share it", "save as", "save this as", "save routine",
                "run", "run routine", "open", "search for", "timer", "set a timer for 0s",
                "timer 86401 seconds", "timer -1 minutes", "timer for 999999999999 hours",
                "timer 3.5 mins", "timer 12 apples", "1 hour", "send a text to Ada",
                "delete everything", "open " + "x".repeat(65), "search " + "x".repeat(301)
        }) expect(unsupported, "unknown", "");
        System.out.println(count + " parser checks passed.");
    }
}
