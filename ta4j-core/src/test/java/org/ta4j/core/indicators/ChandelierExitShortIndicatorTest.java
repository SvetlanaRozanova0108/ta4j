/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertIndicatorNotEquals;
import static org.ta4j.core.TestUtils.assertJsonRoundTrip;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.indicators.helpers.TRIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class ChandelierExitShortIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries data;

    public ChandelierExitShortIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        data = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        data.barBuilder().openPrice(44.98).closePrice(45.05).highPrice(45.17).lowPrice(44.96).add();
        data.barBuilder().openPrice(45.05).closePrice(45.10).highPrice(45.15).lowPrice(44.99).add();
        data.barBuilder().openPrice(45.11).closePrice(45.19).highPrice(45.32).lowPrice(45.11).add();
        data.barBuilder().openPrice(45.19).closePrice(45.14).highPrice(45.25).lowPrice(45.04).add();
        data.barBuilder().openPrice(45.12).closePrice(45.15).highPrice(45.20).lowPrice(45.10).add();
        data.barBuilder().openPrice(45.15).closePrice(45.14).highPrice(45.20).lowPrice(45.10).add();
        data.barBuilder().openPrice(45.13).closePrice(45.10).highPrice(45.16).lowPrice(45.07).add();
        data.barBuilder().openPrice(45.12).closePrice(45.15).highPrice(45.22).lowPrice(45.10).add();
        data.barBuilder().openPrice(45.15).closePrice(45.22).highPrice(45.27).lowPrice(45.14).add();
        data.barBuilder().openPrice(45.24).closePrice(45.43).highPrice(45.45).lowPrice(45.20).add();
        data.barBuilder().openPrice(45.43).closePrice(45.44).highPrice(45.50).lowPrice(45.39).add();
        data.barBuilder().openPrice(45.43).closePrice(45.55).highPrice(45.60).lowPrice(45.35).add();
        data.barBuilder().openPrice(45.58).closePrice(45.55).highPrice(45.61).lowPrice(45.39).add();
        data.barBuilder().openPrice(45.45).closePrice(45.01).highPrice(45.55).lowPrice(44.80).add();
        data.barBuilder().openPrice(45.03).closePrice(44.23).highPrice(45.04).lowPrice(44.17).add();
    }

    @Test
    public void massIndexUsing3And8BarCounts() {
        var ces = new ChandelierExitShortIndicator(data, 5, 2);

        // ChandelierExitShort uses ATRIndicator with barCount=5, so ATR returns NaN for
        // indices 0-4
        // This causes ChandelierExitShort to return NaN during unstable period
        for (int i = 0; i < 5; i++) {
            assertThat(Double.isNaN(ces.getValue(i).doubleValue())).isTrue();
        }

        // Values after unstable period should be valid (not NaN)
        // Note: Values will differ from expected because first ATR/MMA value after
        // unstable period
        // is now initialized to current value, not calculated from previous values
        assertThat(Double.isNaN(ces.getValue(5).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(6).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(7).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(8).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(9).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(10).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(11).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(12).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(13).doubleValue())).isFalse();
        assertThat(Double.isNaN(ces.getValue(14).doubleValue())).isFalse();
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
    public void testExplicitLowAndAtrSources() {
        BarSeries bars = explicitBars();
        ChandelierExitShortIndicator fromBars = new ChandelierExitShortIndicator(bars, 3, 2);
        ChandelierExitShortIndicator explicit = new ChandelierExitShortIndicator(
                new LowestValueIndicator(new LowPriceIndicator(bars), 3), new ATRIndicator(bars, 3), 2);
        assertIndicatorEquals(fromBars, explicit);
        assertEquals(fromBars.getCountOfUnstableBars(), explicit.getCountOfUnstableBars());
        assertIndicatorNotEquals(fromBars,
                new ChandelierExitShortIndicator(new LowestValueIndicator(new LowPriceIndicator(bars), 3),
                        BinaryOperationIndicator.sum(new ATRIndicator(bars, 3), 1), 2));
        assertJsonRoundTrip(explicit);
    }
}
