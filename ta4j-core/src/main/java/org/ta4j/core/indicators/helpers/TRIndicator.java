/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

import static org.ta4j.core.num.NaN.NaN;

/**
 * True range indicator.
 *
 * <pre>
 * TrueRange = MAX(high - low, high - previousClose, previousClose - low)
 * </pre>
 */
public class TRIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPrice;
    private final Indicator<Num> lowPrice;
    private final Indicator<Num> closePrice;

    /**
     * Constructor, using the bar prices of the series.
     *
     * @param series the bar series
     */
    public TRIndicator(BarSeries series) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series), new ClosePriceIndicator(series));
    }

    /**
     * Constructor with any high, low and close source, i.e. the same true range
     * calculated from another set of series.
     *
     * @param highPrice  the high series
     * @param lowPrice   the low series
     * @param closePrice the close series, the previous value of which is used
     * @since 0.22.3
     */
    public TRIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, Indicator<Num> closePrice) {
        super(closePrice);
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.closePrice = closePrice;
    }

    @Override
    protected Num calculate(int index) {
        Num high = highPrice.getValue(index);
        Num low = lowPrice.getValue(index);
        if (Num.isNaNOrNull(high) || Num.isNaNOrNull(low)) {
            return NaN;
        }
        Num hl = high.minus(low);

        if (index == 0) {
            return hl.abs();
        }

        Num previousClose = closePrice.getValue(index - 1);
        if (Num.isNaNOrNull(previousClose)) {
            return NaN;
        }
        Num hc = high.minus(previousClose);
        Num cl = previousClose.minus(low);
        return hl.abs().max(hc.abs()).max(cl.abs());

    }

    /** @return the unstable count of the slowest of the three sources */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(highPrice.getCountOfUnstableBars(),
                Math.max(lowPrice.getCountOfUnstableBars(), closePrice.getCountOfUnstableBars()));
    }
}
