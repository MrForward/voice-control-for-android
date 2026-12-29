package dev.fixture.camera;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Launch explicitly on the emulator to exercise another app's visible controls. */
public final class Page extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state == null) {
            getSharedPreferences("fixture", MODE_PRIVATE).edit()
                    .putBoolean("scrollOnce", true).apply();
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setFocusableInTouchMode(true);
        int inset = Math.round(24 * getResources().getDisplayMetrics().density);
        top.setPadding(inset, inset * 3, inset, 0);
        // Place the last label just below the fold, even on taller screens.
        page.addView(top, -1, getResources().getDisplayMetrics().heightPixels + inset);
        TextView title = new TextView(this);
        title.setTextSize(28);
        title.setText("Orchard");
        top.addView(title);
        Button berry = new Button(this);
        berry.setAllCaps(false);
        berry.setText("Blueberry");
        berry.setOnClickListener(v -> berry.setText("Berry selected"));
        top.addView(berry);
        EditText password = new EditText(this);
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setText("DecoyPineapple");
        password.setImportantForAutofill(EditText.IMPORTANT_FOR_AUTOFILL_NO);
        top.addView(password);
        top.requestFocus();

        TextView bottom = new TextView(this);
        bottom.setText("Meadow");
        bottom.setTextSize(28);
        bottom.setGravity(Gravity.CENTER);
        page.addView(bottom, -1, inset * 6);
        setContentView(scroll);
    }
}
