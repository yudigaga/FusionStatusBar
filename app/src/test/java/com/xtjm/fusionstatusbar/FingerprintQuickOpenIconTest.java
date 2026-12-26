package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FingerprintQuickOpenIconTest {
    @Test public void importsAndDecodesASquareIconFromALocalImage() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        File image = File.createTempFile("fingerprint-icon", ".png", app.getCacheDir());
        Bitmap source = Bitmap.createBitmap(160, 96, Bitmap.Config.ARGB_8888);
        source.eraseColor(Color.RED);
        Paint center = new Paint();
        center.setColor(Color.BLUE);
        new Canvas(source).drawRect(32, 0, 128, 96, center);
        try (FileOutputStream output = new FileOutputStream(image)) {
            source.compress(Bitmap.CompressFormat.PNG, 100, output);
        }

        String encoded = FingerprintQuickOpenIcon.importImage(app, Uri.fromFile(image));
        assertFalse(encoded.isEmpty());
        Bitmap icon = FingerprintQuickOpenIcon.decode(encoded);

        assertNotNull(icon);
        assertEquals(96, icon.getWidth());
        assertEquals(96, icon.getHeight());
        assertEquals(Color.BLUE, icon.getPixel(0, 48));
    }

    @Test public void rejectsMalformedOrOversizedStoredImages() {
        assertNull(FingerprintQuickOpenIcon.decode("not base64"));
        assertNull(FingerprintQuickOpenIcon.decode("a".repeat(FingerprintQuickOpenIcon.MAX_ENCODED_LENGTH + 1)));
    }
}
