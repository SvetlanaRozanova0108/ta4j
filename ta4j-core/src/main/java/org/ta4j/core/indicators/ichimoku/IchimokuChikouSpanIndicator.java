/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.ichimoku;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.num.NaN;
import org.ta4j.core.num.Num;

/**
 * Ichimoku clouds: Chikou Span indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuChikouSpanIndicator extends CachedIndicator<Num> {

    /** The close price. */
    private final Indicator<Num> closePriceIndicator;

    /** The time delay. */
    private final int timeDelay;

    /**
     * Constructor, using the close prices of the bar series.
     *
     * @param series the bar series
     */
    public IchimokuChikouSpanIndicator(BarSeries series) {
        this(series, 26);
    }

    /**
     * Constructor, using the close prices of the bar series.
     *
     * @param series    the bar series
     * @param timeDelay the number of bars the close price is taken from
     */
    public IchimokuChikouSpanIndicator(BarSeries series, int timeDelay) {
        this(new ClosePriceIndicator(series), timeDelay);
    }

    /**
     * Constructor with any close price source, i.e. the same lagging span
     * calculated from another series.
     *
     * @param closePriceIndicator the close price series
     * @param timeDelay           the number of bars the close price is taken from
     * @since 0.22.3
     */
    public IchimokuChikouSpanIndicator(Indicator<Num> closePriceIndicator, int timeDelay) {
        super(closePriceIndicator);
        this.closePriceIndicator = closePriceIndicator;
        this.timeDelay = timeDelay;
    }

    @Override
    protected Num calculate(int index) {
        int spanIndex = index + timeDelay;
        if (spanIndex <= getBarSeries().getEndIndex()) {
            return closePriceIndicator.getValue(spanIndex);
        } else {
            return NaN.NaN;
        }
    }

    @Override
    public int getCountOfUnstableBars() {
        return closePriceIndicator.getCountOfUnstableBars();
    }

}
