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
import org.ta4j.core.indicators.helpers.MedianPriceIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class AccelerationDecelerationIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries series;

    public AccelerationDecelerationIndicatorTest(NumFactory numFunction) {
        super(numFunction);
    }

    @Before
    public void setUp() {
        series = new MockBarSeriesBuilder().build();

        series.barBuilder().openPrice(0).closePrice(0).highPrice(16).lowPrice(8).add();
        series.barBuilder().openPrice(0).closePrice(0).highPrice(12).lowPrice(6).add();
        series.barBuilder().openPrice(0).closePrice(0).highPrice(18).lowPrice(14).add();
        series.barBuilder().openPrice(0).closePrice(0).highPrice(10).lowPrice(6).add();
        series.barBuilder().openPrice(0).closePrice(0).highPrice(8).lowPrice(4).add();
    }

    @Test
    public void calculateWithSma2AndSma3() {
        var acceleration = new AccelerationDecelerationIndicator(series, 2, 3);

        assertNumEquals(0, acceleration.getValue(0));
        assertNumEquals(0, acceleration.getValue(1));
        assertNumEquals(0.08333333333, acceleration.getValue(2));
        assertNumEquals(0.41666666666, acceleration.getValue(3));
        assertNumEquals(-2, acceleration.getValue(4));
    }

    @Test
    public void withSma1AndSma2() {
        var acceleration = new AccelerationDecelerationIndicator(series, 1, 2);

        assertNumEquals(0, acceleration.getValue(0));
        assertNumEquals(0, acceleration.getValue(1));
        assertNumEquals(0, acceleration.getValue(2));
        assertNumEquals(0, acceleration.getValue(3));
        assertNumEquals(0, acceleration.getValue(4));
    }

    @Test
    public void withSmaDefault() {
        var acceleration = new AccelerationDecelerationIndicator(series);

        assertNumEquals(0, acceleration.getValue(0));
        assertNumEquals(0, acceleration.getValue(1));
        assertNumEquals(0, acceleration.getValue(2));
        assertNumEquals(0, acceleration.getValue(3));
        assertNumEquals(0, acceleration.getValue(4));
    }

    @Test
    public void explicitMedianPriceMatchesBarSeriesConstructor() {
        assertIndicatorEquals(new AccelerationDecelerationIndicator(series, 2, 3),
                new AccelerationDecelerationIndicator(new MedianPriceIndicator(series), 2, 3));
        assertIndicatorEquals(new AccelerationDecelerationIndicator(series),
                new AccelerationDecelerationIndicator(new MedianPriceIndicator(series)));
    }

    @Test
    public void explicitSourceIsUsedForTheCalculation() {
        // all closes of the fixture are 0, hence the oscillator over the closes is 0
        var fromClose = new AccelerationDecelerationIndicator(new ClosePriceIndicator(series), 2, 3);
        var fromMedianPrice = new AccelerationDecelerationIndicator(new MedianPriceIndicator(series), 2, 3);

        assertNumEquals(0, fromClose.getValue(4));
        assertNumEquals(-2, fromMedianPrice.getValue(4));
        assertIndicatorNotEquals(fromClose, fromMedianPrice);
    }

    @Test
    public void serializationRoundTripKeepsSourceAndPeriods() {
        assertJsonRoundTrip(new AccelerationDecelerationIndicator(series));
        assertJsonRoundTrip(new AccelerationDecelerationIndicator(series, 2, 3));
        assertJsonRoundTrip(new AccelerationDecelerationIndicator(new ClosePriceIndicator(series), 2, 3));
    }

    @Test
    public void unstableBarsAccountForTheInput() {
        var closeInput = new ClosePriceIndicator(series);
        var rsiInput = new RSIIndicator(closeInput, 3);
        var fromClose = new AccelerationDecelerationIndicator(closeInput, 2, 3);
        var fromRsi = new AccelerationDecelerationIndicator(rsiInput, 2, 3);

        assertEquals(3, fromClose.getCountOfUnstableBars());
        assertEquals(fromClose.getCountOfUnstableBars() + rsiInput.getCountOfUnstableBars(),
                fromRsi.getCountOfUnstableBars());
    }
}
