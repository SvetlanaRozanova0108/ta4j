/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.averages.EMAIndicator;
import org.ta4j.core.num.Num;

/**
 * Chaikin Oscillator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chaikin_oscillator">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chaikin_oscillator</a>
 */
public class ChaikinOscillatorIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> accumulationDistributionIndicator;
    private final int shortBarCount;
    private final int longBarCount;
    private final transient EMAIndicator emaShort;
    private final transient EMAIndicator emaLong;

    /**
     * Constructor, using the accumulation distribution line of the bar series.
     *
     * @param series        the {@link BarSeries}
     * @param shortBarCount the bar count for {@link #emaShort} (usually 3)
     * @param longBarCount  the bar count for {@link #emaLong} (usually 10)
     */
    public ChaikinOscillatorIndicator(BarSeries series, int shortBarCount, int longBarCount) {
        this(new AccumulationDistributionIndicator(series), shortBarCount, longBarCount);
    }

    /**
     * Constructor with any accumulation line source, i.e. the same oscillator
     * calculated from another series.
     *
     * @param accumulationDistributionIndicator the accumulation line series, i.e.
     *                                          an
     *                                          {@link AccumulationDistributionIndicator}
     * @param shortBarCount                     the bar count of the short average
     *                                          (usually 3)
     * @param longBarCount                      the bar count of the long average
     *                                          (usually 10)
     * @since 0.22.3
     */
    public ChaikinOscillatorIndicator(Indicator<Num> accumulationDistributionIndicator, int shortBarCount,
            int longBarCount) {
        super(accumulationDistributionIndicator);
        this.accumulationDistributionIndicator = accumulationDistributionIndicator;
        this.shortBarCount = shortBarCount;
        this.longBarCount = longBarCount;
        this.emaShort = new EMAIndicator(accumulationDistributionIndicator, shortBarCount);
        this.emaLong = new EMAIndicator(accumulationDistributionIndicator, longBarCount);
    }

    /**
     * Constructor with {@code shortBarCount} = 3 and {@code longBarCount} = 10.
     *
     * @param series the {@link BarSeries}
     */
    public ChaikinOscillatorIndicator(BarSeries series) {
        this(series, 3, 10);
    }

    @Override
    protected Num calculate(int index) {
        return emaShort.getValue(index).minus(emaLong.getValue(index));
    }

    @Override
    public int getCountOfUnstableBars() {
        int emaUnstableBars = Math.max(emaShort.getCountOfUnstableBars(), emaLong.getCountOfUnstableBars());
        return accumulationDistributionIndicator.getCountOfUnstableBars() + emaUnstableBars;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " shortBarCount: " + shortBarCount + " longBarCount: " + longBarCount;
    }
}
