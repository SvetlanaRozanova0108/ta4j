/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators;

import static org.ta4j.core.num.NaN.NaN;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.averages.SMAIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.OpenPriceIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.indicators.numeric.UnaryOperationIndicator;
import org.ta4j.core.num.Num;

/**
 * IntraDay Momentum Index Indicator.
 * <p>
 * The IntraDay Momentum Index is a measure of the security's strength of trend.
 * It uses the difference between the open and close prices of each bar to
 * calculate momentum. For more information, check: <a href=
 * "https://library.tradingtechnologies.com/trade/chrt-ti-intraday-momentum-index.html"></a>
 * </p>
 */
public class IntraDayMomentumIndexIndicator extends CachedIndicator<Num> {
    private final Indicator<Num> openPriceIndicator;
    private final Indicator<Num> closePriceIndicator;

    private final int barCount;

    private final transient SMAIndicator averageCloseOpenDiff;
    private final transient SMAIndicator averageOpenCloseDiff;

    /**
     * Constructor.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public IntraDayMomentumIndexIndicator(final BarSeries series, final int barCount) {
        this(new OpenPriceIndicator(series), new ClosePriceIndicator(series), barCount);
    }

    /**
     * Constructor with any open and close price series, i.e. the real body is
     * {@code closePrice - openPrice}.
     *
     * @param openPriceIndicator  the open price series
     * @param closePriceIndicator the close price series
     * @param barCount            the time frame
     * @since 0.22.3
     */
    public IntraDayMomentumIndexIndicator(final Indicator<Num> openPriceIndicator,
            final Indicator<Num> closePriceIndicator, final int barCount) {
        super(closePriceIndicator);

        this.openPriceIndicator = openPriceIndicator;
        this.closePriceIndicator = closePriceIndicator;
        this.barCount = barCount;

        // Calculate the real body of the bars (close - open)
        final Indicator<Num> realBody = BinaryOperationIndicator.difference(closePriceIndicator, openPriceIndicator);

        // Transform the real body into close-open and open-close differences
        final Indicator<Num> closeOpenDiff = BinaryOperationIndicator.max(realBody, 0);
        final Indicator<Num> openCloseDiff = UnaryOperationIndicator.abs(BinaryOperationIndicator.min(realBody, 0));

        // Calculate the SMA of the differences
        this.averageCloseOpenDiff = new SMAIndicator(closeOpenDiff, barCount);
        this.averageOpenCloseDiff = new SMAIndicator(openCloseDiff, barCount);
    }

    /**
     * @return the open price series the real body is calculated from
     * @since 0.22.3
     */
    public Indicator<Num> getOpenPriceIndicator() {
        return openPriceIndicator;
    }

    /**
     * @return the close price series the real body is calculated from
     * @since 0.22.3
     */
    public Indicator<Num> getClosePriceIndicator() {
        return closePriceIndicator;
    }

    @Override
    protected Num calculate(int index) {
        // Return NaN for unstable bars
        if (index < this.getCountOfUnstableBars()) {
            return NaN;
        }

        // Calculate the average values of the differences
        Num avgCloseOpenValue = this.averageCloseOpenDiff.getValue(index);
        Num avgOpenCloseValue = this.averageOpenCloseDiff.getValue(index);

        // Calculate the momentum index
        return avgCloseOpenValue.dividedBy((avgCloseOpenValue.plus(avgOpenCloseValue)))
                .multipliedBy(getBarSeries().numFactory().hundred());
    }

    @Override
    public int getCountOfUnstableBars() {
        return Math.max(averageCloseOpenDiff.getCountOfUnstableBars(), averageOpenCloseDiff.getCountOfUnstableBars());
    }
}
