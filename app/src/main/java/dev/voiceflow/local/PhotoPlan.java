package dev.voiceflow.local;

import java.util.regex.Pattern;

/**
 * A bounded sequence of photo commands. The last step can open review only.
 * Parsing is all-or-nothing so a rejected step never starts a partial plan.
 */
public final class PhotoPlan {
    public final String source; // "current" keeps the currently selected image
    public final String effect; // "keep" leaves the selected image as-is
    public final String event;  // null skips drafting; "" requests the default caption
    public final boolean review;

    private PhotoPlan(String source, String effect, String event, boolean review) {
        this.source = source;
        this.effect = effect;
        this.event = event;
        this.review = review;
    }

    // Protect the conjunctions inside two existing single-command phrases.
    private static final Pattern CAMERA = Pattern.compile(
            "(?i)\\bopen (?:the )?camera,? and take (?:a )?selfie\\b");
    private static final Pattern JOIN = Pattern.compile(
            "(?i)(?!(?<=black) and white\\b)(?: *, *| +)(?:and then|and|then)\\b *");

    /** Returns null for a single command, unknown action, duplicate or reordered step. */
    public static PhotoPlan parse(String raw) {
        if (raw == null || raw.length() > 300) return null;
        String text = raw.trim().replaceAll("\\s+", " ");
        text = CAMERA.matcher(text).replaceFirst("take a selfie");
        String[] steps = JOIN.split(text, -1);
        if (steps.length < 2 || steps.length > 4) return null;

        String source = "current", effect = "keep", event = null;
        int last = 0;
        for (String step : steps) {
            Command command = Command.parse(step);
            int position;
            switch (command.action) {
                case "selfie":
                case "pick":
                    source = command.action;
                    position = 1;
                    break;
                case "effect":
                    effect = command.value;
                    position = 2;
                    break;
                case "draft":
                    event = command.value;
                    position = 3;
                    break;
                case "share":
                    position = 4;
                    break;
                default:
                    return null;
            }
            if (position <= last) return null;
            last = position;
        }
        return new PhotoPlan(source, effect, event, last == 4);
    }
}
