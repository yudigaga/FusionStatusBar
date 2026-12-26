package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Base64;
import android.util.Size;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

final class FingerprintQuickOpenIcon {
    private static final int SIZE = 96;
    private static final int MAX_BYTES = 40 * 1024;
    static final int MAX_ENCODED_LENGTH = ((MAX_BYTES + 2) / 3) * 4;

    private FingerprintQuickOpenIcon() { }

    static String importImage(Context context, Uri uri) {
        try {
            Bitmap source = ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(context.getContentResolver(), uri),
                    (decoder, info, ignored) -> {
                        Size size = info.getSize();
                        float scale = Math.min(1f, 256f / Math.max(size.getWidth(), size.getHeight()));
                        decoder.setTargetSize(Math.max(1, Math.round(size.getWidth() * scale)),
                                Math.max(1, Math.round(size.getHeight() * scale)));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    });
            int edge = Math.min(source.getWidth(), source.getHeight());
            int x = (source.getWidth() - edge) / 2;
            int y = (source.getHeight() - edge) / 2;
            Bitmap icon = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
            new Canvas(icon).drawBitmap(source, new Rect(x, y, x + edge, y + edge),
                    new Rect(0, 0, SIZE, SIZE), new Paint(Paint.FILTER_BITMAP_FLAG));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            if (!icon.compress(Bitmap.CompressFormat.PNG, 100, bytes) || bytes.size() > MAX_BYTES) return "";
            return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
        } catch (IOException | RuntimeException unreadable) {
            return "";
        }
    }

    static Bitmap decode(String encoded) {
        if (encoded.isEmpty() || encoded.length() > MAX_ENCODED_LENGTH) return null;
        try {
            byte[] bytes = Base64.decode(encoded, Base64.NO_WRAP);
            if (bytes.length > MAX_BYTES) return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
            if (bounds.outWidth != SIZE || bounds.outHeight != SIZE || !"image/png".equals(bounds.outMimeType)) {
                return null;
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    static Bitmap render(Drawable drawable) {
        Bitmap icon = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, SIZE, SIZE);
        drawable.draw(new Canvas(icon));
        return icon;
    }

    static Bitmap unavailable(Bitmap source) {
        Bitmap result = source.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFFE33B3B);
        canvas.drawCircle(78, 78, 17, paint);
        paint.setColor(0xFFFFFFFF);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(4);
        canvas.drawLine(78, 68, 78, 78, paint);
        canvas.drawCircle(78, 85, 2.5f, paint);
        return result;
    }
}
