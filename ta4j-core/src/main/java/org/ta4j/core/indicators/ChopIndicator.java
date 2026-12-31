/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.num.Num;

import static org.ta4j.core.num.NaN.NaN;

/**
 * The "CHOP" index is used to indicate side-ways markets.
 *
 * <pre>
 * 100++ * LOG10( SUM(ATR(1), n) / ( MaxHi(n) - MinLo(n) ) ) / LOG10(n),
 * with n = User defined period length.
 * LOG10(n) = base-10 LOG of n
 * ATR(1) = Average True
 * Range (Period of 1) SUM(ATR(1), n) = Sum of the Average True Range over past n bars
 * MaxHi(n) = The highest high over past n bars
 *
 * ++ usually this index is between 0 and 100, but could be scaled differently
 * by the 'scaleTo' arg of the constructor
 * </pre>
 *
 * @see <a href=
 *      "https://www.tradingview.com/wiki/Choppiness_Index_(CHOP)">https://www.tradingview.com/wiki/Choppiness_Index_(CHOP)</a>
 *
 * @apiNote Minimal deviations in last decimal places possible. During the
 *          calculations this indicator converts {@link Num Decimal /BigDecimal}
 *          to to {@link Double double}
 */
public class ChopIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> trueRange;
    private final Indicator<Num> highestHigh;
    private final Indicator<Num> lowestLow;
    private final int timeFrame;
    private final Num scaleUpTo;
    private final transient Num log10n;

    /**
     * Constructor, using the prices of the bar series.
     *
     * @param barSeries   the bar series
     * @param ciTimeFrame the time frame of the high-low range
     * @param scaleTo     the value the index is scaled up to
     */
    public ChopIndicator(BarSeries barSeries, int ciTimeFrame, int scaleTo) {
        this(new ATRIndicator(barSeries, 1), // ATR(1) = Average True Range (Period of 1)
                new HighestValueIndicator(new HighPriceIndicator(barSeries), ciTimeFrame),
                new LowestValueIndicator(new LowPriceIndicator(barSeries), ciTimeFrame), ciTimeFrame, scaleTo);
    }

    /**
     * Constructor with any true range and high-low range source, i.e. the same
     * index calculated from another set of series.
     *
     * @param trueRange   the true range series
     * @param highestHigh the highest high of the time frame
     * @param lowestLow   the lowest low of the time frame
     * @param ciTimeFrame the time frame of the high-low range
     * @param scaleTo     the value the index is scaled up to
     * @since 0.22.3
     */
    public ChopIndicator(Indicator<Num> trueRange, Indicator<Num> highestHigh, Indicator<Num> lowestLow,
            int ciTimeFrame, int scaleTo) {
        super(trueRange);
        this.trueRange = trueRange;
        this.highestHigh = highestHigh;
        this.lowestLow = lowestLow;
        this.timeFrame = ciTimeFrame;
        this.log10n = getBarSeries().numFactory().numOf(Math.log10(ciTimeFrame));
        this.scaleUpTo = getBarSeries().numFactory().numOf(scaleTo);
    }

    @Override
    public Num calculate(int index) {
        // below the unstable count the sum would read indexes before the first bar
        if (index < getCountOfUnstableBars()) {
            return NaN;
        }
        Num summ = trueRange.getValue(index);
        for (int i = 1; i < timeFrame; ++i) {
            summ = summ.plus(trueRange.getValue(index - i));
        }
        Num a = summ.dividedBy((highestHigh.getValue(index).minus(lowestLow.getValue(index))));
        // TODO: implement Num.log10(Num)
        return scaleUpTo.multipliedBy(getBarSeries().numFactory().numOf(Math.log10(a.doubleValue()))).dividedBy(log10n);
    }

    @Override
    public int getCountOfUnstableBars() {
        int atrUnstableBars = trueRange.getCountOfUnstableBars() + timeFrame - 1;
        int highLowUnstableBars = Math.max(highestHigh.getCountOfUnstableBars(), lowestLow.getCountOfUnstableBars());
        return Math.max(atrUnstableBars, highLowUnstableBars);
    }
}
