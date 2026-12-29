package dev.fixture.camera;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Check the actual shared bytes and caption without uploading or saving them. */
public final class Verify extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        TextView status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setTextSize(22);
        try {
            status.setText(checkShare());
        } catch (IOException | RuntimeException error) {
            status.setText("Unable to read photo");
        }
        setContentView(status);
    }

    private String checkShare() throws IOException {
        Intent share = getIntent();
        String caption = share.getStringExtra(Intent.EXTRA_TEXT);
        if (caption == null || !caption.toLowerCase(Locale.ROOT).contains("devfest")) {
            return "Missing devfest caption";
        }
        Uri image = share.getParcelableExtra(Intent.EXTRA_STREAM);
        if (image == null || !"content".equals(image.getScheme())
                || !"io.github.mrforward.voicecontrol.files".equals(image.getAuthority())) {
            return "Missing photo URI";
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream stream = getContentResolver().openInputStream(image)) {
            BitmapFactory.decodeStream(stream, null, options);
        }
        if (!"image/jpeg".equals(options.outMimeType) || options.outWidth != 800 || options.outHeight != 600) {
            return "Expected an 800 x 600 JPEG";
        }
        try (InputStream stream = getContentResolver().openInputStream(image)) {
            Bitmap bitmap = BitmapFactory.decodeStream(stream);
            if (bitmap == null) return "Invalid JPEG";
            // White, green, red and blue map to progressively darker grays.
            int previous = 300;
            for (int x = 100; x < 800; x += 200) {
                int pixel = bitmap.getPixel(x, 300);
                int r = Color.red(pixel), g = Color.green(pixel), b = Color.blue(pixel);
                if (Math.abs(r - g) > 5 || Math.abs(g - b) > 5 || Math.abs(b - r) > 5) {
                    return "Expected grayscale";
                }
                if (previous - r < 15) return "Unexpected stripe pattern";
                previous = r;
            }
        }
        return "Received photo and caption";
    }
}
