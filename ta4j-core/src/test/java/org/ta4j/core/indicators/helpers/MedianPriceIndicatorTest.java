/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import static junit.framework.TestCase.assertEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class MedianPriceIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {
    private MedianPriceIndicator average;

    BarSeries barSeries;

    public MedianPriceIndicatorTest(NumFactory numFunction) {
        super(numFunction);
    }

    @Before
    public void setUp() {
        this.barSeries = new MockBarSeriesBuilder().withNumFactory(numFactory).build();

        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(16).lowPrice(8).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(12).lowPrice(6).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(18).lowPrice(14).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(10).lowPrice(6).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(32).lowPrice(6).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(2).lowPrice(2).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(0).lowPrice(0).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(8).lowPrice(1).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(83).lowPrice(32).add();
        barSeries.barBuilder().openPrice(0).closePrice(0).highPrice(9).lowPrice(3).add();

        average = new MedianPriceIndicator(barSeries);
    }

    @Test
    public void indicatorShouldRetrieveBarClosePrice() {
        Num result;
        for (int i = 0; i < 10; i++) {
            result = barSeries.getBar(i)
                    .getHighPrice()
                    .plus(barSeries.getBar(i).getLowPrice())
                    .dividedBy(numFactory.numOf(2));
            assertEquals(average.getValue(i), result);
        }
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
    public void testExplicitPriceSources() {
        BarSeries bars = explicitBars();
        MedianPriceIndicator fromBars = new MedianPriceIndicator(bars);
        MedianPriceIndicator explicit = new MedianPriceIndicator(new HighPriceIndicator(bars),
                new LowPriceIndicator(bars));
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(0, explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new MedianPriceIndicator(
                BinaryOperationIndicator.product(new HighPriceIndicator(bars), 2), new LowPriceIndicator(bars)));
        assertJsonRoundTrip(explicit);
    }
}
