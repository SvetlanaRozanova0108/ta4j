/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.averages.SMAIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.statistics.MeanDeviationIndicator;
import org.ta4j.core.num.Num;

/**
 * Commodity Channel Index (CCI) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:commodity_channel_in">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:commodity_channel_in</a>
 */
public class CCIIndicator extends CachedIndicator<Num> {

    private final Num factor;
    private final Indicator<Num> priceIndicator;
    private final SMAIndicator smaInd;
    private final MeanDeviationIndicator meanDeviationInd;
    private final int barCount;

    /**
     * Constructor, using the {@link TypicalPriceIndicator} of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame (normally 20)
     */
    public CCIIndicator(BarSeries series, int barCount) {
        this(new TypicalPriceIndicator(series), barCount);
    }

    /**
     * Constructor, using any price source. The classic CCI uses
     * {@link TypicalPriceIndicator}, any other series applies the same calculation
     * to it (e.g. {@code new CCIIndicator(new ClosePriceIndicator(series), 20)}).
     *
     * @param priceIndicator the series the index is calculated from
     * @param barCount       the time frame (normally 20)
     * @since 0.22.3
     */
    public CCIIndicator(Indicator<Num> priceIndicator, int barCount) {
        super(priceIndicator);
        this.factor = priceIndicator.getBarSeries().numFactory().numOf(0.015);
        this.priceIndicator = priceIndicator;
        this.smaInd = new SMAIndicator(priceIndicator, barCount);
        this.meanDeviationInd = new MeanDeviationIndicator(priceIndicator, barCount);
        this.barCount = barCount;
    }

    @Override
    protected Num calculate(int index) {
        final Num price = priceIndicator.getValue(index);
        final Num priceAvg = smaInd.getValue(index);
        final Num meanDeviation = meanDeviationInd.getValue(index);
        if (meanDeviation.isZero()) {
            return getBarSeries().numFactory().zero();
        }
        return (price.minus(priceAvg)).dividedBy(meanDeviation.multipliedBy(factor));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(smaInd.getCountOfUnstableBars(), meanDeviationInd.getCountOfUnstableBars());
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
