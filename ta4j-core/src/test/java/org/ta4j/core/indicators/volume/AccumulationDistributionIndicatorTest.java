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

public class AccumulationDistributionIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    public AccumulationDistributionIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Test
    public void accumulationDistribution() {
        var series = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        series.barBuilder().closePrice(10d).highPrice(12d).lowPrice(8d).volume(200d).add(); // 2-2 * 200 / 4
        series.barBuilder().closePrice(8d).highPrice(10d).lowPrice(7d).volume(100d).add(); // 1-2 *100 / 3
        series.barBuilder().closePrice(9d).highPrice(15d).lowPrice(6d).volume(300d).add(); // 3-6 *300 /9
        series.barBuilder().closePrice(20d).highPrice(40d).lowPrice(5d).volume(50d).add(); // 15-20 *50 / 35
        series.barBuilder().closePrice(30d).highPrice(30d).lowPrice(3d).volume(600d).add(); // 27-0 *600 /27

        var ac = new AccumulationDistributionIndicator(series);
        assertNumEquals(0, ac.getValue(0));
        assertNumEquals(-100d / 3, ac.getValue(1));
        assertNumEquals(-100d - (100d / 3), ac.getValue(2));
        assertNumEquals((-250d / 35) + (-100d - (100d / 3)), ac.getValue(3));
        assertNumEquals(600d + ((-250d / 35) + (-100d - (100d / 3))), ac.getValue(4));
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
        AccumulationDistributionIndicator fromBars = new AccumulationDistributionIndicator(bars);
        AccumulationDistributionIndicator explicit = new AccumulationDistributionIndicator(
                new CloseLocationValueIndicator(bars), new VolumeIndicator(bars));
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(fromBars.getCountOfUnstableBars(), explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars, new AccumulationDistributionIndicator(new CloseLocationValueIndicator(bars),
                BinaryOperationIndicator.product(new VolumeIndicator(bars), 2)));
        assertJsonRoundTrip(explicit);
    }
}
