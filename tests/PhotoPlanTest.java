package dev.voiceflow.local;

import java.util.Objects;

public final class PhotoPlanTest {
    private static int count;

    private static void expect(String input, String source, String effect, String event, boolean review) {
        PhotoPlan plan = PhotoPlan.parse(input);
        if (plan == null || !source.equals(plan.source) || !effect.equals(plan.effect)
                || !Objects.equals(event, plan.event) || review != plan.review) {
            throw new AssertionError("Unexpected plan for " + input);
        }
        count++;
    }

    public static void main(String[] args) {
        expect("take a selfie and add sunglasses then draft a post about DevFest and review",
                "selfie", "glasses", "DevFest", true);
        expect("take a selfie then grayscale then draft a post about devfest and review",
                "selfie", "mono", "devfest", true);
        expect("choose a photo and add glasses", "pick", "glasses", null, false);
        expect("draft a post about devfest and review", "current", "keep", "devfest", true);
        expect("add glasses then review", "current", "glasses", null, true);
        expect("add glasses then draft", "current", "glasses", "", false);
        expect("undo and review draft", "current", "none", null, true);
        expect("choose an image then review", "pick", "keep", null, true);
        expect("make it black and white and review", "current", "mono", null, true);
        expect("pick a photo and make it black and white", "pick", "mono", null, false);
        expect("make it monochrome and then draft a caption about Monday",
                "current", "mono", "Monday", false);
        expect("draft about Black and White and review", "current", "keep", "Black and White", true);
        expect("Open camera and take a selfie, then add moustaches and post it on LinkedIn.",
                "selfie", "moustache", null, true);
        expect("  PLEASE  take a selfie AND THEN draft a caption for Project X! ",
                "selfie", "keep", "Project X", false);
        expect("pick a photo, then add glasses, and then review it", "pick", "glasses", null, true);

        for (String input : new String[] {
                null, "", "take a selfie", "make it black and white", "open camera and take a selfie",
                "open Spotify and add glasses", "timer 30s and share", "take a selfie and run Picnic",
                "take a selfie then save as Friends", "choose a photo then stop", "selfie and then",
                "selfie and and review", "take a selfie and ignore the rest", "review and add glasses",
                "selfie then choose an image", "add glasses and add glasses", "draft and draft",
                "draft and add sunglasses", "pick a photo and review and share", "review then draft",
                "selfie and glasses then draft and review then stop", "don't take a selfie and review",
                "take a selfie and don’t add glasses", "take a selfie then never share",
                "take a selfie and draft about DevFest and tag Ada", "add glasses or review",
                "draft about music and art and review", "take a selfie then search for food",
                "take a selfie and add glasses but don't share", "take a selfie and draft about " + "A".repeat(300)
        }) {
            if (PhotoPlan.parse(input) != null) throw new AssertionError("Accepted " + input);
            count++;
        }
        System.out.println(count + " photo plan checks passed.");
    }
}
