/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.adx;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.num.Num;

/**
 * +DM indicator.
 *
 * <p>
 * Part of the Directional Movement System.
 */
public class PlusDMIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPrice;
    private final Indicator<Num> lowPrice;

    /**
     * Constructor, using the bar prices of the series.
     *
     * @param series the bar series
     */
    public PlusDMIndicator(BarSeries series) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series));
    }

    /**
     * Constructor with any high and low source, i.e. the same movement calculated
     * from another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @since 0.22.3
     */
    public PlusDMIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice) {
        super(highPrice);
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
    }

    @Override
    protected Num calculate(int index) {
        final var numFactory = getBarSeries().numFactory();
        if (index == 0) {
            return numFactory.zero();
        }
        final Num previousHighPrice = highPrice.getValue(index - 1);
        final Num previousLowPrice = lowPrice.getValue(index - 1);

        final Num upMove = highPrice.getValue(index).minus(previousHighPrice);
        final Num downMove = previousLowPrice.minus(lowPrice.getValue(index));
        if (upMove.isGreaterThan(downMove) && upMove.isGreaterThan(numFactory.zero())) {
            return upMove;
        } else {
            return numFactory.zero();
        }
    }

    /** @return the unstable count of the slowest source plus the previous bar */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(highPrice.getCountOfUnstableBars(), lowPrice.getCountOfUnstableBars()) + 1;
    }
}
