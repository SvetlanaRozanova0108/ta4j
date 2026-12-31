/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import java.util.ArrayList;
import java.util.List;

/**
 * Kind of a single argument position of an expression function.
 *
 * <p>
 * Kinds serve two purposes: they describe a registered function
 * programmatically (see {@link FunctionSignature}) and they select the right
 * overload when a function has several variants (e.g. {@code ATR(n)} and
 * {@code ATR(x, n)}).
 *
 * @see FunctionSignature
 * @since 0.22.3
 */
public enum ArgumentKind {

    /**
     * A sub-indicator: a data field ({@code Close}), a nested call
     * ({@code RSI(Close, 14)}) or - because a numeric constant is also a constant
     * series - any numeric constant.
     */
    INDICATOR('x'),

    /** A positive integer constant (bar count, period, look-back). */
    PERIOD('n'),

    /** A numeric constant, possibly fractional (multipliers, thresholds). */
    NUMBER('k'),

    /** Any argument; used by the var-args operators, e.g. {@code Add}. */
    ANY('a');

    private final char token;

    ArgumentKind(char token) {
        this.token = token;
    }

    /**
     * @return the single-character token used when rendering this kind inside a
     *         signature ({@code x} indicator, {@code n} period, {@code k} number,
     *         {@code a} any)
     */
    public char token() {
        return token;
    }

    /**
     * @param argument the argument to check
     * @return {@code true} when the given argument may be passed at a position of
     *         this kind. A {@link #PERIOD} or {@link #NUMBER} argument must be a
     *         numeric constant here; the value itself (e.g. that a period really is
     *         a positive integer) is checked when the function is built.
     */
    public boolean accepts(ExpressionArgument argument) {
        return accepts(argument.isNumber());
    }

    /**
     * Checks the kind against the shape of an argument, which is all that is known
     * before an expression is compiled against a bar series.
     *
     * @param numericConstant true for a numeric literal or a parameter reference,
     *                        false for a data field or a nested call
     * @return {@code true} when such an argument may be passed at a position of
     *         this kind
     * @since 0.22.3
     */
    public boolean accepts(boolean numericConstant) {
        return switch (this) {
        case INDICATOR, ANY -> true;
        case PERIOD, NUMBER -> numericConstant;
        };
    }

    /**
     * Parses a comma-separated kind specification such as {@code "x,n"} (a series
     * and a period) or {@code ""} (no arguments).
     *
     * @param specification the specification; tokens are {@code x}, {@code n},
     *                      {@code k}, {@code a}, separated by commas and/or
     *                      whitespace
     * @return the parsed kinds, in order
     * @throws IllegalArgumentException if a token is unknown
     */
    public static List<ArgumentKind> parse(String specification) {
        List<ArgumentKind> kinds = new ArrayList<>();
        for (String part : specification.split(",")) {
            String token = part.trim();
            if (!token.isEmpty()) {
                kinds.add(fromToken(token.charAt(0)));
            }
        }
        return List.copyOf(kinds);
    }

    /**
     * @param token one of {@code x}, {@code n}, {@code k}, {@code a}
     * @return the matching kind
     * @throws IllegalArgumentException if the token is unknown
     */
    public static ArgumentKind fromToken(char token) {
        for (ArgumentKind kind : values()) {
            if (kind.token == token) {
                return kind;
            }
        }
        throw new IllegalArgumentException("unknown argument kind token '" + token + "'");
    }
}
