/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.num.NaN;
import org.ta4j.core.num.Num;

/**
 * The Class RandomWalkIndexLowIndicator.
 *
 * @see <a href=
 *      "http://https://rtmath.net/helpFinAnalysis/html/934563a8-9171-42d2-8444-486691234b1d.html">Source
 *      of formular</a>
 */
public class RWILowIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> lowPriceIndicator;
    private final int barCount;

    /**
     * Constructor, using the {@link LowPriceIndicator} of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public RWILowIndicator(BarSeries series, int barCount) {
        this(new LowPriceIndicator(series), barCount);
    }

    /**
     * Constructor, using any price source as the current low. The classic random
     * walk index uses the bar lows, any other series applies the same calculation
     * to it; the high of the look-back window is always taken from the bar series.
     *
     * @param lowPriceIndicator the series used as the current low
     * @param barCount          the time frame
     * @since 0.22.3
     */
    public RWILowIndicator(Indicator<Num> lowPriceIndicator, int barCount) {
        super(lowPriceIndicator);
        this.lowPriceIndicator = lowPriceIndicator;
        this.barCount = barCount;
    }

    @Override
    protected Num calculate(int index) {
        if (index - barCount + 1 < getBarSeries().getBeginIndex()) {
            return NaN.NaN;
        }

        Num minRWIL = getBarSeries().numFactory().zero();
        for (int n = 2; n <= barCount; n++) {
            minRWIL = minRWIL.max(calcRWIHFor(index, n));
        }

        return minRWIL;
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(barCount, lowPriceIndicator.getCountOfUnstableBars());
    }

    private Num calcRWIHFor(final int index, final int n) {
        BarSeries series = getBarSeries();
        Num low = lowPriceIndicator.getValue(index);
        Num highN = series.getBar(index + 1 - n).getHighPrice();
        Num atrN = new ATRIndicator(series, n).getValue(index);
        Num sqrtN = series.numFactory().numOf(n).sqrt();

        return highN.minus(low).dividedBy(atrN.multipliedBy(sqrtN));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
