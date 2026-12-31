/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One callable form (overload) of an {@link ExpressionIndicator} function.
 *
 * <p>
 * A signature renders the way the form is written in an expression: the
 * function name followed by one {@linkplain ArgumentKind kind token} per
 * argument position, e.g.
 *
 * <pre>
 * SMA(x, n)           // a series and a period
 * ATR(n)              // only a period, the series comes from the bar series
 * Add(a, a...)        // two or more arguments of any kind
 * TR()                // no arguments
 * </pre>
 *
 * A function usually has several signatures (variants), one per supported
 * overload; {@link ExpressionIndicator#getFunctionSignatures()} lists all of
 * them.
 *
 * @param name       the function name as registered, e.g. {@code SMA} or
 *                   {@code BollingerUpper}; names are matched
 *                   case-insensitively
 * @param minArgs    the minimum number of arguments this form accepts
 * @param maxArgs    the maximum number of arguments this form accepts, or
 *                   {@link #UNBOUNDED} for var-args forms
 * @param parameters the kinds of the {@code minArgs} declared positions;
 *                   further arguments (up to {@code maxArgs}) accept any kind
 * @see ArgumentKind
 * @see ExpressionIndicator#getFunctionSignatures()
 * @since 0.22.3
 */
public record FunctionSignature(String name, int minArgs, int maxArgs, List<ArgumentKind> parameters) {

    /** Used as {@code maxArgs} of a var-args form such as {@code Add(a, a...)}. */
    public static final int UNBOUNDED = Integer.MAX_VALUE;

    public FunctionSignature {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("function name must not be blank");
        }
        parameters = parameters.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(parameters));
        if (minArgs < 0 || maxArgs < minArgs) {
            throw new IllegalArgumentException("invalid arity " + minArgs + ".." + maxArgs + " for '" + name + "'");
        }
        if (parameters.size() < minArgs || parameters.size() > maxArgs) {
            throw new IllegalArgumentException(
                    "the declared parameters of '" + name + "' must match its arity range " + minArgs + ".." + maxArgs);
        }
    }

    /** @return true when the last declared parameter position may repeat */
    public boolean isVarArgs() {
        return maxArgs > parameters.size();
    }

    /**
     * Renders this form the way it is written in an expression, e.g.
     * {@code "SMA(x, n)"} or {@code "Add(a, a...)"}.
     *
     * @return the rendered form
     */
    public String describe() {
        StringBuilder text = new StringBuilder(name).append('(');
        for (int i = 0; i < parameters.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(parameters.get(i).token());
            if (isVarArgs() && i == parameters.size() - 1) {
                text.append("...");
            }
        }
        return text.append(')').toString();
    }

    /**
     * Describes only the accepted number of arguments, e.g. {@code "2"},
     * {@code "between 1 and 3"} or {@code "at least 2"}.
     *
     * @return the arity description
     */
    public String describeArity() {
        if (maxArgs == UNBOUNDED) {
            return "at least " + minArgs;
        }
        return minArgs == maxArgs ? String.valueOf(minArgs) : "between " + minArgs + " and " + maxArgs;
    }

    /**
     * @return the rendered form (see {@link #describe()}); a signature is a piece
     *         of the expression language, so it reads like the expression instead
     *         of a JSON object
     */
    @Override
    public String toString() {
        return describe();
    }
}
