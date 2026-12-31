/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.num.Num;

/**
 * William's R indicator.
 *
 * @see <a href=
 *      "https://www.investopedia.com/terms/w/williamsr.asp">https://www.investopedia.com/terms/w/williamsr.asp</a>
 */
public class WilliamsRIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> closePriceIndicator;
    private final int barCount;
    private final Indicator<Num> highPriceIndicator;
    private final Indicator<Num> lowPriceIndicator;
    private final Num multiplier;

    /**
     * Constructor.
     *
     * @param barSeries the bar series
     * @param barCount  the time frame
     */
    public WilliamsRIndicator(BarSeries barSeries, int barCount) {
        this(new ClosePriceIndicator(barSeries), barCount, new HighPriceIndicator(barSeries),
                new LowPriceIndicator(barSeries));
    }

    /**
     * Constructor with the {@link HighPriceIndicator} and {@link LowPriceIndicator}
     * of the bar series of {@code closePriceIndicator}, i.e. Williams' R for any
     * price source against the highs and lows of its own series.
     *
     * @param closePriceIndicator the price series
     * @param barCount            the time frame
     * @since 0.22.3
     */
    public WilliamsRIndicator(Indicator<Num> closePriceIndicator, int barCount) {
        this(closePriceIndicator, barCount, new HighPriceIndicator(closePriceIndicator.getBarSeries()),
                new LowPriceIndicator(closePriceIndicator.getBarSeries()));
    }

    /**
     * Constructor.
     *
     * @param closePriceIndicator the price series
     * @param barCount            the time frame for {@code highPriceIndicator} and
     *                            {@code lowPriceIndicator}
     * @param highPriceIndicator  the highest price series
     * @param lowPriceIndicator   the lowest price series
     */
    public WilliamsRIndicator(Indicator<Num> closePriceIndicator, int barCount, Indicator<Num> highPriceIndicator,
            Indicator<Num> lowPriceIndicator) {
        super(closePriceIndicator);
        this.closePriceIndicator = closePriceIndicator;
        this.barCount = barCount;
        this.highPriceIndicator = highPriceIndicator;
        this.lowPriceIndicator = lowPriceIndicator;
        this.multiplier = getBarSeries().numFactory().numOf(-100);
    }

    @Override
    protected Num calculate(int index) {
        HighestValueIndicator highestHigh = new HighestValueIndicator(highPriceIndicator, barCount);
        LowestValueIndicator lowestMin = new LowestValueIndicator(lowPriceIndicator, barCount);

        Num highestHighPrice = highestHigh.getValue(index);
        Num lowestLowPrice = lowestMin.getValue(index);

        return ((highestHighPrice.minus(closePriceIndicator.getValue(index)))
                .dividedBy(highestHighPrice.minus(lowestLowPrice))).multipliedBy(multiplier);
    }

    @Override
    public int getCountOfUnstableBars() {
        int baseUnstable = Math.max(closePriceIndicator.getCountOfUnstableBars(),
                Math.max(highPriceIndicator.getCountOfUnstableBars(), lowPriceIndicator.getCountOfUnstableBars()));
        return baseUnstable + barCount - 1;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
