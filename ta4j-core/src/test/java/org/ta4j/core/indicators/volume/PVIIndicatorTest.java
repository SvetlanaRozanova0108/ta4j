/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;
import static org.ta4j.core.TestUtils.assertNumEquals;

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

public class PVIIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    public PVIIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Test
    public void getValue() {

        var series = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        series.barBuilder().closePrice(1355.69).volume(2739.55).add();
        series.barBuilder().closePrice(1325.51).volume(3119.46).add();
        series.barBuilder().closePrice(1335.02).volume(3466.88).add();
        series.barBuilder().closePrice(1313.72).volume(2577.12).add();
        series.barBuilder().closePrice(1319.99).volume(2480.45).add();
        series.barBuilder().closePrice(1331.85).volume(2329.79).add();
        series.barBuilder().closePrice(1329.04).volume(2793.07).add();
        series.barBuilder().closePrice(1362.16).volume(3378.78).add();
        series.barBuilder().closePrice(1365.51).volume(2417.59).add();
        series.barBuilder().closePrice(1374.02).volume(1442.81).add();

        var pvi = new PVIIndicator(series);
        assertNumEquals(1000, pvi.getValue(0));
        assertNumEquals(977.7383, pvi.getValue(1));
        assertNumEquals(984.7532, pvi.getValue(2));
        assertNumEquals(984.7532, pvi.getValue(3));
        assertNumEquals(984.7532, pvi.getValue(4));
        assertNumEquals(984.7532, pvi.getValue(5));
        assertNumEquals(982.6755, pvi.getValue(6));
        assertNumEquals(1007.164, pvi.getValue(7));
        assertNumEquals(1007.164, pvi.getValue(8));
        assertNumEquals(1007.164, pvi.getValue(9));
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
        PVIIndicator fromBars = new PVIIndicator(bars);
        PVIIndicator explicit = new PVIIndicator(new ClosePriceIndicator(bars), new VolumeIndicator(bars));
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(fromBars.getCountOfUnstableBars(), explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new PVIIndicator(
                BinaryOperationIndicator.sum(new ClosePriceIndicator(bars), 1), new VolumeIndicator(bars)));
        assertJsonRoundTrip(explicit);
    }
}
