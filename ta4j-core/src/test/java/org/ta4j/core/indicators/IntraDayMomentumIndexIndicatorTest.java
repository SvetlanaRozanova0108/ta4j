/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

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
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.OpenPriceIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class IntraDayMomentumIndexIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries mockBarSeries;

    public IntraDayMomentumIndexIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        mockBarSeries = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        mockBarSeries.barBuilder().openPrice(10).closePrice(9).highPrice(10).lowPrice(9).add();
        mockBarSeries.barBuilder().openPrice(10).closePrice(11).highPrice(11).lowPrice(10).volume(10).add();
        mockBarSeries.barBuilder().openPrice(11).closePrice(12).highPrice(12).lowPrice(10).volume(10).add();
        mockBarSeries.barBuilder().openPrice(10).closePrice(12).highPrice(12).lowPrice(10).volume(10).add();
        mockBarSeries.barBuilder().openPrice(9).closePrice(12).highPrice(12).lowPrice(9).volume(10).add();
        mockBarSeries.barBuilder().openPrice(9).closePrice(8).highPrice(9).lowPrice(8).volume(10).add();
        mockBarSeries.barBuilder().openPrice(11).closePrice(8).highPrice(11).lowPrice(8).volume(10).add();
        mockBarSeries.barBuilder().openPrice(10).closePrice(13).highPrice(13).lowPrice(9).volume(10).add();
        mockBarSeries.barBuilder().openPrice(11).closePrice(2).highPrice(11).lowPrice(2).volume(10).add();
    };

    @Test
    public void givenBarCount_whenGetValueForIndexWithinBarCount_thenReturnNaN() {
        var imi = new IntraDayMomentumIndexIndicator(mockBarSeries, 5);

        assertTrue(imi.getValue(0).isNaN());
        assertTrue(imi.getValue(1).isNaN());
        assertTrue(imi.getValue(2).isNaN());
        assertTrue(imi.getValue(3).isNaN());
        assertFalse(imi.getValue(4).isNaN());
    }

    @Test
    public void givenBarCountOf1_whenGetValue_thenReturnCorrectValue() {
        var imi = new IntraDayMomentumIndexIndicator(mockBarSeries, 1);

        assertNumEquals(0, imi.getValue(0));
        assertNumEquals(100, imi.getValue(1));
        assertNumEquals(100, imi.getValue(2));
        assertNumEquals(100, imi.getValue(3));
        assertNumEquals(100, imi.getValue(4));
        assertNumEquals(0, imi.getValue(5));
        assertNumEquals(0, imi.getValue(6));
    }

    @Test
    public void givenBarCountOf3_whenGetValue_thenReturnCorrectValue() {
        var imi = new IntraDayMomentumIndexIndicator(mockBarSeries, 3);

        assertTrue(imi.getValue(0).isNaN());
        assertTrue(imi.getValue(1).isNaN());
        assertNumEquals(66.66666666666666, imi.getValue(2));
        assertNumEquals(100, imi.getValue(3));
        assertNumEquals(100, imi.getValue(4));
        assertNumEquals(83.33333333333334, imi.getValue(5));
        assertNumEquals(42.85714285714286, imi.getValue(6));
        assertNumEquals(42.85714285714286, imi.getValue(7));
        assertNumEquals(20, imi.getValue(8));
    }

    @Test
    public void reportsUnstableBarsFromMovingAverages() {
        assertEquals(4, new IntraDayMomentumIndexIndicator(mockBarSeries, 5).getCountOfUnstableBars());
        assertEquals(0, new IntraDayMomentumIndexIndicator(mockBarSeries, 1).getCountOfUnstableBars());
        assertEquals(2, new IntraDayMomentumIndexIndicator(mockBarSeries, 3).getCountOfUnstableBars());
    }

    /**
     * Builds a small series with distinct open, high, low, close and volume values.
     */
    private BarSeries explicitBars() {
        BarSeries bars = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        double[][] values = { { 10, 12, 8, 11, 100 }, { 11, 14, 9, 10, 120 }, { 13, 15, 11, 14, 90 },
                { 12, 16, 10, 11, 150 }, { 15, 18, 13, 17, 110 }, { 17, 19, 14, 15, 130 }, { 16, 20, 12, 18, 160 },
                { 18, 21, 15, 16, 140 } };
        for (double[] v : values) {
            bars.barBuilder().openPrice(v[0]).highPrice(v[1]).lowPrice(v[2]).closePrice(v[3]).volume(v[4]).add();
        }
        return bars;
    }

    @Test
    public void testExplicitOpenCloseSources() {
        BarSeries bars = explicitBars();
        IntraDayMomentumIndexIndicator fromBars = new IntraDayMomentumIndexIndicator(bars, 3);
        IntraDayMomentumIndexIndicator explicit = new IntraDayMomentumIndexIndicator(new OpenPriceIndicator(bars),
                new ClosePriceIndicator(bars), 3);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(fromBars.getCountOfUnstableBars(), explicit.getCountOfUnstableBars());
        // the real body is close - open, so a different close series changes the
        // momentum
        assertIndicatorNotEquals(fromBars,
                new IntraDayMomentumIndexIndicator(new OpenPriceIndicator(bars), new LowPriceIndicator(bars), 3));
        assertJsonRoundTrip(explicit);
    }

}
