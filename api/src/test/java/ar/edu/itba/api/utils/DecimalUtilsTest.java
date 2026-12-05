package ar.edu.itba.api.utils;

import org.junit.Assert;
import org.junit.Test;

import java.util.Locale;

public class DecimalUtilsTest {

    @Test
    public void truncatesInsteadOfRounding() {
        Assert.assertEquals("0.22", DecimalUtils.format(0.229923));
        Assert.assertEquals("33.85", DecimalUtils.format(33.857142857142854));
        Assert.assertEquals("55.48", DecimalUtils.format(55.48809523809524));
        Assert.assertEquals("0.49", DecimalUtils.format(0.4960286225402504));
    }

    @Test
    public void keepsValuesThatHaveTwoDecimals() {
        // 0.29 * 100 is 28.999999999999996 in floating point, but 0.29 must stay 0.29
        Assert.assertEquals("0.29", DecimalUtils.format(0.29));
        Assert.assertEquals("37.25", DecimalUtils.format(37.25));
        Assert.assertEquals("150.00", DecimalUtils.format(150));
        Assert.assertEquals("0.20", DecimalUtils.format(0.2));
        Assert.assertEquals("0.00", DecimalUtils.format(0));
    }

    @Test
    public void ignoresFloatingPointNoise() {
        // A sum of diameters like 0.1 can land a hair below the exact average
        Assert.assertEquals("29.15", DecimalUtils.format(29.149999999999995));
        Assert.assertEquals("29.15", DecimalUtils.format(29.150000000000002));
        Assert.assertEquals("23.50", DecimalUtils.format(23.499999999999996));
    }

    @Test
    public void alwaysUsesAPointAsDecimalSeparator() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("es", "AR"));
            Assert.assertEquals("1234.56", DecimalUtils.format(1234.567));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void comparesByTheTruncatedValue() {
        Assert.assertEquals(0, DecimalUtils.truncate(55.48809523809524).compareTo(DecimalUtils.truncate(55.48100671140939)));
        Assert.assertTrue(DecimalUtils.truncate(0.29).compareTo(DecimalUtils.truncate(0.2899)) > 0);
    }
}
