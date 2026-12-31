/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.ichimoku;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.NaN;
import org.ta4j.core.num.Num;

/**
 * Ichimoku clouds: Senkou Span B (Leading Span B) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuSenkouSpanBIndicator extends CachedIndicator<Num> {

    /** Ichimoku avg line indicator. */
    private final Indicator<Num> lineIndicator;

    /** Displacement on the chart (usually 26). */
    private final int offset;

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param series the bar series
     */
    public IchimokuSenkouSpanBIndicator(BarSeries series) {
        this(series, 52, 26);
    }

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame of the leading line
     */
    public IchimokuSenkouSpanBIndicator(BarSeries series, int barCount) {
        this(series, barCount, 26);
    }

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame of the leading line
     * @param offset   the number of bars the line is displaced by
     */
    public IchimokuSenkouSpanBIndicator(BarSeries series, int barCount, int offset) {
        this(new IchimokuLineIndicator(series, barCount), offset);
    }

    /**
     * Constructor with any high and low source, i.e. the same leading span
     * calculated from another pair of series.
     *
     * @param highPrice the high series
     * @param lowPrice  the low series
     * @param barCount  the time frame of the leading line
     * @param offset    the number of bars the line is displaced by
     * @since 0.22.3
     */
    public IchimokuSenkouSpanBIndicator(Indicator<Num> highPrice, Indicator<Num> lowPrice, int barCount, int offset) {
        this(new IchimokuLineIndicator(highPrice, lowPrice, barCount), offset);
    }

    /**
     * Constructor with any leading line source.
     *
     * @param lineIndicator the leading line series
     * @param offset        the number of bars the line is displaced by
     * @since 0.22.3
     */
    public IchimokuSenkouSpanBIndicator(Indicator<Num> lineIndicator, int offset) {
        super(lineIndicator);
        this.lineIndicator = lineIndicator;
        this.offset = offset;
    }

    @Override
    protected Num calculate(int index) {
        int spanIndex = index - offset + 1;
        if (spanIndex >= getBarSeries().getBeginIndex()) {
            return lineIndicator.getValue(spanIndex);
        } else {
            return NaN.NaN;
        }
    }

    @Override
    public int getCountOfUnstableBars() {
        return lineIndicator.getCountOfUnstableBars() + offset - 1;
    }
}
