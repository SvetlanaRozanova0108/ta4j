/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.ichimoku;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.num.Num;

/**
 * Ichimoku clouds: Tenkan-sen (Conversion line) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuTenkanSenIndicator extends IchimokuLineIndicator {

    /**
     * Constructor with {@code barCount} = 9.
     *
     * @param series the bar series
     */
    public IchimokuTenkanSenIndicator(BarSeries series) {
        this(series, 9);
    }

    /**
     * Constructor, using the high and low prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public IchimokuTenkanSenIndicator(BarSeries series, int barCount) {
        super(series, barCount);
    }

    /**
     * Constructor with any high and low source, i.e. the same conversion line
     * calculated from another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @param barCount  the time frame
     * @since 0.22.3
     */
    public IchimokuTenkanSenIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, int barCount) {
        super(highPrice, lowPrice, barCount);
    }
}
