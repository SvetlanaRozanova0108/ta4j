/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.donchian;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.num.Num;

/**
 * * https://www.investopedia.com/terms/d/donchianchannels.asp
 */
public class DonchianChannelUpperIndicator extends CachedIndicator<Num> {

    private final int barCount;
    private final Indicator<Num> highPrice;
    private final transient HighestValueIndicator highestPrice;

    /**
     * Constructor, using the high prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public DonchianChannelUpperIndicator(BarSeries series, int barCount) {
        this(new HighPriceIndicator(series), barCount);
    }

    /**
     * Constructor with any high price source, i.e. the same highest value
     * calculated from another series.
     *
     * @param highPrice the high price series
     * @param barCount  the time frame
     * @since 0.22.3
     */
    public DonchianChannelUpperIndicator(Indicator<Num> highPrice, int barCount) {
        super(highPrice);
        this.barCount = barCount;
        this.highPrice = highPrice;
        this.highestPrice = new HighestValueIndicator(highPrice, barCount);
    }

    @Override
    protected Num calculate(int index) {
        return this.highestPrice.getValue(index);
    }

    @Override
    public int getCountOfUnstableBars() {
        return highestPrice.getCountOfUnstableBars();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "barCount: " + barCount;
    }
}
