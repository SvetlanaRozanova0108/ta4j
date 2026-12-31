/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.num.Num;

import static org.ta4j.core.num.NaN.NaN;

/**
 * The Chandelier Exit (long) Indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chandelier_exit">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chandelier_exit</a>
 */
public class ChandelierExitLongIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> high;
    private final Indicator<Num> atr;
    private final Num k;

    /**
     * Constructor with:
     *
     * <ul>
     * <li>{@code barCount} = 22
     * <li>{@code k} = 3
     * </ul>
     *
     * @param series the bar series
     */
    public ChandelierExitLongIndicator(BarSeries series) {
        this(series, 22, 3);
    }

    /**
     * Constructor, using the high prices and the average true range of the bar
     * series.
     *
     * @param series   the bar series
     * @param barCount the time frame (usually 22)
     * @param k        the K multiplier for ATR (usually 3.0)
     */
    public ChandelierExitLongIndicator(BarSeries series, int barCount, double k) {
        this(new HighestValueIndicator(new HighPriceIndicator(series), barCount), new ATRIndicator(series, barCount),
                k);
    }

    /**
     * Constructor with any highest high and average true range source, i.e. the
     * same exit line calculated from another pair of series.
     *
     * @param high the highest high series
     * @param atr  the average true range series
     * @param k    the ATR multiplier
     * @since 0.22.3
     */
    public ChandelierExitLongIndicator(Indicator<Num> high, Indicator<Num> atr, double k) {
        super(high);
        this.high = high;
        this.atr = atr;
        this.k = getBarSeries().numFactory().numOf(k);
    }

    @Override
    protected Num calculate(int index) {
        if (index < getCountOfUnstableBars()) {
            return NaN;
        }
        return high.getValue(index).minus(atr.getValue(index).multipliedBy(k));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(high.getCountOfUnstableBars(), atr.getCountOfUnstableBars());
    }
}
