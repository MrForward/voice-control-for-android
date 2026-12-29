package dev.voiceflow.local;

import java.util.Locale;

public final class ScreenCommandTest {
    private static int count;

    private static void expect(String input, String action, String value) {
        ScreenCommand result = ScreenCommand.parse(input);
        if (!action.equals(result.action) || !value.equals(result.value))
            throw new AssertionError(input + " produced [" + result.action + ", " + result.value + "]");
        count++;
    }

    private static void normalized(String input, String expected) {
        if (!expected.equals(ScreenCommand.normalize(input)))
            throw new AssertionError("Unexpected normalization of " + input);
        count++;
    }

    public static void main(String[] args) {
        expect("scroll down", "down", "");
        expect("  SCROLL    UP! ", "up", "");
        expect("Please go back.", "back", "");
        expect("Show controls", "list", "");
        expect("what can I tap?", "list", "");
        expect("STOP!", "stop", "");
        expect("find Wi-Fi", "find", "Wi-Fi");
        expect("Please show me Battery Saver", "find", "Battery Saver");
        expect("FIND  Google   Maps", "find", "Google Maps");
        expect("find Next", "find", "Next");
        expect("show me Stop", "find", "Stop");
        expect("find Android 15", "find", "Android 15");
        expect("find सेटिंग्स", "find", "सेटिंग्स");

        for (String raw : new String[] {
                null, "", " ", "down", "back", "go", "show", "find", "show me", "show me  ",
                "tap Send", "click Save", "open Settings", "don't go back", "do not scroll down",
                "scroll up and down", "go back then stop", "stop and scroll down",
                "find Save and tap it", "find Save, tap it", "find Save; scroll up",
                "show me Maps then open it", "find Save or Cancel", "find Save. Go back",
                "find Save\nstop", "find Save & tap", "find not Settings", "find don’t open",
                "find Settings scroll down", "find Settings show me Wi-Fi", "find " + "a".repeat(257)
        }) expect(raw, "unknown", "");

        normalized(null, "");
        normalized("  \t\n", "");
        normalized("  Battery\nSaver\u00a0 ", "battery saver");
        normalized("Wi-Fi!", "wi-fi!");
        normalized("Café", "café");
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            normalized("INBOX", "inbox");
            expect("FIND Inbox", "find", "Inbox");
        } finally {
            Locale.setDefault(original);
        }
        System.out.println(count + " screen command checks passed.");
    }
}
