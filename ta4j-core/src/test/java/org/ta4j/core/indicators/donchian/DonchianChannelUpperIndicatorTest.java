/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.donchian;

import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.ATRIndicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.indicators.helpers.TRIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class DonchianChannelUpperIndicatorTest extends AbstractIndicatorTest<BarSeries, Num> {

    private BarSeries series;

    public DonchianChannelUpperIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        this.series = new MockBarSeriesBuilder().withNumFactory(numFactory)
                .withName("DonchianChannelUpperIndicatorTestSeries")
                .build();

        series.barBuilder().openPrice(100d).highPrice(105d).lowPrice(95d).closePrice(100d).add();
        series.barBuilder().openPrice(105).highPrice(110).lowPrice(100).closePrice(105).add();
        series.barBuilder().openPrice(110).highPrice(115).lowPrice(105).closePrice(110).add();
        series.barBuilder().openPrice(115).highPrice(120).lowPrice(110).closePrice(115).add();
        series.barBuilder().openPrice(120).highPrice(125).lowPrice(115).closePrice(120).add();
        series.barBuilder().openPrice(115).highPrice(120).lowPrice(110).closePrice(115).add();
        series.barBuilder().openPrice(110).highPrice(115).lowPrice(105).closePrice(110).add();
        series.barBuilder().openPrice(105).highPrice(110).lowPrice(100).closePrice(105).add();
        series.barBuilder().openPrice(100).highPrice(105).lowPrice(95).closePrice(100).add();
    }

    @After
    public void tearDown() {
    }

    @Test
    public void testGetValue() {
        var subject = new DonchianChannelUpperIndicator(series, 3);

        assertEquals(numOf(105), subject.getValue(0));
        assertEquals(numOf(110), subject.getValue(1));
        assertEquals(numOf(115), subject.getValue(2));
        assertEquals(numOf(120), subject.getValue(3));
        assertEquals(numOf(125), subject.getValue(4));
        assertEquals(numOf(125), subject.getValue(5));
        assertEquals(numOf(125), subject.getValue(6));
        assertEquals(numOf(120), subject.getValue(7));
        assertEquals(numOf(115), subject.getValue(8));
    }

    @Test
    public void testGetValueWhenBarCountIs1() {
        var subject = new DonchianChannelUpperIndicator(series, 1);

        assertEquals(numOf(105), subject.getValue(0));
        assertEquals(numOf(110), subject.getValue(1));
        assertEquals(numOf(115), subject.getValue(2));
        assertEquals(numOf(120), subject.getValue(3));
        assertEquals(numOf(125), subject.getValue(4));
        assertEquals(numOf(120), subject.getValue(5));
        assertEquals(numOf(115), subject.getValue(6));
        assertEquals(numOf(110), subject.getValue(7));
        assertEquals(numOf(105), subject.getValue(8));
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
    public void testExplicitHighSource() {
        BarSeries bars = explicitBars();
        DonchianChannelUpperIndicator fromBars = new DonchianChannelUpperIndicator(bars, 3);
        DonchianChannelUpperIndicator explicit = new DonchianChannelUpperIndicator(new HighPriceIndicator(bars), 3);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(2, explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new DonchianChannelUpperIndicator(
                BinaryOperationIndicator.product(new HighPriceIndicator(bars), 2), 3));
        assertJsonRoundTrip(explicit);
    }
}
