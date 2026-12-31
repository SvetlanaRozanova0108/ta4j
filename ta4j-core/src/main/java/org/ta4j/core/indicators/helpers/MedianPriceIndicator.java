/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

/**
 * Average high-low indicator.
 *
 * <p>
 * Returns the median price of a bar using the following formula:
 *
 * <pre>
 * MedianPrice = (highPrice + lowPrice) / 2
 * </pre>
 */
public class MedianPriceIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPrice;
    private final Indicator<Num> lowPrice;

    /**
     * Constructor, using the high and low prices of the bar series.
     *
     * @param series the bar series
     */
    public MedianPriceIndicator(BarSeries series) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series));
    }

    /**
     * Constructor with any high and low source, i.e. the same average calculated
     * from another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @since 0.22.3
     */
    public MedianPriceIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice) {
        super(highPrice);
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
    }

    @Override
    protected Num calculate(int index) {
        return highPrice.getValue(index).plus(lowPrice.getValue(index)).dividedBy(getBarSeries().numFactory().two());
    }

    /** @return the unstable count of the slowest of the two sources */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(highPrice.getCountOfUnstableBars(), lowPrice.getCountOfUnstableBars());
    }
}
