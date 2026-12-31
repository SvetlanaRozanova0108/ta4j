/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.CloseLocationValueIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * Chaikin Money Flow (CMF) indicator.
 *
 * @see <a href=
 *      "http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chaikin_money_flow_cmf">
 *      http://stockcharts.com/school/doku.php?id=chart_school:technical_indicators:chaikin_money_flow_cmf</a>
 * @see <a href=
 *      "http://www.fmlabs.com/reference/default.htm?url=ChaikinMoneyFlow.htm">
 *      http://www.fmlabs.com/reference/default.htm?url=ChaikinMoneyFlow.htm</a>
 */
public class ChaikinMoneyFlowIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> clvIndicator;
    private final Indicator<Num> volumeIndicator;
    private final int barCount;

    /**
     * Constructor, using the bar prices and the volume of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public ChaikinMoneyFlowIndicator(BarSeries series, int barCount) {
        this(new CloseLocationValueIndicator(series), new VolumeIndicator(series), barCount);
    }

    /**
     * Constructor with any close location value and volume source, i.e. the same
     * money flow calculated from another pair of series.
     *
     * @param clvIndicator    the close location value of the high, low and close
     *                        series
     * @param volumeIndicator the volume series
     * @param barCount        the time frame
     * @since 0.22.3
     */
    public ChaikinMoneyFlowIndicator(Indicator<Num> clvIndicator, Indicator<Num> volumeIndicator, int barCount) {
        super(clvIndicator);
        this.barCount = barCount;
        this.clvIndicator = clvIndicator;
        this.volumeIndicator = volumeIndicator;
    }

    @Override
    protected Num calculate(int index) {
        int startIndex = Math.max(0, index - barCount + 1);
        Num sumOfMoneyFlowVolume = getBarSeries().numFactory().zero();
        Num sumOfVolume = getBarSeries().numFactory().zero();
        for (int i = startIndex; i <= index; i++) {
            Num volume = volumeIndicator.getValue(i);
            sumOfMoneyFlowVolume = sumOfMoneyFlowVolume.plus(getMoneyFlowVolume(i, volume));
            sumOfVolume = sumOfVolume.plus(volume);
        }

        return sumOfMoneyFlowVolume.dividedBy(sumOfVolume);
    }

    @Override
    public int getCountOfUnstableBars() {
        int clvUnstableBars = clvIndicator.getCountOfUnstableBars() + barCount - 1;
        return Math.max(volumeIndicator.getCountOfUnstableBars() + barCount - 1, clvUnstableBars);
    }

    /**
     * @param index  the bar index
     * @param volume the volume of the bar
     * @return the money flow volume for the i-th period/bar
     */
    private Num getMoneyFlowVolume(int index, Num volume) {
        return clvIndicator.getValue(index).multipliedBy(volume);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
