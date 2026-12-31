/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.RecursiveCachedIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * On-balance volume indicator.
 *
 * @see <a href="https://www.investopedia.com/terms/o/onbalancevolume.asp">
 *      https://www.investopedia.com/terms/o/onbalancevolume.asp</a>
 */
public class OnBalanceVolumeIndicator extends RecursiveCachedIndicator<Num> {

    private final Indicator<Num> priceIndicator;
    private final Indicator<Num> volumeIndicator;

    /**
     * Constructor, using the close price and the volume of the bar series.
     *
     * @param series the bar series
     */
    public OnBalanceVolumeIndicator(BarSeries series) {
        this(new ClosePriceIndicator(series), new VolumeIndicator(series));
    }

    /**
     * Constructor with any price and volume source, i.e. the same accumulation
     * applied to another pair of series.
     *
     * @param priceIndicator  the series the direction is taken from
     * @param volumeIndicator the series accumulated
     * @since 0.22.3
     */
    public OnBalanceVolumeIndicator(Indicator<Num> priceIndicator, Indicator<Num> volumeIndicator) {
        super(priceIndicator);
        this.priceIndicator = priceIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index == 0) {
            return getBarSeries().numFactory().zero();
        }
        final Num prevClose = priceIndicator.getValue(index - 1);
        final Num currentClose = priceIndicator.getValue(index);

        final Num obvPrev = getValue(index - 1);
        if (prevClose.isGreaterThan(currentClose)) {
            return obvPrev.minus(volumeIndicator.getValue(index));
        } else if (prevClose.isLessThan(currentClose)) {
            return obvPrev.plus(volumeIndicator.getValue(index));
        } else {
            return obvPrev;
        }
    }

    /** @return the unstable count of the slowest of both sources */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(priceIndicator.getCountOfUnstableBars(), volumeIndicator.getCountOfUnstableBars());
    }
}
