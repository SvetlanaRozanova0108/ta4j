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
 * Ichimoku clouds: Senkou Span A (Leading Span A) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:ichimoku_cloud</a>
 */
public class IchimokuSenkouSpanAIndicator extends CachedIndicator<Num> {

    /** The Tenkan-sen indicator. */
    private final Indicator<Num> conversionLine;

    /** The Kijun-sen indicator. */
    private final Indicator<Num> baseLine;

    /** The cloud offset. */
    private final int offset;

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param series the bar series
     */
    public IchimokuSenkouSpanAIndicator(BarSeries series) {
        this(series, new IchimokuTenkanSenIndicator(series), new IchimokuKijunSenIndicator(series), 26);
    }

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param series                 the bar series
     * @param barCountConversionLine the time frame of the conversion line
     * @param barCountBaseLine       the time frame of the base line
     */
    public IchimokuSenkouSpanAIndicator(BarSeries series, int barCountConversionLine, int barCountBaseLine) {
        this(series, new IchimokuTenkanSenIndicator(series, barCountConversionLine),
                new IchimokuKijunSenIndicator(series, barCountBaseLine), 26);
    }

    /**
     * Constructor with explicit Ichimoku lines.
     *
     * @param series         the bar series
     * @param conversionLine the conversion line
     * @param baseLine       the base line
     * @param offset         the number of bars the span is displaced by
     */
    public IchimokuSenkouSpanAIndicator(BarSeries series, IchimokuTenkanSenIndicator conversionLine,
            IchimokuKijunSenIndicator baseLine, int offset) {
        this(conversionLine, baseLine, offset);
    }

    /**
     * Constructor with any Ichimoku line source, i.e. the same span calculated from
     * another pair of series.
     *
     * @param conversionLine the conversion line series
     * @param baseLine       the base line series
     * @param offset         the number of bars the span is displaced by
     * @since 0.22.3
     */
    public IchimokuSenkouSpanAIndicator(Indicator<Num> conversionLine, Indicator<Num> baseLine, int offset) {
        super(conversionLine);
        this.conversionLine = conversionLine;
        this.baseLine = baseLine;
        this.offset = offset;
    }

    @Override
    protected Num calculate(int index) {
        int spanIndex = index - offset + 1;
        if (spanIndex >= getBarSeries().getBeginIndex()) {
            return conversionLine.getValue(spanIndex)
                    .plus(baseLine.getValue(spanIndex))
                    .dividedBy(getBarSeries().numFactory().two());
        } else {
            return NaN.NaN;
        }
    }

    @Override
    public int getCountOfUnstableBars() {
        int baseUnstableBars = Math.max(conversionLine.getCountOfUnstableBars(), baseLine.getCountOfUnstableBars());
        return baseUnstableBars + offset - 1;
    }
}
