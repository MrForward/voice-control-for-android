package dev.voiceflow.local;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A single English request, parsed locally. Values are data, never another command.
 * The caller must still ask the user to review a share, including "post" requests.
 */
public final class Command {
    public final String action;
    public final String value;

    private Command(String action, String value) {
        this.action = action;
        this.value = value;
    }

    private static final Command UNKNOWN = new Command("unknown", "");
    private static final Pattern UNSAFE = Pattern.compile(
            "\\b(?:no|not|never|don't|dont|do not|cannot|can't|won't|wouldn't|"
            + "shouldn't|couldn't|without|except|unless|if|then|afterwards|next|also)\\b"
            + "|[;!?&]|\\b(?:and|or|but|before|after|while|to) (?:please )?"
            + "(?:take|add|pick|use|switch|remove|choose|set|give|put|change|save|run|"
            + "draft|write|create|make|start|post|share|send|publish|tag|open|launch|"
            + "search|find|look|google|stop|cancel|delete|call|message|text|upload|play)\\b");
    private static final Pattern TIMER = Pattern.compile(
            "(?:(?:set|start) (?:me )?(?:an? )?)?(?:timer (?:for )?)?"
            + "([0-9]{1,5}|a|an|one|two|three|four|five|six|seven|eight|nine|ten|"
            + "eleven|twelve|fifteen|twenty|thirty|forty-five|sixty)[ -]?"
            + "(h|hrs?|hours?|m|mins?|minutes?|s|secs?|seconds?)(?: timer)?");
    private static final String[] NUMBERS = {
            "", "one", "two", "three", "four", "five", "six", "seven", "eight",
            "nine", "ten", "eleven", "twelve"
    };

    public static Command parse(String raw) {
        if (raw == null || raw.length() > 300) return UNKNOWN;
        String text = raw.replace('’', '\'').replace('‘', '\'').trim()
                .replaceAll("\\s+", " ")
                .replaceFirst("[.!?]+$", "")
                .replaceFirst("(?i)^(?:actually|instead|okay|ok|hey|please)[, ]+", "")
                .replaceFirst("(?i)^(?:(?:can|could|would) you )?(?:please )?", "")
                .replaceFirst("(?i),? (?:instead|please)$", "").trim();
        if (text.isEmpty()) return UNKNOWN;
        String s = text.toLowerCase(Locale.ROOT);
        if (s.matches("stop(?: now| that| everything)?|cancel(?: that)?|wait|never ?mind|abort"))
            return new Command("stop", "");

        // Two ways to ask for exactly one capture. Avoid a general multi-command parser.
        if (s.matches("open (?:the )?camera(?:,? and|,)? take (?:a )?selfie"))
            return new Command("selfie", "");
        if (UNSAFE.matcher(s).find() || s.contains(",") || s.contains(". ")) return UNKNOWN;

        if (s.matches("(?:(?:take|snap|capture) )?(?:(?:a|my|our) )?(?:group )?selfie"
                + "(?: with everyone(?: here)?)?|(?:open )?(?:the )?(?:front )?camera"))
            return new Command("selfie", "");
        if (s.matches("(?:(?:pick|choose|select|load|import|use|open) )?"
                + "(?:(?:a|an|the|my|another|existing) )?(?:photo|image|picture)"
                + "(?: from (?:my |the )?(?:gallery|photos|library))?|(?:open )?gallery"))
            return new Command("pick", "");

        if (s.matches("(?:(?:make it|apply|add|switch to) )?(?:gr[ae]yscale|monochrome|black and white)"))
            return new Command("effect", "mono");

        String effect = "(?:sun ?glasses|glasses|mo?ustaches?)";
        if (s.matches("(?:remove|clear|undo|reset)(?: (?:the |all )?(?:effects?|edits?|"
                + effect + "|that))?|(?:show |restore |go back to )?(?:the )?original(?: photo)?"))
            return new Command("effect", "none");
        String people = "(?:everyone|everybody|all of us|us(?: all)?|them(?: all)?|"
                + "all faces|our faces|their faces|each face|me|my face)";
        if (s.matches("(?:(?:add|apply|put|draw|use|try|switch to|change to|change it to|"
                + "make it|replace (?:them|it) with|give " + people + "|make " + people + " wear) )?"
                + "(?:a |some |a pair of )?" + effect + "(?: (?:on|to|for) " + people + ")?"))
            return new Command("effect", s.contains("glasses") ? "glasses" : "moustache");

        if (s.matches("make|create|write|prepare")) return UNKNOWN;
        Matcher draft = Pattern.compile("(?i)(?:draft|write|create|prepare|make)"
                + "(?: (?:a |my |the )?(?:funny )?(?:linkedin )?(?:caption|post|draft))?"
                + "(?: (?:about|for|on) (?:the )?(.+))?").matcher(text);
        if (draft.matches()) return new Command("draft", draft.group(1) == null ? "" : draft.group(1));
        if (s.matches("(?:share|post|publish|send|review)(?: (?:it|this|that|"
                + "(?:the |my |this )?(?:photo|image|draft|post)))?"
                + "(?: (?:on|to|via) (?:my )?linked ?in)?(?: (?:right )?now)?"))
            return new Command("share", "");

        Matcher timer = TIMER.matcher(s);
        if (timer.matches() && (s.contains("timer") || s.startsWith("set ") || s.startsWith("start "))) {
            int seconds = number(timer.group(1));
            char unit = timer.group(2).charAt(0);
            seconds *= unit == 'h' ? 3600 : unit == 'm' ? 60 : 1;
            if (seconds > 0 && seconds <= 86400) return new Command("timer", String.valueOf(seconds));
            return UNKNOWN;
        }
        Matcher named = Pattern.compile("(?i)(save(?: (?:this|that|it|this whole process|"
                + "this routine|this workflow|routine))? as|save routine|save|run(?: my)?(?: routine)?|"
                + "open(?: app)?|launch(?: app)?|search(?: for)?|look up|google) (.+)").matcher(text);
        if (!named.matches()) return UNKNOWN;
        String verb = named.group(1).toLowerCase(Locale.ROOT);
        String value = named.group(2);
        if (verb.startsWith("search") || verb.equals("look up") || verb.equals("google"))
            return value.equalsIgnoreCase("for") ? UNKNOWN : new Command("search", value);
        if (value.length() > 64 || value.matches("(?i)routine|as|app|this|that|it|this as|that as|it as|routine as|my")
                || value.matches("(?i).*\\b(?:and|or|but)\\b.*")) return UNKNOWN;
        if (verb.startsWith("save")) return new Command("save", value);
        if (verb.startsWith("run")) return new Command("run", value);
        return new Command("open", value);
    }

    private static int number(String word) {
        if (Character.isDigit(word.charAt(0))) return Integer.parseInt(word);
        if (word.equals("a") || word.equals("an")) return 1;
        for (int i = 1; i < NUMBERS.length; i++) if (word.equals(NUMBERS[i])) return i;
        switch (word) {
            case "fifteen": return 15;
            case "twenty": return 20;
            case "thirty": return 30;
            case "forty-five": return 45;
            case "sixty": return 60;
            default: return 0;
        }
    }
}
