package ar.edu.itba.api.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Queries 1 and 3 truncate their values to 2 decimals (they never round). Ordering and printing both go through
// these methods, so rows are sorted by exactly the value that is printed.
public abstract class DecimalUtils {
    // Floating-point noise is far below this (averages summed in any order stay within ~1e-13 of the exact value),
    // while exact values that aren't on a 2-decimal boundary are much farther from it than this.
    private static final int NOISE_SCALE = 10;

    // BigDecimal.valueOf uses the shortest decimal that identifies the double (0.29, not 0.28999999999999998).
    // Rounding to NOISE_SCALE first turns sums like 29.149999999999995 back into 29.15 before cutting to 2 decimals.
    public static BigDecimal truncate(double value) {
        return BigDecimal.valueOf(value)
                .setScale(NOISE_SCALE, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.DOWN);
    }

    // Always 2 decimals and a '.' separator, whatever the locale
    public static String format(double value) {
        return truncate(value).toPlainString();
    }
}
