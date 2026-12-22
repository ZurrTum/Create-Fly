package com.zurrtum.create.catnip.math;

/**
 * Unlike {@link Math#clamp}, these never throw when {@code min > max}; {@code max} wins instead.
 * Scroll bounds and empty ranges rely on that.
 */
public final class MathHelper {
    private MathHelper() {
    }

    public static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }

    public static long clamp(long value, long min, long max) {
        return Math.min(Math.max(value, min), max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
}
