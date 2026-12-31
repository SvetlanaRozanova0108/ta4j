/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.adx;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.averages.MMAIndicator;
import org.ta4j.core.num.Num;

/**
 * ADX indicator.
 *
 * <p>
 * Part of the Directional Movement System.
 *
 * @see <a href=
 *      "https://www.investopedia.com/articles/trading/07/adx-trend-indicator.asp">https://www.investopedia.com/articles/trading/07/adx-trend-indicator.asp</a>
 */
public class ADXIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> plusDIIndicator;
    private final Indicator<Num> minusDIIndicator;
    private final int adxBarCount;
    private final transient DXIndicator dxIndicator;
    private final transient MMAIndicator averageDXIndicator;

    /**
     * Constructor, using the directional movement of the bar series.
     *
     * @param series      the bar series
     * @param diBarCount  the bar count for {@link DXIndicator}
     * @param adxBarCount the bar count for the average of the directional movement
     *                    index
     */
    public ADXIndicator(BarSeries series, int diBarCount, int adxBarCount) {
        this(new PlusDIIndicator(series, diBarCount), new MinusDIIndicator(series, diBarCount), adxBarCount);
    }

    /**
     * Constructor with any directional index source, i.e. the same average
     * calculated from another pair of series.
     *
     * @param plusDIIndicator  the {@code +DI} series
     * @param minusDIIndicator the {@code -DI} series
     * @param adxBarCount      the bar count of the DX average
     * @since 0.22.3
     */
    public ADXIndicator(Indicator<Num> plusDIIndicator, Indicator<Num> minusDIIndicator, int adxBarCount) {
        super(plusDIIndicator);
        this.plusDIIndicator = plusDIIndicator;
        this.minusDIIndicator = minusDIIndicator;
        this.adxBarCount = adxBarCount;
        this.dxIndicator = new DXIndicator(plusDIIndicator, minusDIIndicator);
        this.averageDXIndicator = new MMAIndicator(dxIndicator, adxBarCount);
    }

    /**
     * Constructor, using the same bar count for the directional indices and their
     * average.
     *
     * @param series   the bar series
     * @param barCount the bar count for the directional indices and their average
     */
    public ADXIndicator(BarSeries series, int barCount) {
        this(series, barCount, barCount);
    }

    @Override
    protected Num calculate(int index) {
        return averageDXIndicator.getValue(index);
    }

    @Override
    public int getCountOfUnstableBars() {
        return dxIndicator.getCountOfUnstableBars() + averageDXIndicator.getCountOfUnstableBars();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " adxBarCount: " + adxBarCount;
    }
}
