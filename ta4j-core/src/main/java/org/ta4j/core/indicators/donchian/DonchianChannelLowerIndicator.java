/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.donchian;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.num.Num;

/***
 * https://www.investopedia.com/terms/d/donchianchannels.asp
 */
public class DonchianChannelLowerIndicator extends CachedIndicator<Num> {

    private final int barCount;
    private final Indicator<Num> lowPrice;
    private final transient LowestValueIndicator lowestPrice;

    /**
     * Constructor, using the low prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public DonchianChannelLowerIndicator(BarSeries series, int barCount) {
        this(new LowPriceIndicator(series), barCount);
    }

    /**
     * Constructor with any low price source, i.e. the same lowest value calculated
     * from another series.
     *
     * @param lowPrice the low price series
     * @param barCount the time frame
     * @since 0.22.3
     */
    public DonchianChannelLowerIndicator(Indicator<Num> lowPrice, int barCount) {
        super(lowPrice);
        this.barCount = barCount;
        this.lowPrice = lowPrice;
        this.lowestPrice = new LowestValueIndicator(lowPrice, barCount);
    }

    @Override
    protected Num calculate(int index) {
        return this.lowestPrice.getValue(index);
    }

    @Override
    public int getCountOfUnstableBars() {
        return lowestPrice.getCountOfUnstableBars();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "barCount: " + barCount;
    }
}
