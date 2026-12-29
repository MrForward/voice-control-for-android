package dev.voiceflow.local;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One screen navigation request. A label is a lookup key, never another command. */
public final class ScreenCommand {
    public final String action;
    public final String value;

    private ScreenCommand(String action, String value) {
        this.action = action;
        this.value = value;
    }

    private static final ScreenCommand UNKNOWN = new ScreenCommand("unknown", "");
    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern FIND = Pattern.compile("(?i)(?:find|show me) (.+)");
    private static final Pattern AMBIGUOUS = Pattern.compile(
            "[,;!?&|]|\\. |\\b(?:and|or|but|then|also|after|before|afterwards|while|unless|if|"
            + "no|not|never|without|except|don't|dont|cannot|can't|won't|shouldn't|wouldn't|couldn't|"
            + "scroll (?:up|down)|go back|show controls|show me|what can i tap|find )\\b");

    /** Compare nonempty labels by equality after folding case and layout whitespace only. */
    public static String normalize(String label) {
        return label == null ? "" : SPACES.matcher(label).replaceAll(" ").trim().toLowerCase(Locale.ROOT);
    }

    public static ScreenCommand parse(String raw) {
        if (raw == null || raw.length() > 256 || raw.contains("\n") || raw.contains("\r")) return UNKNOWN;
        String text = SPACES.matcher(raw).replaceAll(" ").trim()
                .replaceFirst("(?i)^please ", "").replaceFirst("[.?!]$", "").trim();
        switch (normalize(text)) {
            case "scroll down": return new ScreenCommand("down", "");
            case "scroll up": return new ScreenCommand("up", "");
            case "go back": return new ScreenCommand("back", "");
            case "show controls":
            case "what can i tap": return new ScreenCommand("list", "");
            case "stop": return new ScreenCommand("stop", "");
            default:
                Matcher match = FIND.matcher(text);
                if (!match.matches()) return UNKNOWN;
                String label = match.group(1);
                if (AMBIGUOUS.matcher(normalize(label).replace('’', '\'')).find()) return UNKNOWN;
                return new ScreenCommand("find", label);
        }
    }
}
