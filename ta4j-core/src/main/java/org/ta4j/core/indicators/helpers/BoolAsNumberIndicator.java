/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.helpers;

import java.util.Objects;

import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.num.Num;

/**
 * Bridge from a boolean indicator to a numeric one.
 *
 * <p>
 * Encodes the three states of a signal as numbers: {@link #TRUE 1} when the
 * wrapped indicator says {@code true}, {@link #FALSE 0} when it says
 * {@code false} and {@link #UNKNOWN -1} when the bar cannot be judged, i.e.
 * while the wrapped indicator is still unstable or when it returns
 * {@code null}. A boolean only knows "the pattern is not there", while
 * {@code -1} keeps "the pattern cannot be judged on this bar" apart from it,
 * which is what a rule needs to stay silent during the warm-up of an indicator.
 *
 * <p>
 * Unlike a {@link Num} indicator this one never returns {@code NaN}: its
 * unstable bars carry {@link #UNKNOWN} instead, so that the value stays usable
 * in arithmetic and in the logic functions of the expression DSL (see
 * {@code org.ta4j.core.indicators.expression.ExpressionIndicator}), which use
 * the same three-state encoding.
 *
 * @see <a href=
 *      "https://www.investopedia.com/terms/t/technicalindicator.asp">https://www.investopedia.com/terms/t/technicalindicator.asp</a>
 * @since 0.22.3
 */
public class BoolAsNumberIndicator extends CachedIndicator<Num> {

    /** The value of a bar whose signal is {@code true}. */
    public static final int TRUE = 1;

    /** The value of a bar whose signal is {@code false}. */
    public static final int FALSE = 0;

    /**
     * The value of a bar that cannot be judged because its signal is not available
     * yet.
     */
    public static final int UNKNOWN = -1;

    private final Indicator<Boolean> indicator;

    /**
     * Constructor.
     *
     * @param indicator the boolean indicator to encode as a number
     */
    public BoolAsNumberIndicator(Indicator<Boolean> indicator) {
        super(indicator);
        this.indicator = Objects.requireNonNull(indicator, "indicator must not be null");
    }

    /** @return the boolean indicator that feeds this indicator */
    public Indicator<Boolean> getBoolIndicator() {
        return indicator;
    }

    @Override
    protected Num calculate(int index) {
        if (index < getCountOfUnstableBars()) {
            return numOf(UNKNOWN);
        }
        Boolean value = indicator.getValue(index);
        if (value == null) {
            return numOf(UNKNOWN);
        }
        return numOf(value ? TRUE : FALSE);
    }

    /** @return the unstable bars of the wrapped indicator */
    @Override
    public int getCountOfUnstableBars() {
        return indicator.getCountOfUnstableBars();
    }

    private Num numOf(int value) {
        return getBarSeries().numFactory().numOf(value);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + ": " + indicator;
    }
}
