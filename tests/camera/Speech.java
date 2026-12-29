package dev.fixture.camera;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import java.util.ArrayList;

/** Simulate a successful transcription without accessing a microphone. */
public final class Speech extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ArrayList<String> words = new ArrayList<>();
        SharedPreferences prefs = getSharedPreferences("fixture", MODE_PRIVATE);
        boolean scroll = prefs.getBoolean("scrollOnce", false);
        if (scroll) prefs.edit().remove("scrollOnce").apply();
        words.add(scroll ? "scroll down" :
                "take a selfie then grayscale then draft a post about devfest and review");
        setResult(RESULT_OK, new Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, words));
        finish();
    }
}
