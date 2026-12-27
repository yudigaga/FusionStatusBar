package com.xtjm.fusionstatusbar;

import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.PowerManager;
import android.view.Display;
import android.view.SurfaceControl;
import java.util.Arrays;
import java.util.function.BooleanSupplier;

/** A single downsampled, non-secure background for the visible control center. */
final class ControlCenterBackdropFrame {
    private static final int MAX_EDGE = 256;

    private ControlCenterBackdropFrame() { }

    static boolean allowed(Context context) {
        try {
            KeyguardManager lock = context.getSystemService(KeyguardManager.class);
            PowerManager power = context.getSystemService(PowerManager.class);
            DevicePolicyManager policy = context.getSystemService(DevicePolicyManager.class);
            return lock != null && !lock.isKeyguardLocked() && !lock.isDeviceLocked()
                    && power != null && power.isInteractive()
                    && policy != null && !policy.getScreenCaptureDisabled(null)
                    && context.checkSelfPermission("android.permission.READ_FRAME_BUFFER") == PackageManager.PERMISSION_GRANTED;
        } catch (RuntimeException unavailable) {
            ModuleLog.w("FusionControlGrid", "Cannot verify backdrop policy", unavailable);
            return false;
        }
    }

    static Bitmap read(Context context, Object root, int width, int height, int blur, BooleanSupplier current)
            throws ReflectiveOperationException {
        if (root == null || width <= 0 || height <= 0) return null;
        SurfaceControl shade = (SurfaceControl) root.getClass().getMethod("getSurfaceControl").invoke(root);
        if (shade == null || !shade.isValid()) return null;
        Class<?> capture = Class.forName("android.window.ScreenCapture");
        Class<?> builder = Class.forName("android.window.ScreenCapture$CaptureArgs$Builder");
        Object request = builder.getConstructor().newInstance();
        builder.getMethod("setCaptureSecureLayers", boolean.class).invoke(request, false);
        builder.getMethod("setAllowProtected", boolean.class).invoke(request, false);
        builder.getMethod("setExcludeLayers", SurfaceControl[].class)
                .invoke(request, (Object) new SurfaceControl[] {shade});
        builder.getMethod("setSourceCrop", Rect.class).invoke(request, new Rect(0, 0, width, height));
        float scale = Math.min(.125f, (float) MAX_EDGE / Math.max(width, height));
        builder.getMethod("setFrameScale", float.class).invoke(request, scale);
        Object args = builder.getMethod("build").invoke(request);
        Object service = Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService")
                .invoke(null);
        Object listener = capture.getMethod("createSyncCaptureListener").invoke(null);
        var captureDisplay = Class.forName("android.view.IWindowManager").getMethod("captureDisplay", int.class,
                Class.forName("android.window.ScreenCapture$CaptureArgs"),
                Class.forName("android.window.ScreenCapture$ScreenCaptureListener"));
        if (!allowed(context) || !current.getAsBoolean()) return null;
        captureDisplay.invoke(service, Display.DEFAULT_DISPLAY, args, listener);
        Object result = Class.forName("android.window.ScreenCapture$SynchronousScreenCaptureListener")
                .getMethod("getBuffer").invoke(listener);
        if (result == null) return null;
        Class<?> bufferClass = result.getClass();
        try (HardwareBuffer buffer = (HardwareBuffer) bufferClass.getMethod("getHardwareBuffer").invoke(result)) {
            if (!current.getAsBoolean() || buffer == null || buffer.getWidth() > MAX_EDGE || buffer.getHeight() > MAX_EDGE
                    || (buffer.getUsage() & HardwareBuffer.USAGE_PROTECTED_CONTENT) != 0
                    || !Boolean.FALSE.equals(bufferClass.getMethod("containsSecureLayers").invoke(result))) return null;
            Bitmap hardware = (Bitmap) bufferClass.getMethod("asBitmap").invoke(result);
            if (hardware == null) return null;
            Bitmap software;
            try { software = hardware.copy(Bitmap.Config.ARGB_8888, true); }
            finally { hardware.recycle(); }
            if (software == null) return null;
            try {
                blurInPlace(software, blur);
                return software;
            } catch (RuntimeException failure) {
                software.recycle();
                throw failure;
            }
        }
    }

    static void blurInPlace(Bitmap image, int blur) {
        int width = image.getWidth(), height = image.getHeight();
        int[] pixels = new int[width * height];
        int[] scratch = new int[pixels.length];
        // Even the lowest background setting only exposes softened pixels to the renderer.
        int radius = 2 + Math.round(blur * .035f);
        image.getPixels(pixels, 0, width, 0, 0, width, height);
        for (int pass = 0; pass < 2; pass++) {
            blurRows(pixels, scratch, width, height, radius);
            blurRows(scratch, pixels, height, width, radius);
        }
        image.setPixels(pixels, 0, width, 0, 0, width, height);
        Arrays.fill(pixels, 0);
        Arrays.fill(scratch, 0);
    }

    /** Transpose the output so the next pass reads the other axis in contiguous rows. */
    private static void blurRows(int[] src, int[] dst, int width, int height, int radius) {
        int count = radius * 2 + 1;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            int r = 0, g = 0, b = 0;
            for (int x = -radius; x < width + radius; x++) {
                int pixel = src[row + Math.max(0, Math.min(width - 1, x))];
                r += (pixel >> 16) & 255;
                g += (pixel >> 8) & 255;
                b += pixel & 255;
                if (x < radius) continue;
                dst[(x - radius) * height + y] = 0xff000000 | (r / count << 16) | (g / count << 8) | b / count;
                int first = src[row + Math.max(0, x - radius * 2)];
                r -= (first >> 16) & 255;
                g -= (first >> 8) & 255;
                b -= first & 255;
            }
        }
    }
}
