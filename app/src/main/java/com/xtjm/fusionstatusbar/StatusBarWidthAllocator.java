package com.xtjm.fusionstatusbar;

/** Fits optional readouts into the space left by native status elements. */
final class StatusBarWidthAllocator {
    private StatusBarWidthAllocator() {
    }

    static int[] allocate(int availableWidth, int[] preferredWidths) {
        int[] result = new int[preferredWidths == null ? 0 : preferredWidths.length];
        allocateInto(availableWidth, preferredWidths, result.length, result,
                new long[result.length]);
        return result;
    }

    static int[] allocatePreview(int availableWidth, int[] preferredWidths, int[] groups,
            TelemetryConfig settings, float density) {
        if (!settings.adaptive.prioritize()) return allocate(availableWidth, preferredWidths);
        int[] result = new int[preferredWidths.length];
        allocateByPriority(availableWidth, preferredWidths, groups, groups.length, result, settings, density);
        return result;
    }

    static void allocateByPriority(int availableWidth, int[] preferred, int[] groups, int count,
            int[] result, TelemetryConfig settings, float density) {
        // At most three readouts. A tie always favors the same metric, even on reversed rails.
        int remaining = Math.max(0, availableWidth);
        for (int i = 0; i < count; i++) result[i] = 0;
        for (int rank = 2; rank >= 0; rank--) {
            for (int group = TelemetryConfig.NET_SPEED; group >= 0; group--) {
                TelemetryConfig.Space space = settings.adaptive.space(group);
                if (space.priority() != rank) continue;
                for (int i = 0; i < count; i++) {
                    if (groups[i] != group) continue;
                    int margins = Math.round(settings.leftMargin(group) * density)
                            + Math.round(settings.rightMargin(group) * density);
                    int minimum = settings.fixedWidth(group) > 0 ? preferred[i]
                            : Math.min(preferred[i], Math.round(space.minimumDp() * density) + margins);
                    if (remaining < minimum) continue;
                    result[i] = minimum;
                    remaining -= minimum;
                }
            }
        }
        for (int rank = 2; rank >= 0 && remaining > 0; rank--) {
            for (int group = TelemetryConfig.NET_SPEED; group >= 0; group--) {
                if (settings.adaptive.space(group).priority() != rank) continue;
                for (int i = 0; i < count; i++) {
                    if (groups[i] != group || result[i] == 0) continue;
                    int extra = Math.min(remaining, preferred[i] - result[i]);
                    result[i] += extra;
                    remaining -= extra;
                }
            }
        }
    }

    /** Fills caller-owned buffers for layout hot paths where allocation matters. */
    static void allocateInto(int availableWidth, int[] preferredWidths, int count,
            int[] result, long[] remainders) {
        if (result == null || preferredWidths == null) {
            return;
        }
        int length = Math.min(Math.max(0, count),
                Math.min(preferredWidths.length, result.length));
        for (int i = 0; i < length; i++) {
            result[i] = 0;
            if (remainders != null && i < remainders.length) {
                remainders[i] = 0;
            }
        }
        if (availableWidth <= 0 || length == 0) {
            return;
        }
        long total = 0;
        for (int i = 0; i < length; i++) {
            total += Math.max(0, preferredWidths[i]);
        }
        if (total <= availableWidth) {
            for (int i = 0; i < length; i++) {
                result[i] = Math.max(0, preferredWidths[i]);
            }
            return;
        }

        if (remainders == null || remainders.length < length) {
            return;
        }
        int assigned = 0;
        for (int i = 0; i < length; i++) {
            long scaled = (long) Math.max(0, preferredWidths[i]) * availableWidth;
            result[i] = (int) (scaled / total);
            remainders[i] = scaled % total;
            assigned += result[i];
        }
        while (assigned < availableWidth) {
            int best = -1;
            for (int i = 0; i < length; i++) {
                if (remainders[i] > 0
                        && (best < 0 || remainders[i] > remainders[best])) {
                    best = i;
                }
            }
            if (best < 0) {
                break;
            }
            result[best]++;
            remainders[best] = -1;
            assigned++;
        }
        return;
    }
}
