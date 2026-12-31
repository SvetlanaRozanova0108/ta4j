/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * The volume-weighted average price (VWAP) Indicator.
 *
 * @see <a href=
 *      "http://www.investopedia.com/articles/trading/11/trading-with-vwap-mvwap.asp">
 *      http://www.investopedia.com/articles/trading/11/trading-with-vwap-mvwap.asp</a>
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:vwap_intraday">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:vwap_intraday</a>
 * @see <a href= "https://en.wikipedia.org/wiki/Volume-weighted_average_price">
 *      https://en.wikipedia.org/wiki/Volume-weighted_average_price</a>
 */
public class VWAPIndicator extends CachedIndicator<Num> {

    private final int barCount;
    private final Indicator<Num> priceIndicator;
    private final Indicator<Num> volumeIndicator;

    /**
     * Constructor, using the {@link TypicalPriceIndicator} and the volume of the
     * bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public VWAPIndicator(BarSeries series, int barCount) {
        this(new TypicalPriceIndicator(series), new VolumeIndicator(series), barCount);
    }

    /**
     * Constructor with any price and volume source, i.e. the same weighting applied
     * to another pair of series (for example the close price instead of the typical
     * price).
     *
     * @param priceIndicator  the price series
     * @param volumeIndicator the series used as the weight
     * @param barCount        the time frame
     * @since 0.22.3
     */
    public VWAPIndicator(Indicator<Num> priceIndicator, Indicator<Num> volumeIndicator, int barCount) {
        super(priceIndicator);
        this.barCount = barCount;
        this.priceIndicator = priceIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index <= 0) {
            return priceIndicator.getValue(index);
        }
        int startIndex = Math.max(0, index - barCount + 1);
        final var zero = getBarSeries().numFactory().zero();
        Num cumulativeTPV = zero;
        Num cumulativeVolume = zero;
        for (int i = startIndex; i <= index; i++) {
            Num currentVolume = volumeIndicator.getValue(i);
            cumulativeTPV = cumulativeTPV.plus(priceIndicator.getValue(i).multipliedBy(currentVolume));
            cumulativeVolume = cumulativeVolume.plus(currentVolume);
        }
        return cumulativeTPV.dividedBy(cumulativeVolume);
    }

    @Override
    public int getCountOfUnstableBars() {
        int baseUnstableBars = Math.max(priceIndicator.getCountOfUnstableBars(),
                volumeIndicator.getCountOfUnstableBars());
        return baseUnstableBars + barCount - 1;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
