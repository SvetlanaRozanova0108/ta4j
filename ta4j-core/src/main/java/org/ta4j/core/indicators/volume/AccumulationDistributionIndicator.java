/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.RecursiveCachedIndicator;
import org.ta4j.core.indicators.helpers.CloseLocationValueIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * Accumulation-distribution indicator.
 */
public class AccumulationDistributionIndicator extends RecursiveCachedIndicator<Num> {

    private final Indicator<Num> clvIndicator;
    private final Indicator<Num> volumeIndicator;

    /**
     * Constructor, using the bar prices and the volume of the bar series.
     *
     * @param series the bar series
     */
    public AccumulationDistributionIndicator(BarSeries series) {
        this(new CloseLocationValueIndicator(series), new VolumeIndicator(series));
    }

    /**
     * Constructor with any close location value and volume source, i.e. the same
     * accumulation applied to another pair of series.
     *
     * @param clvIndicator    the close location value of the high, low and close
     *                        series
     * @param volumeIndicator the series accumulated
     * @since 0.22.3
     */
    public AccumulationDistributionIndicator(Indicator<Num> clvIndicator, Indicator<Num> volumeIndicator) {
        super(clvIndicator);
        this.clvIndicator = clvIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index == 0) {
            return getBarSeries().numFactory().zero();
        }

        // Calculating the money flow multiplier
        Num moneyFlowMultiplier = clvIndicator.getValue(index);

        // Calculating the money flow volume
        Num moneyFlowVolume = moneyFlowMultiplier.multipliedBy(volumeIndicator.getValue(index));

        return moneyFlowVolume.plus(getValue(index - 1));
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(clvIndicator.getCountOfUnstableBars(), volumeIndicator.getCountOfUnstableBars());
    }
}
