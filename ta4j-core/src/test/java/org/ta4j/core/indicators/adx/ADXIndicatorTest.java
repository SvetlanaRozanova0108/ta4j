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
import org.ta4j.core.ExternalIndicatorTest;
import org.ta4j.core.Indicator;
import org.ta4j.core.TestUtils;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.XLSIndicatorTest;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class ADXIndicatorTest extends AbstractIndicatorTest<BarSeries, Num> {

    private final ExternalIndicatorTest xls;

    public ADXIndicatorTest(NumFactory numFactory) {
        super((data, params) -> new ADXIndicator(data, (int) params[0], (int) params[1]), numFactory);
        xls = new XLSIndicatorTest(this.getClass(), "ADX.xls", 15, this.numFactory);
    }

    @Test
    public void externalData() throws Exception {
        BarSeries series = xls.getSeries();
        Indicator<Num> actualIndicator;

        actualIndicator = getIndicator(series, 1, 1);
        assertEquals(3, actualIndicator.getCountOfUnstableBars());
        assertEquals(100.0, actualIndicator.getValue(actualIndicator.getBarSeries().getEndIndex()).doubleValue(),
                TestUtils.GENERAL_OFFSET);

        actualIndicator = getIndicator(series, 3, 2);
        assertEquals(6, actualIndicator.getCountOfUnstableBars());
        assertEquals(12.1330, actualIndicator.getValue(actualIndicator.getBarSeries().getEndIndex()).doubleValue(),
                TestUtils.GENERAL_OFFSET);

        actualIndicator = getIndicator(series, 13, 8);
        assertEquals(22, actualIndicator.getCountOfUnstableBars());
        assertEquals(7.3884, actualIndicator.getValue(actualIndicator.getBarSeries().getEndIndex()).doubleValue(),
                TestUtils.GENERAL_OFFSET);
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
        ADXIndicator fromBars = new ADXIndicator(bars, 1, 1);
        ADXIndicator explicit = new ADXIndicator(plusDI, minusDI, 1);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(Math.max(plusDI.getCountOfUnstableBars(), minusDI.getCountOfUnstableBars()) + 1,
                explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new ADXIndicator(BinaryOperationIndicator.sum(plusDI, 1), minusDI, 1));
        assertJsonRoundTrip(explicit);
    }
}
