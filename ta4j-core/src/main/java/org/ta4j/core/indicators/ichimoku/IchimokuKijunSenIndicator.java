/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.ichimoku;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.num.Num;

/**
 * Ichimoku clouds: Kijun-sen (Base line) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuKijunSenIndicator extends IchimokuLineIndicator {

    /**
     * Constructor with {@code barCount} = 26.
     *
     * @param series the bar series
     */
    public IchimokuKijunSenIndicator(BarSeries series) {
        super(series, 26);
    }

    /**
     * Constructor, using the high and low prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public IchimokuKijunSenIndicator(BarSeries series, int barCount) {
        super(series, barCount);
    }

    /**
     * Constructor with any high and low source, i.e. the same base line calculated
     * from another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @param barCount  the time frame
     * @since 0.22.3
     */
    public IchimokuKijunSenIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, int barCount) {
        super(highPrice, lowPrice, barCount);
    }
}
