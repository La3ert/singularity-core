package com.la3ert.singularitycore.util;

import java.util.Locale;

public final class EnergyFormat {
    private static final double K = 1_000.0;
    private static final double M = 1_000_000.0;
    private static final double G = 1_000_000_000.0;
    private static final double T = 1_000_000_000_000.0;
    private static final double P = 1_000_000_000_000_000.0;

    private EnergyFormat() {}

    public static String formatFe(long fe) {
        if (fe == Long.MAX_VALUE) {
            return "∞ FE";
        }
        double abs = Math.abs((double) fe);
        if (abs >= P) {
            return String.format(Locale.ROOT, "%.2f PFE", fe / P);
        }
        if (abs >= T) {
            return String.format(Locale.ROOT, "%.2f TFE", fe / T);
        }
        if (abs >= G) {
            return String.format(Locale.ROOT, "%.2f GFE", fe / G);
        }
        if (abs >= M) {
            return String.format(Locale.ROOT, "%.2f MFE", fe / M);
        }
        if (abs >= K) {
            return String.format(Locale.ROOT, "%.1f kFE", fe / K);
        }
        return fe + " FE";
    }

    public static String formatRate(long fePerTick) {
        if (fePerTick == Long.MAX_VALUE) {
            return "∞ FE/t";
        }
        return formatFe(fePerTick) + "/t";
    }

    public static String formatExactFe(long fe) {
        return String.format(Locale.ROOT, "%,d FE", fe).replace(',', ' ');
    }

    public static String formatDurationSeconds(double seconds) {
        if (seconds < 0.01) {
            return "<0.01 s";
        }
        if (seconds < 60.0) {
            return String.format(Locale.ROOT, "%.1f s", seconds);
        }
        long totalSec = (long) Math.ceil(seconds);
        long days = totalSec / 86_400L;
        long hours = (totalSec % 86_400L) / 3_600L;
        long mins = (totalSec % 3_600L) / 60L;
        long secs = totalSec % 60L;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + mins + "m";
        }
        return mins + "m " + secs + "s";
    }

    public static String formatThroughputPerSec(double itemsPerSec) {
        if (itemsPerSec >= 100.0) {
            return String.format(Locale.ROOT, "%.0f/s", itemsPerSec);
        }
        return String.format(Locale.ROOT, "%.1f/s", itemsPerSec);
    }
}
