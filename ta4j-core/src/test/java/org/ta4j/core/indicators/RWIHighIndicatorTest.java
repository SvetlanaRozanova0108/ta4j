/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;

import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.ExternalIndicatorTest;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

/**
 * Testing the RWIHighIndicator
 */
public class RWIHighIndicatorTest extends AbstractIndicatorTest<BarSeries, Num> {

    /**
     * TODO: Just graphically Excel-Sheet validation with hard coded results. Excel
     * formula needed
     */
    private final ExternalIndicatorTest xls;

    public RWIHighIndicatorTest(NumFactory numFactory) {
        super((data, params) -> new RWIHighIndicator(data, (int) params[0]), numFactory);
        xls = new XLSIndicatorTest(this.getClass(), "RWIHL.xls", 8, numFactory);
    }

    @Test
    public void randomWalkIndexHigh() throws Exception {
        BarSeries series = xls.getSeries();
        RWIHighIndicator rwih = (RWIHighIndicator) getIndicator(series, 20);
        assertIndicatorEquals(getIndicator(series, 20), rwih);
    }

    @Test
    public void explicitHighPriceMatchesBarSeriesConstructor() {
        BarSeries bars = mixedBars();
        var fromSeries = new RWIHighIndicator(bars, 3);
        var fromHighPrice = new RWIHighIndicator(new HighPriceIndicator(bars), 3);

        assertEquals(fromSeries.getCountOfUnstableBars(), fromHighPrice.getCountOfUnstableBars());
        assertIndicatorEquals(fromSeries, fromHighPrice);
    }

    @Test
    public void explicitSourceIsUsedForTheCalculation() {
        BarSeries bars = mixedBars();
        assertIndicatorNotEquals(new RWIHighIndicator(new ClosePriceIndicator(bars), 3),
                new RWIHighIndicator(new HighPriceIndicator(bars), 3));
    }

    @Test
    public void unstableBarsAccountForTheInput() {
        BarSeries bars = mixedBars();
        var rsiInput = new RSIIndicator(new ClosePriceIndicator(bars), 6);

        assertEquals(3, new RWIHighIndicator(new HighPriceIndicator(bars), 3).getCountOfUnstableBars());
        assertEquals(rsiInput.getCountOfUnstableBars(), new RWIHighIndicator(rsiInput, 3).getCountOfUnstableBars());
    }

    @Test
    public void serializationRoundTripKeepsTheSource() {
        BarSeries bars = mixedBars();
        assertJsonRoundTrip(new RWIHighIndicator(bars, 3));
        assertJsonRoundTrip(new RWIHighIndicator(new HighPriceIndicator(bars), 3));
    }

    /**
     * Bars whose high price differs from the close price, i.e. a source that
     * distinguishes the constructors.
     */
    private BarSeries mixedBars() {
        BarSeries bars = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        bars.barBuilder().openPrice(10).highPrice(12).lowPrice(9).closePrice(11).add();
        bars.barBuilder().openPrice(11).highPrice(15).lowPrice(10).closePrice(14).add();
        bars.barBuilder().openPrice(14).highPrice(16).lowPrice(11).closePrice(12).add();
        bars.barBuilder().openPrice(12).highPrice(14).lowPrice(10).closePrice(13).add();
        bars.barBuilder().openPrice(13).highPrice(17).lowPrice(12).closePrice(16).add();
        bars.barBuilder().openPrice(16).highPrice(18).lowPrice(14).closePrice(17).add();
        bars.barBuilder().openPrice(17).highPrice(19).lowPrice(15).closePrice(18).add();
        bars.barBuilder().openPrice(18).highPrice(20).lowPrice(16).closePrice(19).add();
        return bars;
    }
}
