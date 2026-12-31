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
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.mocks.MockBarSeriesBuilder;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class StochasticOscillatorKIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries data;

    public StochasticOscillatorKIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        data = new MockBarSeriesBuilder().withNumFactory(numFactory).build();

        data.barBuilder().openPrice(44.98).closePrice(119.13).highPrice(119.50).lowPrice(116.00).add();
        data.barBuilder().openPrice(45.05).closePrice(116.75).highPrice(119.94).lowPrice(116.00).add();
        data.barBuilder().openPrice(45.11).closePrice(113.50).highPrice(118.44).lowPrice(111.63).add();
        data.barBuilder().openPrice(45.19).closePrice(111.56).highPrice(114.19).lowPrice(110.06).add();
        data.barBuilder().openPrice(45.12).closePrice(112.25).highPrice(112.81).lowPrice(109.63).add();
        data.barBuilder().openPrice(45.15).closePrice(110.00).highPrice(113.44).lowPrice(109.13).add();
        data.barBuilder().openPrice(45.13).closePrice(113.50).highPrice(115.81).lowPrice(110.38).add();
        data.barBuilder().openPrice(45.12).closePrice(117.13).highPrice(117.50).lowPrice(114.06).add();
        data.barBuilder().openPrice(45.15).closePrice(115.63).highPrice(118.44).lowPrice(114.81).add();
        data.barBuilder().openPrice(45.24).closePrice(114.13).highPrice(116.88).lowPrice(113.13).add();
        data.barBuilder().openPrice(45.43).closePrice(118.81).highPrice(119.00).lowPrice(116.19).add();
        data.barBuilder().openPrice(45.43).closePrice(117.38).highPrice(119.75).lowPrice(117.00).add();
        data.barBuilder().openPrice(45.58).closePrice(119.13).highPrice(119.13).lowPrice(116.88).add();
        data.barBuilder().openPrice(45.58).closePrice(115.38).highPrice(119.44).lowPrice(114.56).add();

    }

    @Test
    public void stochasticOscilatorKParam14() {

        var sof = new StochasticOscillatorKIndicator(data, 14);

        assertNumEquals(313 / 3.5, sof.getValue(0));
        assertNumEquals(1000 / 10.81, sof.getValue(12));
        assertNumEquals(57.8168, sof.getValue(13));
    }

    @Test
    public void explicitClosePriceMatchesBarSeriesConstructor() {
        var fromSeries = new StochasticOscillatorKIndicator(data, 14);
        var fromClose = new StochasticOscillatorKIndicator(new ClosePriceIndicator(data), 14);

        assertEquals(fromSeries.getCountOfUnstableBars(), fromClose.getCountOfUnstableBars());
        assertIndicatorEquals(fromSeries, fromClose);
        assertNumEquals(57.8168, fromClose.getValue(13));
    }

    @Test
    public void explicitSourceIsUsedAgainstTheBarSeriesExtremes() {
        var fromTypicalPrice = new StochasticOscillatorKIndicator(new TypicalPriceIndicator(data), 14);
        var withExplicitExtremes = new StochasticOscillatorKIndicator(new TypicalPriceIndicator(data), 14,
                new HighPriceIndicator(data), new LowPriceIndicator(data));

        assertIndicatorEquals(withExplicitExtremes, fromTypicalPrice);
        assertIndicatorNotEquals(new StochasticOscillatorKIndicator(new ClosePriceIndicator(data), 14),
                fromTypicalPrice);
    }

    @Test
    public void serializationRoundTripKeepsTheSource() {
        assertJsonRoundTrip(new StochasticOscillatorKIndicator(data, 14));
        assertJsonRoundTrip(new StochasticOscillatorKIndicator(new TypicalPriceIndicator(data), 14));
    }

    @Test
    public void unstableBarsAccountForTheInput() {
        var closeInput = new ClosePriceIndicator(data);
        var rsiInput = new RSIIndicator(closeInput, 4);

        assertEquals(13, new StochasticOscillatorKIndicator(closeInput, 14).getCountOfUnstableBars());
        assertEquals(13 + rsiInput.getCountOfUnstableBars(),
                new StochasticOscillatorKIndicator(rsiInput, 14).getCountOfUnstableBars());
    }
}
