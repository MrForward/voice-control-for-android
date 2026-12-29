package dev.fixture.camera;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import java.io.IOException;
import java.io.OutputStream;

/** Disposable emulator fixture. No camera or storage permissions. */
public final class Capture extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Uri target = getIntent().getParcelableExtra(MediaStore.EXTRA_OUTPUT);
        if (target != null && "content".equals(target.getScheme())
                && "io.github.mrforward.voicecontrol.files".equals(target.getAuthority())
                && "io.github.mrforward.voicecontrol".equals(getCallingPackage())) {
            try (OutputStream out = getContentResolver().openOutputStream(target)) {
                Bitmap photo = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(photo);
                Paint paint = new Paint();
                int[] stripes = { Color.WHITE, Color.GREEN, Color.RED, Color.BLUE };
                for (int i = 0; i < stripes.length; i++) {
                    paint.setColor(stripes[i]);
                    canvas.drawRect(i * 200, 0, (i + 1) * 200, 600, paint);
                }
                if (out == null || !photo.compress(Bitmap.CompressFormat.JPEG, 96, out)) {
                    throw new IOException("Failed to write test image");
                }
                setResult(RESULT_OK);
            } catch (IOException | RuntimeException e) {
                Log.e("TestCamera", "Capture failed", e);
                setResult(RESULT_CANCELED);
            }
        }
        finish();
    }
}
