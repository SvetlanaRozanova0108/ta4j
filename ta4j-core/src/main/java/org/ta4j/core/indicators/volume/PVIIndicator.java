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
 * Positive Volume Index (PVI) indicator.
 *
 * @see <a href=
 *      "http://www.metastock.com/Customer/Resources/TAAZ/Default.aspx?p=92">
 *      http://www.metastock.com/Customer/Resources/TAAZ/Default.aspx?p=92</a>
 * @see <a href="http://www.investopedia.com/terms/p/pvi.asp">
 *      http://www.investopedia.com/terms/p/pvi.asp</a>
 */
public class PVIIndicator extends RecursiveCachedIndicator<Num> {

    private final Indicator<Num> priceIndicator;
    private final Indicator<Num> volumeIndicator;

    /**
     * Constructor, using the close price and the volume of the bar series.
     *
     * @param series the bar series
     */
    public PVIIndicator(BarSeries series) {
        this(new ClosePriceIndicator(series), new VolumeIndicator(series));
    }

    /**
     * Constructor with any price and volume source, i.e. the index is changed on
     * the bars whose volume increased in the same pair of series.
     *
     * @param priceIndicator  the series the change is taken from
     * @param volumeIndicator the series deciding whether the index changes
     * @since 0.22.3
     */
    public PVIIndicator(Indicator<Num> priceIndicator, Indicator<Num> volumeIndicator) {
        super(priceIndicator);
        this.priceIndicator = priceIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index == 0) {
            return getBarSeries().numFactory().thousand();
        }

        Num currentVolume = volumeIndicator.getValue(index);
        Num previousVolume = volumeIndicator.getValue(index - 1);
        Num previousValue = getValue(index - 1);

        if (currentVolume.isGreaterThan(previousVolume)) {
            Num currentPrice = priceIndicator.getValue(index);
            Num previousPrice = priceIndicator.getValue(index - 1);
            Num priceChangeRatio = currentPrice.minus(previousPrice).dividedBy(previousPrice);
            return previousValue.plus(priceChangeRatio.multipliedBy(previousValue));
        }
        return previousValue;
    }

    /** @return the unstable count of the slowest of both sources */
    @Override
    public int getCountOfUnstableBars() {
        return Math.max(priceIndicator.getCountOfUnstableBars(), volumeIndicator.getCountOfUnstableBars());
    }

}
