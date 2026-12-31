/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.adx;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

/**
 * DX indicator.
 *
 * <p>
 * Part of the Directional Movement System.
 */
public class DXIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> plusDIIndicator;
    private final Indicator<Num> minusDIIndicator;

    /**
     * Constructor, using the directional indices of the bar series.
     *
     * @param series   the bar series
     * @param barCount the bar count for {@link PlusDIIndicator} and
     *                 {@link MinusDIIndicator}
     */
    public DXIndicator(BarSeries series, int barCount) {
        this(new PlusDIIndicator(series, barCount), new MinusDIIndicator(series, barCount));
    }

    /**
     * Constructor with any directional index source, i.e. the same index calculated
     * from another pair of series.
     *
     * @param plusDIIndicator  the {@code +DI} series
     * @param minusDIIndicator the {@code -DI} series
     * @since 0.22.3
     */
    public DXIndicator(Indicator<Num> plusDIIndicator, Indicator<Num> minusDIIndicator) {
        super(plusDIIndicator);
        this.plusDIIndicator = plusDIIndicator;
        this.minusDIIndicator = minusDIIndicator;
    }

    @Override
    protected Num calculate(int index) {
        Num pdiValue = plusDIIndicator.getValue(index);
        Num mdiValue = minusDIIndicator.getValue(index);
        final var sum = pdiValue.plus(mdiValue);
        if (sum.equals(getBarSeries().numFactory().zero())) {
            return getBarSeries().numFactory().zero();
        }
        return pdiValue.minus(mdiValue).abs().dividedBy(sum).multipliedBy(getBarSeries().numFactory().hundred());
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(plusDIIndicator.getCountOfUnstableBars(), minusDIIndicator.getCountOfUnstableBars());
    }

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
