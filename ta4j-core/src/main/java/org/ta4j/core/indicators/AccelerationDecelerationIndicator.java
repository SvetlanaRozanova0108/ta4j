/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.averages.SMAIndicator;
import org.ta4j.core.indicators.helpers.MedianPriceIndicator;
import org.ta4j.core.num.Num;

/**
 * Acceleration-deceleration indicator.
 */
public class AccelerationDecelerationIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> indicator;
    private final int barCountSma1;
    private final int barCountSma2;
    private final transient AwesomeOscillatorIndicator awesome;
    private final transient SMAIndicator sma;

    /**
     * Constructor, using the {@link MedianPriceIndicator} of the bar series.
     *
     * @param series       the bar series
     * @param barCountSma1 the bar count for {@link #awesome}
     * @param barCountSma2 the bar count for {@link #sma}
     */
    public AccelerationDecelerationIndicator(BarSeries series, int barCountSma1, int barCountSma2) {
        this(new MedianPriceIndicator(series), barCountSma1, barCountSma2);
    }

    /**
     * Constructor with {@code barCountSma1} = 5 and {@code barCountSma2} = 34,
     * using the {@link MedianPriceIndicator} of the bar series.
     *
     * @param series the bar series
     */
    public AccelerationDecelerationIndicator(BarSeries series) {
        this(new MedianPriceIndicator(series));
    }

    /**
     * Constructor with {@code barCountSma1} = 5 and {@code barCountSma2} = 34.
     *
     * @param indicator the price series the awesome oscillator is calculated from
     * @since 0.22.3
     */
    public AccelerationDecelerationIndicator(Indicator<Num> indicator) {
        this(indicator, 5, 34);
    }

    /**
     * Constructor, applying the oscillator to any price source. The classic
     * acceleration/deceleration oscillator uses {@link MedianPriceIndicator}, any
     * other series applies the same calculation to it.
     *
     * @param indicator    the price series the awesome oscillator is calculated
     *                     from
     * @param barCountSma1 the bar count for {@link #awesome}
     * @param barCountSma2 the bar count for {@link #sma}
     * @since 0.22.3
     */
    public AccelerationDecelerationIndicator(Indicator<Num> indicator, int barCountSma1, int barCountSma2) {
        super(indicator);
        this.indicator = indicator;
        this.barCountSma1 = barCountSma1;
        this.barCountSma2 = barCountSma2;
        this.awesome = new AwesomeOscillatorIndicator(indicator, barCountSma1, barCountSma2);
        this.sma = new SMAIndicator(awesome, barCountSma1);
    }

    @Override
    protected Num calculate(int index) {
        return awesome.getValue(index).minus(sma.getValue(index));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(awesome.getCountOfUnstableBars(), sma.getCountOfUnstableBars());
    }
}
