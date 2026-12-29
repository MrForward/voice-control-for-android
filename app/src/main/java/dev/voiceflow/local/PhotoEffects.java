package dev.voiceflow.local;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Shader;
import android.media.FaceDetector;

/** Offline photo effects for upright images. Call from a worker thread. */
public final class PhotoEffects {
    private PhotoEffects() {}

    /** Never edits the original. The "none" result shares the original bitmap. */
    public static Bitmap apply(Bitmap original, String effect) throws Exception {
        if (original == null || original.isRecycled()) {
            throw new IllegalArgumentException("Take or choose a photo first.");
        }
        if ("none".equals(effect)) return original;
        if ("mono".equals(effect)) {
            Bitmap result = Bitmap.createBitmap(original.getWidth(), original.getHeight(), Bitmap.Config.ARGB_8888);
            ColorMatrix matrix = new ColorMatrix();
            matrix.setSaturation(0);
            Paint paint = new Paint();
            paint.setColorFilter(new ColorMatrixColorFilter(matrix));
            new Canvas(result).drawBitmap(original, null, new Rect(0, 0, result.getWidth(), result.getHeight()), paint);
            return result;
        }
        if (!"glasses".equals(effect) && !"moustache".equals(effect)) {
            throw new IllegalArgumentException("Choose glasses, moustache, mono or none.");
        }

        int width = original.getWidth();
        int height = original.getHeight();
        if (Math.min(width, height) < 32) {
            throw new IllegalArgumentException("Choose a larger photo with a clearly visible face.");
        }
        // The platform detector needs an even width and RGB_565 pixels.
        float ratio = Math.min(1f, 1280f / Math.max(width, height));
        int w = Math.max(2, Math.round(width * ratio) & ~1);
        int h = Math.max(1, Math.round(height * ratio));
        FaceDetector.Face[] faces = new FaceDetector.Face[16];
        Bitmap output = original.copy(Bitmap.Config.ARGB_8888, true);
        if (output == null) throw new IllegalStateException("Unable to copy this photo.");
        Bitmap sample = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        int count;
        try {
            new Canvas(sample).drawBitmap(output, null, new Rect(0, 0, w, h),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            count = new FaceDetector(w, h, faces.length).findFaces(sample, faces);
        } finally {
            sample.recycle();
        }

        Canvas canvas = new Canvas(output);
        canvas.scale(width / (float) w, height / (float) h);
        PointF center = new PointF();
        int drawn = 0;
        for (int i = 0; i < count; i++) {
            FaceDetector.Face face = faces[i];
            if (face == null || face.confidence() < FaceDetector.Face.CONFIDENCE_THRESHOLD
                    || face.eyesDistance() <= 0) continue;
            face.getMidPoint(center);
            canvas.save();
            canvas.translate(center.x, center.y);
            canvas.rotate(face.pose(FaceDetector.Face.EULER_Z));
            // Draw in face coordinates with eye centers at (-50, 0) and (50, 0).
            float scale = face.eyesDistance() / 100f;
            canvas.scale(scale, scale);
            if ("glasses".equals(effect)) glasses(canvas);
            else moustache(canvas);
            canvas.restore();
            drawn++;
        }
        if (drawn == 0) {
            output.recycle();
            throw new IllegalArgumentException(
                    "No clear face found. Try a well-lit photo looking straight at the camera.");
        }
        return output;
    }

    private static void glasses(Canvas canvas) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(0xff161522);
        paint.setStrokeWidth(11);
        canvas.drawLine(-100, -21, 100, -21, paint);
        for (int eye : new int[]{-50, 50}) {
            canvas.save();
            canvas.translate(eye, 0);
            Path lens = new Path();
            lens.moveTo(-42, -17);
            lens.quadTo(-43, -27, -30, -27);
            lens.lineTo(30, -27);
            lens.quadTo(43, -27, 42, -17);
            lens.lineTo(37, 14);
            lens.cubicTo(33, 43, -33, 43, -37, 14);
            lens.close();
            paint.setShader(new LinearGradient(0, -26, 0, 34,
                    0xff434067, 0xff090c18, Shader.TileMode.CLAMP));
            canvas.drawPath(lens, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(7);
            paint.setColor(0xff161522);
            canvas.drawPath(lens, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xb5e2fbff);
            paint.setStrokeWidth(5);
            canvas.drawLine(-10, -16, -27, 5, paint);
            paint.setStrokeWidth(3);
            canvas.drawLine(1, -16, -9, -4, paint);
            paint.setColor(0xffffd586);
            canvas.drawCircle(eye < 0 ? -37 : 37, -18, 2.7f, paint);
            canvas.restore();
        }
    }

    private static void moustache(Canvas canvas) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.translate(0, 87);
        Path curl = new Path();
        curl.moveTo(-1, 0);
        curl.cubicTo(18, -25, 43, 27, 62, -6);
        curl.cubicTo(66, 18, 27, 28, -1, 6);
        curl.close();
        paint.setShader(new LinearGradient(0, -8, 0, 18,
                0xff482e2a, 0xff160e12, Shader.TileMode.CLAMP));
        canvas.drawPath(curl, paint);
        canvas.scale(-1, 1);
        canvas.drawPath(curl, paint);
    }
}
