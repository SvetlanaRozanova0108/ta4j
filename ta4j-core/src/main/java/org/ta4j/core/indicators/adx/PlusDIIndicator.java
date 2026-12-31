/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.adx;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.ATRIndicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.averages.MMAIndicator;
import org.ta4j.core.num.Num;

/**
 * +DI indicator.
 *
 * <p>
 * Part of the Directional Movement System.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:average_directional_index_adx">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:average_directional_index_adx</a>
 * @see <a href=
 *      "https://www.investopedia.com/terms/a/adx.asp">https://www.investopedia.com/terms/a/adx.asp</a>
 */
public class PlusDIIndicator extends CachedIndicator<Num> {

    private final int barCount;
    private final Indicator<Num> atrIndicator;
    private final Indicator<Num> plusDMIndicator;
    private final transient MMAIndicator avgPlusDMIndicator;

    /**
     * Constructor, using the bar prices of the series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public PlusDIIndicator(BarSeries series, int barCount) {
        this(new ATRIndicator(series, barCount), new PlusDMIndicator(series), barCount);
    }

    /**
     * Constructor with any average true range and directional movement source, i.e.
     * the same index calculated from another pair of series.
     *
     * @param atrIndicator    the smoothed true range series, i.e. an ATR
     * @param plusDMIndicator the {@code +DM} series
     * @param barCount        the time frame of the movement average
     * @since 0.22.3
     */
    public PlusDIIndicator(Indicator<Num> atrIndicator, Indicator<Num> plusDMIndicator, int barCount) {
        super(plusDMIndicator);
        this.barCount = barCount;
        this.atrIndicator = atrIndicator;
        this.plusDMIndicator = plusDMIndicator;
        this.avgPlusDMIndicator = new MMAIndicator(plusDMIndicator, barCount);
    }

    @Override
    protected Num calculate(int index) {
        final var atrIndicatorValue = atrIndicator.getValue(index);
        if (atrIndicatorValue.equals(getBarSeries().numFactory().zero())) {
            return getBarSeries().numFactory().zero();
        }

        return avgPlusDMIndicator.getValue(index)
                .dividedBy(atrIndicatorValue)
                .multipliedBy(getBarSeries().numFactory().hundred());
    }

    @Override
    public int getCountOfUnstableBars() {
        int dmUnstableBars = plusDMIndicator.getCountOfUnstableBars() + avgPlusDMIndicator.getCountOfUnstableBars();
        return Math.max(atrIndicator.getCountOfUnstableBars(), dmUnstableBars);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
