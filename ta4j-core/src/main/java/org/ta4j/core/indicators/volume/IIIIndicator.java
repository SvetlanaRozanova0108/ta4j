/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * Intraday Intensity Index.
 *
 * @see <a href=
 *      "https://www.investopedia.com/terms/i/intradayintensityindex.asp">https://www.investopedia.com/terms/i/intradayintensityindex.asp</a>
 */
public class IIIIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPriceIndicator;
    private final Indicator<Num> lowPriceIndicator;
    private final Indicator<Num> closePriceIndicator;
    private final Indicator<Num> volumeIndicator;

    /**
     * Constructor, using the bar prices and the volume of the bar series.
     *
     * @param series the bar series
     */
    public IIIIndicator(BarSeries series) {
        this(new HighPriceIndicator(series), new LowPriceIndicator(series), new ClosePriceIndicator(series),
                new VolumeIndicator(series));
    }

    /**
     * Constructor with any high, low, close and volume source, i.e. the same index
     * applied to another set of series.
     *
     * @param highPriceIndicator  the high series
     * @param lowPriceIndicator   the low series
     * @param closePriceIndicator the close series
     * @param volumeIndicator     the volume series
     * @since 0.22.3
     */
    public IIIIndicator(Indicator<Num> highPriceIndicator, Indicator<Num> lowPriceIndicator,
            Indicator<Num> closePriceIndicator, Indicator<Num> volumeIndicator) {
        super(closePriceIndicator);
        this.closePriceIndicator = closePriceIndicator;
        this.highPriceIndicator = highPriceIndicator;
        this.lowPriceIndicator = lowPriceIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index == getBarSeries().getBeginIndex()) {
            return getBarSeries().numFactory().zero();
        }
        final Num doubledClosePrice = getBarSeries().numFactory()
                .two()
                .multipliedBy(closePriceIndicator.getValue(index));
        final Num high = highPriceIndicator.getValue(index);
        final Num low = lowPriceIndicator.getValue(index);
        final Num highMinusLow = high.minus(low);
        final Num highPlusLow = high.plus(low);

        return doubledClosePrice.minus(highPlusLow)
                .dividedBy(highMinusLow.multipliedBy(volumeIndicator.getValue(index)));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(highPriceIndicator.getCountOfUnstableBars(), Math.max(
                lowPriceIndicator.getCountOfUnstableBars(),
                Math.max(closePriceIndicator.getCountOfUnstableBars(), volumeIndicator.getCountOfUnstableBars())));
    }
}
