/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.ichimoku;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.num.Num;

/**
 * An abstract class for Ichimoku clouds indicators.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuLineIndicator extends CachedIndicator<Num> {

    /** The high prices the period high is taken from. */
    private final Indicator<Num> highPrice;

    /** The low prices the period low is taken from. */
    private final Indicator<Num> lowPrice;

    /** The time frame of the two period extremes. */
    private final int barCount;

    /** The period high. */
    private final transient Indicator<Num> periodHigh;

    /** The period low. */
    private final transient Indicator<Num> periodLow;

    /**
     * Constructor, using the high and low prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public IchimokuLineIndicator(BarSeries series, int barCount) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series), barCount);
    }

    /**
     * Constructor with any high and low source, i.e. the same line calculated from
     * another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @param barCount  the time frame
     * @since 0.22.3
     */
    public IchimokuLineIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, int barCount) {
        super(highPrice);
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.barCount = barCount;
        this.periodHigh = new HighestValueIndicator(highPrice, barCount);
        this.periodLow = new LowestValueIndicator(lowPrice, barCount);
    }

    @Override
    protected Num calculate(int index) {
        return periodHigh.getValue(index)
                .plus(periodLow.getValue(index))
                .dividedBy(getBarSeries().numFactory().numOf(2));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(periodHigh.getCountOfUnstableBars(), periodLow.getCountOfUnstableBars());
    }
}
