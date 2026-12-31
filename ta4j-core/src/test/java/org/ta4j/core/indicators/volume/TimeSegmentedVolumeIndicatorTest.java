/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertNumEquals;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.helpers.CloseLocationValueIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class TimeSegmentedVolumeIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries series;

    public TimeSegmentedVolumeIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        series = new MockBarSeriesBuilder().withNumFactory(numFactory).build();

        series.barBuilder().openPrice(10).closePrice(10).highPrice(10).lowPrice(10).volume(0).add();
        series.barBuilder().openPrice(9).closePrice(9).highPrice(9).lowPrice(9).volume(10).add();
        series.barBuilder().openPrice(10).closePrice(10).highPrice(10).lowPrice(10).volume(10).add();
        series.barBuilder().openPrice(11).closePrice(11).highPrice(11).lowPrice(11).volume(10).add();
        series.barBuilder().openPrice(12).closePrice(12).highPrice(12).lowPrice(12).volume(10).add();
        series.barBuilder().openPrice(11).closePrice(11).highPrice(11).lowPrice(11).volume(10).add();
        series.barBuilder().openPrice(11).closePrice(11).highPrice(11).lowPrice(11).volume(10).add();
    }

    @Test
    public void whenIndexIsLessThanBarCount_returnNaN() {
        var tsv = new TimeSegmentedVolumeIndicator(series, 5);

        assertTrue(tsv.getValue(0).isNaN());
        assertTrue(tsv.getValue(1).isNaN());
        assertTrue(tsv.getValue(2).isNaN());
        assertTrue(tsv.getValue(3).isNaN());
        assertTrue(tsv.getValue(4).isNaN());
        assertFalse(tsv.getValue(5).isNaN());
    }

    @Test
    public void whenBarCountIsOne_returnCorrectValue() {
        var tsv = new TimeSegmentedVolumeIndicator(series, 1);

        assertTrue(tsv.getValue(0).isNaN());
        assertNumEquals(-10, tsv.getValue(1));
        assertNumEquals(10, tsv.getValue(2));
        assertNumEquals(10, tsv.getValue(3));
        assertNumEquals(10, tsv.getValue(4));
        assertNumEquals(-10, tsv.getValue(5));
    }

    @Test
    public void whenBarCountIsThree_returnCorrectValue() {
        var tsv = new TimeSegmentedVolumeIndicator(series, 3);

        assertTrue(tsv.getValue(0).isNaN());
        assertTrue(tsv.getValue(1).isNaN());
        assertTrue(tsv.getValue(2).isNaN());
        assertNumEquals(10, tsv.getValue(3));
        assertNumEquals(30, tsv.getValue(4));
        assertNumEquals(10, tsv.getValue(5));
        assertNumEquals(0, tsv.getValue(6));
    }

    /**
     * Builds a small series with distinct open, high, low, close and volume values.
     */
    private BarSeries explicitBars() {
        BarSeries bars = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        double[][] values = { { 10, 12, 8, 11, 100 }, { 11, 14, 9, 13, 120 }, { 13, 15, 11, 12, 90 },
                { 12, 16, 10, 15, 150 }, { 15, 18, 13, 17, 110 }, { 17, 19, 14, 16, 130 }, { 16, 20, 12, 18, 160 },
                { 18, 21, 15, 19, 140 } };
        for (double[] v : values) {
            bars.barBuilder().openPrice(v[0]).highPrice(v[1]).lowPrice(v[2]).closePrice(v[3]).volume(v[4]).add();
        }
        return bars;
    }

    @Test
    public void testExplicitInputSources() {
        BarSeries bars = explicitBars();
        TimeSegmentedVolumeIndicator fromBars = new TimeSegmentedVolumeIndicator(bars, 3);
        TimeSegmentedVolumeIndicator explicit = new TimeSegmentedVolumeIndicator(new ClosePriceIndicator(bars),
                new VolumeIndicator(bars), 3);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(fromBars.getCountOfUnstableBars(), explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new TimeSegmentedVolumeIndicator(
                BinaryOperationIndicator.product(new ClosePriceIndicator(bars), 2), new VolumeIndicator(bars), 3));
        assertJsonRoundTrip(explicit);
    }
}
