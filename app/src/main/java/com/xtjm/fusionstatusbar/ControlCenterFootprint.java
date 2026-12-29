package com.xtjm.fusionstatusbar;

/** Local cells use a fixed six-bit row stride, independent of the canvas width. */
final class ControlCenterFootprint {
    private static final int STRIDE = 6;
    private static final long LEFT = rectangle(1, STRIDE);
    private static final long RIGHT = LEFT << (STRIDE - 1);

    private ControlCenterFootprint() { }

    static long bit(int x, int y) {
        return 1L << (y * STRIDE + x);
    }

    static long rectangle(int width, int height) {
        long row = (1L << width) - 1;
        long result = 0;
        for (int y = 0; y < height; y++) result |= row << (y * STRIDE);
        return result;
    }

    static int row(long mask, int y) {
        return (int) (mask >>> (y * STRIDE)) & ((1 << STRIDE) - 1);
    }

    static boolean valid(int width, int height, long mask) {
        if (width < 1 || width > STRIDE || height < 1 || height > STRIDE) return false;
        if (mask == 0) return true;
        if ((mask & ~rectangle(width, height)) != 0 || row(mask, 0) == 0
                || row(mask, height - 1) == 0 || (mask & LEFT) == 0
                || (mask & (LEFT << (width - 1))) == 0) return false;

        // Flood only across shared edges. A horizontal shift must not wrap into another row.
        long reached = Long.lowestOneBit(mask);
        while (reached != mask) {
            long neighbors = (reached << STRIDE) | (reached >>> STRIDE)
                    | ((reached & ~LEFT) >>> 1) | ((reached & ~RIGHT) << 1);
            long next = reached | (neighbors & mask);
            if (next == reached) return false;
            reached = next;
        }
        return true;
    }
}
