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
import org.ta4j.core.Bar;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class TypicalPriceIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private TypicalPriceIndicator typicalPriceIndicator;

    private BarSeries barSeries;

    public TypicalPriceIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        barSeries = new MockBarSeriesBuilder().withNumFactory(numFactory).withDefaultData().build();
        typicalPriceIndicator = new TypicalPriceIndicator(barSeries);
    }

    @Test
    public void indicatorShouldRetrieveBarHighPrice() {
        for (int i = 0; i < 10; i++) {
            Bar bar = barSeries.getBar(i);
            Num typicalPrice = bar.getHighPrice().plus(bar.getLowPrice()).plus(bar.getClosePrice()).dividedBy(numOf(3));
            assertEquals(typicalPrice, typicalPriceIndicator.getValue(i));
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
        TypicalPriceIndicator fromBars = new TypicalPriceIndicator(bars);
        TypicalPriceIndicator explicit = new TypicalPriceIndicator(new HighPriceIndicator(bars),
                new LowPriceIndicator(bars), new ClosePriceIndicator(bars));
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(0, explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars,
                new TypicalPriceIndicator(BinaryOperationIndicator.product(new HighPriceIndicator(bars), 2),
                        new LowPriceIndicator(bars), new ClosePriceIndicator(bars)));
        assertJsonRoundTrip(explicit);
    }
}
