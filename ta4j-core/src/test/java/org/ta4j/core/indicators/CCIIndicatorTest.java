/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertNumEquals;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class CCIIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private final double[] typicalPrices = new double[] { 23.98, 23.92, 23.79, 23.67, 23.54, 23.36, 23.65, 23.72, 24.16,
            23.91, 23.81, 23.92, 23.74, 24.68, 24.94, 24.93, 25.10, 25.12, 25.20, 25.06, 24.50, 24.31, 24.57, 24.62,
            24.49, 24.37, 24.41, 24.35, 23.75, 24.09 };

    private BarSeries series;

    /**
     * Constructor.
     *
     * @param numFactory
     */
    public CCIIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        series = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        for (var price : typicalPrices) {
            series.barBuilder().openPrice(price).closePrice(price).highPrice(price).lowPrice(price).add();
        }
    }

    @Test
    public void getValueWhenBarCountIs20() {
        var cci = new CCIIndicator(series, 20);

        // Incomplete time frame
        assertNumEquals(0, cci.getValue(0));
        assertNumEquals(-66.6667, cci.getValue(1));
        assertNumEquals(-100d, cci.getValue(2));
        assertNumEquals(14.365, cci.getValue(10));
        assertNumEquals(54.2544, cci.getValue(11));

        // Complete time frame
        double[] results20to30 = { 101.9185, 31.1946, 6.5578, 33.6078, 34.9686, 13.6027, -10.6789, -11.471, -29.2567,
                -128.6, -72.7273 };
        for (int i = 0; i < results20to30.length; i++) {
            assertNumEquals(results20to30[i], cci.getValue(i + 19));
        }
    }

    @Test
    public void explicitTypicalPriceMatchesBarSeriesConstructor() {
        BarSeries mixed = mixedPriceBars();
        var fromSeries = new CCIIndicator(mixed, 3);
        var fromTypicalPrice = new CCIIndicator(new TypicalPriceIndicator(mixed), 3);

        assertEquals(fromSeries.getCountOfUnstableBars(), fromTypicalPrice.getCountOfUnstableBars());
        assertIndicatorEquals(fromSeries, fromTypicalPrice);
    }

    @Test
    public void explicitSourceIsUsedForTheCalculation() {
        BarSeries mixed = mixedPriceBars();
        var fromClose = new CCIIndicator(new ClosePriceIndicator(mixed), 3);
        var fromTypicalPrice = new CCIIndicator(new TypicalPriceIndicator(mixed), 3);

        // closes 11, 14, 12: mean 37/3, mean deviation 10/9, so
        // CCI(2) = (12 - 37/3) / (0.015 * 10/9) = -20
        assertNumEquals(-20d, fromClose.getValue(2));
        // typical prices 32/3, 13, 13: mean 110/9, mean deviation 28/27, so
        // CCI(2) = (13 - 110/9) / (0.015 * 28/27) = 50
        assertNumEquals(50d, fromTypicalPrice.getValue(2));
        assertIndicatorNotEquals(fromClose, fromTypicalPrice);
    }

    @Test
    public void unstableBarsAccountForTheInput() {
        BarSeries mixed = mixedPriceBars();
        var rsiInput = new RSIIndicator(new ClosePriceIndicator(mixed), 5);
        var fromClose = new CCIIndicator(new ClosePriceIndicator(mixed), 3);
        var fromRsi = new CCIIndicator(rsiInput, 3);

        assertEquals(2, fromClose.getCountOfUnstableBars());
        assertEquals(fromClose.getCountOfUnstableBars() + rsiInput.getCountOfUnstableBars(),
                fromRsi.getCountOfUnstableBars());
    }

    @Test
    public void serializationRoundTripKeepsTheSource() {
        BarSeries mixed = mixedPriceBars();
        assertJsonRoundTrip(new CCIIndicator(mixed, 3));
        assertJsonRoundTrip(new CCIIndicator(new ClosePriceIndicator(mixed), 3));
    }

    /**
     * Bars whose typical price differs from the close price, i.e. a source that
     * distinguishes the constructors.
     */
    private BarSeries mixedPriceBars() {
        BarSeries mixed = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        mixed.barBuilder().openPrice(10).highPrice(12).lowPrice(9).closePrice(11).add();
        mixed.barBuilder().openPrice(11).highPrice(15).lowPrice(10).closePrice(14).add();
        mixed.barBuilder().openPrice(14).highPrice(16).lowPrice(11).closePrice(12).add();
        return mixed;
    }
}
