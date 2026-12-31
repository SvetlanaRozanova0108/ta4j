/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * Rate of change of volume (ROCVIndicator) indicator (also called "Momentum of
 * Volume").
 *
 * <p>
 * The ROCVIndicator calculation compares the current volume with the volume "n"
 * periods ago.
 */
public class ROCVIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> volumeIndicator;
    private final int barCount;

    /**
     * Constructor, using the volume of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public ROCVIndicator(BarSeries series, int barCount) {
        this(new VolumeIndicator(series), barCount);
    }

    /**
     * Constructor with any volume source, i.e. the same rate of change applied to
     * another series.
     *
     * @param volumeIndicator the series the rate of change is calculated from
     * @param barCount        the time frame
     * @since 0.22.3
     */
    public ROCVIndicator(Indicator<Num> volumeIndicator, int barCount) {
        super(volumeIndicator);
        this.volumeIndicator = volumeIndicator;
        this.barCount = barCount;
    }

    @Override
    protected Num calculate(int index) {
        int nIndex = Math.max(index - barCount, 0);
        Num nPeriodsAgoValue = volumeIndicator.getValue(nIndex);
        Num currentValue = volumeIndicator.getValue(index);
        return currentValue.minus(nPeriodsAgoValue)
                .dividedBy(nPeriodsAgoValue)
                .multipliedBy(getBarSeries().numFactory().hundred());
    }

    @Override
    public int getCountOfUnstableBars() {
        return barCount + volumeIndicator.getCountOfUnstableBars();
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
