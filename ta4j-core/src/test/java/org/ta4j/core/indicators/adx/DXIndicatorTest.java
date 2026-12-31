/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.adx;

import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;

import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class DXIndicatorTest extends AbstractIndicatorTest<BarSeries, Num> {

    public DXIndicatorTest(NumFactory numFactory) {
        super((data, params) -> new DXIndicator(data, (int) params[0]), numFactory);
    }

    @Test
    public void unstableBarsFollowDirectionalIndicators() {
        BarSeries series = new MockBarSeriesBuilder().withNumFactory(numFactory).withDefaultData().build();

        Indicator<Num> oneBar = getIndicator(series, 1);
        assertEquals(2, oneBar.getCountOfUnstableBars());

        Indicator<Num> threeBars = getIndicator(series, 3);
        assertEquals(4, threeBars.getCountOfUnstableBars());

        Indicator<Num> thirteenBars = getIndicator(series, 13);
        assertEquals(14, thirteenBars.getCountOfUnstableBars());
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
    public void testExplicitDirectionIndicators() {
        BarSeries bars = explicitBars();
        Indicator<Num> plusDI = new PlusDIIndicator(bars, 1);
        Indicator<Num> minusDI = new MinusDIIndicator(bars, 1);
        DXIndicator fromBars = new DXIndicator(bars, 1);
        DXIndicator explicit = new DXIndicator(plusDI, minusDI);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(Math.max(plusDI.getCountOfUnstableBars(), minusDI.getCountOfUnstableBars()),
                explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new DXIndicator(BinaryOperationIndicator.sum(plusDI, 1), minusDI));
        assertJsonRoundTrip(explicit);
    }
}
