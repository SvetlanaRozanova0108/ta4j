/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.donchian;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

/**
 * * https://www.investopedia.com/terms/d/donchianchannels.asp
 */
public class DonchianChannelMiddleIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> lower;
    private final Indicator<Num> upper;

    /**
     * Constructor, using the channel bands of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public DonchianChannelMiddleIndicator(BarSeries series, int barCount) {
        this(new DonchianChannelLowerIndicator(series, barCount), new DonchianChannelUpperIndicator(series, barCount));
    }

    /**
     * Constructor with any channel band source, i.e. the middle of any two series.
     *
     * @param lower the lower band series
     * @param upper the upper band series
     * @since 0.22.3
     */
    public DonchianChannelMiddleIndicator(Indicator<Num> lower, Indicator<Num> upper) {
        super(lower);
        this.lower = lower;
        this.upper = upper;
    }

    /**
     * Constructor with explicit channel bands.
     *
     * @param series                        the bar series
     * @param barCount                      the time frame
     * @param donchianChannelLowerIndicator the lower band
     * @param donchianChannelUpperIndicator the upper band
     */
    public DonchianChannelMiddleIndicator(BarSeries series, int barCount,
            DonchianChannelLowerIndicator donchianChannelLowerIndicator,
            DonchianChannelUpperIndicator donchianChannelUpperIndicator) {
        this(donchianChannelLowerIndicator, donchianChannelUpperIndicator);
    }

    @Override
    protected Num calculate(int index) {
        return (this.lower.getValue(index).plus(this.upper.getValue(index)))
                .dividedBy(getBarSeries().numFactory().two());
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(lower.getCountOfUnstableBars(), upper.getCountOfUnstableBars());
    }

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }

}
