/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertNumEquals;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.candles.BearishEngulfingIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

/**
 * Tests the numeric encoding of a boolean signal: 1 is true, 0 is false and -1
 * is a bar that cannot be judged.
 */
public class BoolAsNumberIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries series;

    public BoolAsNumberIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        series = new MockBarSeriesBuilder().withNumFactory(numFactory).withData(1, 2, 3, 4).build();
    }

    @Test
    public void encodesTrueAsOneAndFalseAsZero() {
        Indicator<Num> encoded = new BoolAsNumberIndicator(new FixedBooleanIndicator(series, true, false, true, false));

        assertNumEquals(1, encoded.getValue(0));
        assertNumEquals(0, encoded.getValue(1));
        assertNumEquals(1, encoded.getValue(2));
        assertNumEquals(0, encoded.getValue(3));
    }

    @Test
    public void aMissingSignalIsUnknown() {
        Indicator<Num> encoded = new BoolAsNumberIndicator(new FixedBooleanIndicator(series, true, null, false, null));

        assertNumEquals(1, encoded.getValue(0));
        assertNumEquals(-1, encoded.getValue(1));
        assertNumEquals(0, encoded.getValue(2));
        assertNumEquals(-1, encoded.getValue(3));
    }

    @Test
    public void unstableBarsAreUnknown() {
        Indicator<Num> encoded = new BoolAsNumberIndicator(withWarmUp(2));

        assertNumEquals(-1, encoded.getValue(0));
        assertNumEquals(-1, encoded.getValue(1));
        assertNumEquals(1, encoded.getValue(2));
        assertNumEquals(0, encoded.getValue(3));
    }

    @Test
    public void neverReturnsNaN() {
        Indicator<Num> encoded = new BoolAsNumberIndicator(withWarmUp(2));

        for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
            assertFalse("bar " + i + " is NaN", encoded.getValue(i).isNaN());
        }
    }

    @Test
    public void delegatesTheBarSeriesAndTheUnstableBars() {
        Indicator<Boolean> boolIndicator = withWarmUp(3);
        BoolAsNumberIndicator encoded = new BoolAsNumberIndicator(boolIndicator);

        assertEquals(3, encoded.getCountOfUnstableBars());
        assertSame(series, encoded.getBarSeries());
        assertSame(boolIndicator, encoded.getBoolIndicator());
    }

    @Test
    public void encodesACandlePatternOfTheSeries() {
        Indicator<Num> engulfing = new BoolAsNumberIndicator(new BearishEngulfingIndicator(series));

        // the first bar cannot be judged: an engulfing pattern needs a previous bar
        assertNumEquals(-1, engulfing.getValue(0));
        for (int i = 1; i <= series.getEndIndex(); i++) {
            double value = engulfing.getValue(i).doubleValue();
            assertFalse("bar " + i + " is neither 1 nor 0", value != 1 && value != 0);
        }
    }

    @Test
    public void restoresTheWrappedIndicatorFromJson() {
        assertJsonRoundTrip(new BoolAsNumberIndicator(new BearishEngulfingIndicator(series)));
    }

    @Test
    public void sameSignalAndEncodingAreEqual() {
        Indicator<Boolean> signal = new FixedBooleanIndicator(series, true, false, true, false);

        assertIndicatorEquals(new BoolAsNumberIndicator(signal), new BoolAsNumberIndicator(signal));
    }

    @Test
    public void rejectsAMissingSignal() {
        assertThrows(NullPointerException.class, () -> new BoolAsNumberIndicator(null));
    }

    /**
     * @return a boolean indicator with the given warm-up that alternates true and
     *         false
     */
    private Indicator<Boolean> withWarmUp(int unstableBars) {
        return new CachedIndicator<Boolean>(series) {

            @Override
            protected Boolean calculate(int index) {
                return index % 2 == 0;
            }

            @Override
            public int getCountOfUnstableBars() {
                return unstableBars;
            }
        };
    }
}
