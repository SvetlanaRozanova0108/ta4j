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

public class PVOIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries barSeries;

    public PVOIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        barSeries = new MockBarSeriesBuilder().withNumFactory(numFactory).build();
        barSeries.barBuilder().closePrice(0).volume(10).add();
        barSeries.barBuilder().closePrice(0).volume(11).add();
        barSeries.barBuilder().closePrice(0).volume(12).add();
        barSeries.barBuilder().closePrice(0).volume(13).add();
        barSeries.barBuilder().closePrice(0).volume(150).add();
        barSeries.barBuilder().closePrice(0).volume(155).add();
        barSeries.barBuilder().closePrice(0).volume(160).add();
    }

    @Test
    public void createPvoIndicator() {
        var pvo = new PVOIndicator(barSeries);
        // PVO uses PPO with shortBarCount=12, longBarCount=26, so unstable period is 26
        // Series only has 7 bars, so all indices (0-6) are in unstable period
        // All values will return NaN because long EMA returns NaN during its unstable
        // period
        for (int i = 0; i < barSeries.getBarCount(); i++) {
            assertThat(Double.isNaN(pvo.getValue(i).doubleValue())).isTrue();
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
    public void testExplicitVolumeSource() {
        BarSeries bars = explicitBars();
        Indicator<Num> volume = new VolumeIndicator(bars);
        assertIndicatorEquals(new PVOIndicator(bars), new PVOIndicator(volume));
        assertIndicatorEquals(new PVOIndicator(bars, 2, 4), new PVOIndicator(volume, 2, 4));
        assertEquals(new PVOIndicator(bars).getCountOfUnstableBars(),
                new PVOIndicator(volume).getCountOfUnstableBars());
        // a shifted volume series is not a scaled one, so the oscillator has to change
        assertIndicatorNotEquals(new PVOIndicator(bars, 2, 4),
                new PVOIndicator(BinaryOperationIndicator.sum(new VolumeIndicator(bars), 100), 2, 4));
        assertJsonRoundTrip(new PVOIndicator(volume, 2, 4));
    }
}
