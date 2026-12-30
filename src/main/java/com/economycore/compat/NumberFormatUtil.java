package com.economycore.compat;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Parses and formats numeric amounts (K/M/B/T/Q suffixes) and durations cleanly.
 */
public final class NumberFormatUtil {

    private static final DecimalFormat COMMA_FORMAT = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat SHORT_FORMAT = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat PRICE_FORMAT = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private NumberFormatUtil() {
    }

    /**
     * Parses numeric strings such as "100", "1.5K", "2M", "3.25B", "1T", "5Q", "$50k".
     * Returns NaN if invalid.
     */
    public static double parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return Double.NaN;
        }
        String cleaned = raw.trim().replace(",", "").replace("$", "").replace("_", "");
        if (cleaned.isEmpty()) {
            return Double.NaN;
        }
        double multiplier = 1.0;
        char last = Character.toUpperCase(cleaned.charAt(cleaned.length() - 1));
        if (Character.isLetter(last)) {
            multiplier = switch (last) {
                case 'K' -> 1_000.0;
                case 'M' -> 1_000_000.0;
                case 'B' -> 1_000_000_000.0;
                case 'T' -> 1_000_000_000_000.0;
                case 'Q' -> 1_000_000_000_000_000.0;
                default -> Double.NaN;
            };
            if (Double.isNaN(multiplier)) {
                return Double.NaN;
            }
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        if (cleaned.isEmpty()) {
            return Double.NaN;
        }
        try {
            double val = Double.parseDouble(cleaned);
            if (!Double.isFinite(val)) {
                return Double.NaN;
            }
            return val * multiplier;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    public static String formatShort(double value) {
        if (!Double.isFinite(value)) {
            return "0";
        }
        boolean neg = value < 0;
        double abs = Math.abs(value);
        String suffix = "";
        double display = abs;
        if (abs >= 1_000_000_000_000_000.0) {
            display = abs / 1_000_000_000_000_000.0;
            suffix = "q";
        } else if (abs >= 1_000_000_000_000.0) {
            display = abs / 1_000_000_000_000.0;
            suffix = "t";
        } else if (abs >= 1_000_000_000.0) {
            display = abs / 1_000_000_000.0;
            suffix = "b";
        } else if (abs >= 1_000_000.0) {
            display = abs / 1_000_000.0;
            suffix = "m";
        } else if (abs >= 1_000.0) {
            display = abs / 1_000.0;
            suffix = "k";
        }
        return (neg ? "-" : "") + SHORT_FORMAT.format(display) + suffix;
    }

    public static String formatCommas(double value) {
        if (!Double.isFinite(value)) {
            return "0";
        }
        return COMMA_FORMAT.format(value);
    }

    public static String formatPrice(double value) {
        if (!Double.isFinite(value)) {
            return "0.00";
        }
        return PRICE_FORMAT.format(value);
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long days = totalSeconds / 86_400;
        long hours = (totalSeconds % 86_400) / 3_600;
        long minutes = (totalSeconds % 3_600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append("d ");
        }
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0 && days == 0) {
            sb.append(minutes).append("m ");
        }
        if ((seconds > 0 && days == 0 && hours == 0) || sb.length() == 0) {
            sb.append(seconds).append("s");
        }
        return sb.toString().trim();
    }

    /**
     * Exact countdown formatter showing seconds down to 0s (e.g. "23h 59m 59s", "1d 2h 15m 4s").
     * Used for live ticking Amethyst tool expiration timers.
     */
    public static String formatDurationExact(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long days = totalSeconds / 86_400;
        long hours = (totalSeconds % 86_400) / 3_600;
        long minutes = (totalSeconds % 3_600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0 || days > 0) sb.append(hours).append("h ");
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append("m ");
        sb.append(seconds).append("s");
        return sb.toString().trim();
    }

    public static String buildProgressBar(double percentage, int length, String symbol, String filledColor, String emptyColor) {
        double clamped = Math.max(0.0, Math.min(100.0, percentage));
        int filled = (int) Math.round((clamped / 100.0) * length);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(i < filled ? filledColor : emptyColor).append(symbol);
        }
        return sb.toString();
    }
}
