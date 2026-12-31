/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

/**
 * Typical price indicator.
 *
 * <p>
 * Returns the typical price of a bar using the following formula:
 *
 * <pre>
 * TypicalPrice = (highPrice + lowPrice + closePrice) / 3
 * </pre>
 */
public class TypicalPriceIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPrice;
    private final Indicator<Num> lowPrice;
    private final Indicator<Num> closePrice;

    /**
     * Constructor, using the bar prices of the series.
     *
     * @param series the bar series
     */
    public TypicalPriceIndicator(BarSeries series) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series), new ClosePriceIndicator(series));
    }

    /**
     * Constructor with any three series, i.e. the same calculation applied to
     * another high, low and close source.
     *
     * @param highPrice  the high series
     * @param lowPrice   the low series
     * @param closePrice the close series
     * @since 0.22.3
     */
    public TypicalPriceIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, Indicator<Num> closePrice) {
        super(closePrice);
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.closePrice = closePrice;
    }

    @Override
    protected Num calculate(int index) {
        final Num high = highPrice.getValue(index);
        final Num low = lowPrice.getValue(index);
        final Num close = closePrice.getValue(index);
        return high.plus(low).plus(close).dividedBy(getBarSeries().numFactory().three());
    }

    /** @return the unstable count of the slowest of the three sources */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(highPrice.getCountOfUnstableBars(),
                Math.max(lowPrice.getCountOfUnstableBars(), closePrice.getCountOfUnstableBars()));
    }
}
