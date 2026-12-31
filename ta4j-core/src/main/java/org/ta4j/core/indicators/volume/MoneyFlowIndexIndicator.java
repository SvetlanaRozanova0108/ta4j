/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.volume;

import static org.ta4j.core.num.NaN.NaN;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.helpers.PreviousValueIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.num.Num;

/**
 * Money Flow Index (MFI) indicator.
 * <p>
 * MFI is a volume-weighted version of RSI that shows shifts in buying and
 * selling pressure. It uses both price and volume to measure buying and selling
 * pressure. For more information, @see: <a href=
 * "https://school.stockcharts.com/doku.php?id=technical_indicators:money_flow_index_mfi"></a>
 * </p>
 */
public class MoneyFlowIndexIndicator extends CachedIndicator<Num> {

    private final Indicator<Num> priceIndicator;
    private final Indicator<Num> volumeIndicator;
    private final int barCount;
    private final transient PreviousValueIndicator previousPrice;

    /**
     * Constructor, using the typical price and the volume of the bar series.
     *
     * @param series   the bar series
     * @param barCount the time frame
     */
    public MoneyFlowIndexIndicator(BarSeries series, int barCount) {
        this(new TypicalPriceIndicator(series), new VolumeIndicator(series), barCount);
    }

    /**
     * Constructor with any price and volume source, i.e. the same index calculated
     * from another pair of series (the classic MFI uses the typical price).
     *
     * @param priceIndicator  the price series
     * @param volumeIndicator the series the money flow volume is calculated from
     * @param barCount        the time frame
     * @since 0.22.3
     */
    public MoneyFlowIndexIndicator(Indicator<Num> priceIndicator, Indicator<Num> volumeIndicator, int barCount) {
        super(priceIndicator);
        this.priceIndicator = priceIndicator;
        this.volumeIndicator = volumeIndicator;
        this.previousPrice = new PreviousValueIndicator(priceIndicator);
        this.barCount = barCount;
    }

    @Override
    protected Num calculate(int index) {
        // Return NaN for unstable bars
        if (index < this.getCountOfUnstableBars()) {
            return NaN;
        }

        final var numFactory = getBarSeries().numFactory();
        Num sumOfPositiveMoneyFlowVolume = numFactory.zero();
        Num sumOfNegativeMoneyFlowVolume = numFactory.zero();

        // Start from the first bar or the start of the window
        int startIndex = Math.max(0, index - barCount + 1);
        for (int i = startIndex; i <= index; i++) {
            Num currentPriceValue = priceIndicator.getValue(i);
            Num previousPriceValue = previousPrice.getValue(i);
            Num currentVolume = volumeIndicator.getValue(i);

            Num rawMoneyFlowValue = currentPriceValue.multipliedBy(currentVolume);

            // If the price is increasing, we add to the positive flow
            if (currentPriceValue.isGreaterThan(previousPriceValue)) {
                sumOfPositiveMoneyFlowVolume = sumOfPositiveMoneyFlowVolume.plus(rawMoneyFlowValue);
            }
            // If the price is decreasing, we add to the negative flow
            else if (currentPriceValue.isLessThan(previousPriceValue)) {
                sumOfNegativeMoneyFlowVolume = sumOfNegativeMoneyFlowVolume.plus(rawMoneyFlowValue);
            }
        }

        // Calculate money flow ratio and index
        Num moneyFlowRatio = sumOfPositiveMoneyFlowVolume.max(numFactory.one())
                .dividedBy(sumOfNegativeMoneyFlowVolume.max(numFactory.one()));

        // Calculate MFI. max function is used to prevent division by zero.
        return numFactory.hundred().minus((numFactory.hundred().dividedBy((numFactory.one().plus(moneyFlowRatio)))));
    }

    @Override
    public int getCountOfUnstableBars() {
        return previousPrice.getCountOfUnstableBars() + volumeIndicator.getCountOfUnstableBars() + barCount - 1;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + " barCount: " + barCount;
    }
}
