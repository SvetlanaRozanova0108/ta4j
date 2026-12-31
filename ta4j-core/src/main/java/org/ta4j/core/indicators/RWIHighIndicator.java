/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.num.NaN;
import org.ta4j.core.num.Num;

/**
 * The RandomWalkIndexHighIndicator.
 *
 * @see <a href=
 *      "http://https://rtmath.net/helpFinAnalysis/html/934563a8-9171-42d2-8444-486691234b1d.html">Source
 *      of formular</a>
 */
public class RWIHighIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> highPriceIndicator;
    private final int barCount;

    /**
     * Constructor, using the {@link HighPriceIndicator} of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public RWIHighIndicator(BarSeries series, int barCount) {
        this(new HighPriceIndicator(series), barCount);
    }

    /**
     * Constructor, using any price source as the current high. The classic random
     * walk index uses the bar highs, any other series applies the same calculation
     * to it; the low of the look-back window is always taken from the bar series.
     *
     * @param highPriceIndicator the series used as the current high
     * @param barCount           the time frame
     * @since 0.22.3
     */
    public RWIHighIndicator(Indicator<Num> highPriceIndicator, int barCount) {
        super(highPriceIndicator);
        this.highPriceIndicator = highPriceIndicator;
        this.barCount = barCount;
    }

    @Override
    protected Num calculate(int index) {
        if (index - barCount + 1 < getBarSeries().getBeginIndex()) {
            return NaN.NaN;
        }

        Num maxRWIH = getBarSeries().numFactory().zero();
        for (int n = 2; n <= barCount; n++) {
            maxRWIH = maxRWIH.max(calcRWIHFor(index, n));
        }

        return maxRWIH;
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(barCount, highPriceIndicator.getCountOfUnstableBars());
    }

    private Num calcRWIHFor(final int index, final int n) {
        BarSeries series = getBarSeries();
        Num high = highPriceIndicator.getValue(index);
        Num lowN = series.getBar(index + 1 - n).getLowPrice();
        Num atrN = new ATRIndicator(series, n).getValue(index);
        Num sqrtN = getBarSeries().numFactory().numOf(n).sqrt();

        return high.minus(lowN).dividedBy(atrN.multipliedBy(sqrtN));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }

}
