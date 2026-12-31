/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.ATRIndicator;
import org.ta4j.core.indicators.CMOIndicator;
import org.ta4j.core.indicators.CachedIndicator;
import org.ta4j.core.indicators.ChandelierExitLongIndicator;
import org.ta4j.core.indicators.ChandelierExitShortIndicator;
import org.ta4j.core.indicators.ChopIndicator;
import org.ta4j.core.indicators.FisherIndicator;
import org.ta4j.core.indicators.IntraDayMomentumIndexIndicator;
import org.ta4j.core.indicators.MACDIndicator;
import org.ta4j.core.indicators.MassIndexIndicator;
import org.ta4j.core.indicators.NetMomentumIndicator;
import org.ta4j.core.indicators.PPOIndicator;
import org.ta4j.core.indicators.RSIIndicator;
import org.ta4j.core.indicators.ROCIndicator;
import org.ta4j.core.indicators.UlcerIndexIndicator;
import org.ta4j.core.indicators.averages.DoubleEMAIndicator;
import org.ta4j.core.indicators.averages.EMAIndicator;
import org.ta4j.core.indicators.averages.HMAIndicator;
import org.ta4j.core.indicators.averages.JMAIndicator;
import org.ta4j.core.indicators.averages.KAMAIndicator;
import org.ta4j.core.indicators.averages.KiJunV2Indicator;
import org.ta4j.core.indicators.averages.SMAIndicator;
import org.ta4j.core.indicators.averages.SMMAIndicator;
import org.ta4j.core.indicators.averages.TMAIndicator;
import org.ta4j.core.indicators.averages.TripleEMAIndicator;
import org.ta4j.core.indicators.averages.VWMAIndicator;
import org.ta4j.core.indicators.averages.WMAIndicator;
import org.ta4j.core.indicators.averages.ZLEMAIndicator;
import org.ta4j.core.indicators.adx.ADXIndicator;
import org.ta4j.core.indicators.adx.DXIndicator;
import org.ta4j.core.indicators.adx.MinusDIIndicator;
import org.ta4j.core.indicators.adx.MinusDMIndicator;
import org.ta4j.core.indicators.adx.PlusDIIndicator;
import org.ta4j.core.indicators.adx.PlusDMIndicator;
import org.ta4j.core.indicators.aroon.AroonOscillatorIndicator;
import org.ta4j.core.indicators.bollinger.BollingerBandWidthIndicator;
import org.ta4j.core.indicators.bollinger.BollingerBandsLowerIndicator;
import org.ta4j.core.indicators.bollinger.BollingerBandsMiddleIndicator;
import org.ta4j.core.indicators.bollinger.BollingerBandsUpperIndicator;
import org.ta4j.core.indicators.bollinger.PercentBIndicator;
import org.ta4j.core.indicators.candles.BearishKickerIndicator;
import org.ta4j.core.indicators.candles.BearishMarubozuIndicator;
import org.ta4j.core.indicators.candles.BullishKickerIndicator;
import org.ta4j.core.indicators.candles.BullishMarubozuIndicator;
import org.ta4j.core.indicators.candles.DarkCloudIndicator;
import org.ta4j.core.indicators.candles.DojiIndicator;
import org.ta4j.core.indicators.candles.EveningStarIndicator;
import org.ta4j.core.indicators.candles.HammerIndicator;
import org.ta4j.core.indicators.candles.HangingManIndicator;
import org.ta4j.core.indicators.candles.InvertedHammerIndicator;
import org.ta4j.core.indicators.candles.MorningStarIndicator;
import org.ta4j.core.indicators.candles.PiercingIndicator;
import org.ta4j.core.indicators.candles.ShootingStarIndicator;
import org.ta4j.core.indicators.candles.ThreeBlackCrowsIndicator;
import org.ta4j.core.indicators.candles.ThreeWhiteSoldiersIndicator;
import org.ta4j.core.indicators.donchian.DonchianChannelLowerIndicator;
import org.ta4j.core.indicators.donchian.DonchianChannelMiddleIndicator;
import org.ta4j.core.indicators.donchian.DonchianChannelUpperIndicator;
import org.ta4j.core.indicators.helpers.AmountIndicator;
import org.ta4j.core.indicators.helpers.AverageIndicator;
import org.ta4j.core.indicators.helpers.BoolAsNumberIndicator;
import org.ta4j.core.indicators.helpers.CloseLocationValueIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.ConstantIndicator;
import org.ta4j.core.indicators.helpers.CrossIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.HighestValueIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.LowestValueIndicator;
import org.ta4j.core.indicators.helpers.MedianPriceIndicator;
import org.ta4j.core.indicators.helpers.OpenPriceIndicator;
import org.ta4j.core.indicators.helpers.PreviousValueIndicator;
import org.ta4j.core.indicators.helpers.RunningTotalIndicator;
import org.ta4j.core.indicators.helpers.TRIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.helpers.VolumeIndicator;
import org.ta4j.core.indicators.ichimoku.IchimokuKijunSenIndicator;
import org.ta4j.core.indicators.ichimoku.IchimokuLineIndicator;
import org.ta4j.core.indicators.ichimoku.IchimokuSenkouSpanAIndicator;
import org.ta4j.core.indicators.ichimoku.IchimokuSenkouSpanBIndicator;
import org.ta4j.core.indicators.ichimoku.IchimokuTenkanSenIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelLowerIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelMiddleIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelUpperIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.indicators.renko.RenkoDownIndicator;
import org.ta4j.core.indicators.renko.RenkoUpIndicator;
import org.ta4j.core.indicators.renko.RenkoXIndicator;
import org.ta4j.core.indicators.trend.DownTrendIndicator;
import org.ta4j.core.indicators.trend.UpTrendIndicator;
import org.ta4j.core.indicators.numeric.UnaryOperationIndicator;
import org.ta4j.core.indicators.statistics.CorrelationCoefficientIndicator;
import org.ta4j.core.indicators.statistics.CovarianceIndicator;
import org.ta4j.core.indicators.statistics.MeanDeviationIndicator;
import org.ta4j.core.indicators.statistics.PearsonCorrelationIndicator;
import org.ta4j.core.indicators.statistics.StandardDeviationIndicator;
import org.ta4j.core.indicators.statistics.StandardErrorIndicator;
import org.ta4j.core.indicators.statistics.VarianceIndicator;
import org.ta4j.core.indicators.supertrend.SuperTrendIndicator;
import org.ta4j.core.indicators.volume.AccumulationDistributionIndicator;
import org.ta4j.core.indicators.volume.ChaikinMoneyFlowIndicator;
import org.ta4j.core.indicators.volume.IIIIndicator;
import org.ta4j.core.indicators.volume.MoneyFlowIndexIndicator;
import org.ta4j.core.indicators.volume.NVIIndicator;
import org.ta4j.core.indicators.volume.OnBalanceVolumeIndicator;
import org.ta4j.core.indicators.volume.PVIIndicator;
import org.ta4j.core.indicators.volume.TimeSegmentedVolumeIndicator;
import org.ta4j.core.indicators.volume.VWAPIndicator;
import org.ta4j.core.num.NaN;
import org.ta4j.core.num.Num;

/**
 * Indicator that is computed from a text expression.
 *
 * <p>
 * The expression is first parsed and validated (function names, arity,
 * identifiers, parentheses) and then compiled into a tree of ta4j indicators;
 * evaluation afterwards only walks that tree, so the cost of parsing/validation
 * is paid once.
 *
 * <p>
 * Two interchangeable notations are supported (and may be mixed):
 *
 * <pre>
 * SMA(Close, 10)
 * (SMA Close 10)
 * A&gt;B: (&gt; (SMA (RSI (AVG High Low) 5) 10) (RSI (AVG High Low) 5))
 *      Greater(SMA(RSI(AVG(High, Low), 5), 10), RSI(AVG(High, Low), 5))
 * </pre>
 *
 * <p>
 * Names are resolved (case-insensitive for functions) in the following order:
 * registered functions (data fields like {@code High}, {@code Low},
 * {@code Close}, indicator functions, arithmetic/logic operators) first, then
 * the parameters map (keys are parameter names, values numbers). Numeric
 * literals (e.g. the {@code 5} in {@code RSI(x, 5)}) and parameter references
 * can be used interchangeably wherever a number is expected.
 *
 * <p>
 * The value of a comparison ({@code >}, {@code >=}, {@code <}, {@code <=},
 * {@code =}, {@code !=}) or logic operator ({@code And}, {@code Or},
 * {@code Not}, {@code Xor}, {@code Nand}, {@code Nor}) is {@code 1} (true),
 * {@code 0} (false) or {@code -1} when the bar cannot be judged because one of
 * its operands is not a number. An operand is read the same way: {@code NaN}
 * and {@code -1} are unknown, {@code 0} is false and any other number is true.
 * The logic operators are the three-valued (Kleene) ones, so {@code And(0, -1)}
 * is false while {@code And(1, -1)} is unknown; {@code Mask(x)} gives the
 * classic {@code 1}/{@code 0}, treating unknown like false. A Boolean indicator
 * of the series (a candle pattern, a trend, a renko brick) reaches the
 * expression through {@link BoolAsNumberIndicator}, which uses the very same
 * encoding. Arithmetic is available through the named functions {@code Add},
 * {@code Subtract}, {@code Multiply}, {@code Divide}, {@code Min}, {@code Max},
 * {@code Abs}, {@code Sqrt}, {@code Ln}, {@code Log}, {@code Exp}, {@code Pow},
 * {@code Neg}.
 *
 * <p>
 * Nesting depth is unlimited. Most functions have several forms (overloads),
 * e.g. {@code ATR(n)} uses the bars of the series while {@code ATR(x, n)}
 * applies the same calculation to the series {@code x};
 * {@link #getFunctionSignatures()} lists all of them. New functions (wrapping
 * any custom indicator) can be added via
 * {@link #registerFunction(String, int, int, ExpressionFunction)} or
 * {@link #registerFunction(String, String, ExpressionFunction)}.
 *
 * @see <a href= "https://en.wikipedia.org/wiki/S-expression">S-expression</a>
 */
public class ExpressionIndicator extends CachedIndicator<Num> {

    /** All function forms, indexed by (case-insensitive) name. */
    private static final FunctionRegistry REGISTRY = new FunctionRegistry();

    static {
        // built-in functions first, so reflective auto-registration (which never
        // overwrites existing names) can only add new ones - runs once at startup
        BuiltinFunctions.register(REGISTRY);
        REGISTRY.autoRegister("org.ta4j.core.indicators");
        // forms that need more than one input series cannot be derived from a
        // constructor by the scanner, so they extend the scanned names afterwards
        BuiltinFunctions.registerExplicitInputForms(REGISTRY);
    }

    private final String expression;
    private final Indicator<Num> compiled;

    /**
     * Constructor without parameters map.
     *
     * @param series     the bar series
     * @param expression the expression string
     * @throws ExpressionValidationException if the expression is invalid
     */
    public ExpressionIndicator(BarSeries series, String expression) {
        this(series, expression, Map.of());
    }

    /**
     * Constructor.
     *
     * @param series     the bar series
     * @param expression the expression string, e.g.
     *                   {@code "SMA(RSI(AVG(High, Low), rsiPeriod), smaPeriod)"}
     * @param parameters map of parameter name to numeric value; may be empty but
     *                   not null
     * @throws ExpressionValidationException if the expression or the parameters are
     *                                       invalid
     */
    public ExpressionIndicator(BarSeries series, String expression, Map<String, Number> parameters) {
        super(series);
        this.expression = expression;
        ExpressionParser.Node ast = ExpressionParser.parse(expression);
        this.compiled = new Compiler(getBarSeries(), parameters == null ? Map.of() : parameters).compile(ast);
    }

    /**
     * Validates the syntax of an expression, the arity and the argument kinds of
     * every call and that every identifier is a known nullary function or a key of
     * the parameters map. A call is rejected when none of the registered forms of
     * its function matches it, e.g. {@code MACD(Close, 9)} fails because
     * {@code MACD} has the forms {@code MACD(x)} and {@code MACD(x, n, n)}. Only
     * the runtime type of an argument (which concrete indicator a nested call
     * built) is checked later, when an {@link ExpressionIndicator} is compiled
     * against a real series.
     *
     * @param expression the expression string
     * @param parameters the parameters map (may be empty)
     * @throws ExpressionValidationException on any validation error
     */
    public static void validate(String expression, Map<String, Number> parameters) {
        ExpressionParser.Node ast = ExpressionParser.parse(expression);
        new Compiler(null, parameters == null ? Map.of() : parameters).validate(ast);
    }

    /**
     * Registers a new function for all {@code ExpressionIndicator} instances,
     * accepting anything at every argument position. Every argument of a function
     * registered this way is read through {@link ExpressionArgument#indicator()} or
     * {@link ExpressionArgument#positiveInt()}.
     *
     * @param name     the function name (case-insensitive), e.g. {@code "MyInd"}
     * @param minArgs  the minimum number of arguments
     * @param maxArgs  the maximum number of arguments
     * @param function the factory building the indicator for one call
     * @throws IllegalArgumentException if the name already has a form that accepts
     *                                  everything this registration would accept
     */
    public static void registerFunction(String name, int minArgs, int maxArgs, ExpressionFunction function) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("function name must not be blank");
        }
        if (function == null || minArgs < 0 || maxArgs < minArgs) {
            throw new IllegalArgumentException("invalid function registration for '" + name + "'");
        }
        REGISTRY.register(name, FunctionRegistry.Variant.any(minArgs, maxArgs, function));
    }

    /**
     * Registers a new function with typed argument positions, e.g.
     * {@code registerFunction("MyAverage", "x,n", ...)} only accepts
     * {@code MyAverage(<series>, <period>)} while
     * {@code registerFunction(name, "n", ...)} only accepts a period and therefore
     * takes its input series from the bar series of the expression. Several calls
     * with the same name register the overloads of one function.
     *
     * @param name     the function name (case-insensitive), e.g. {@code "MyInd"}
     * @param kinds    the argument kinds, one token per position: {@code x}
     *                 indicator, {@code n} period, {@code k} number, {@code a} any
     *                 (see {@link ArgumentKind#parse(String)}); {@code ""} declares
     *                 a form without arguments
     * @param function the factory building the indicator for one call
     * @throws IllegalArgumentException if the kinds are null, unknown, or the name
     *                                  already has a form accepting the same
     *                                  arguments
     * @since 0.22.3
     */
    public static void registerFunction(String name, String kinds, ExpressionFunction function) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("function name must not be blank");
        }
        if (function == null || kinds == null) {
            throw new IllegalArgumentException("invalid function registration for '" + name + "'");
        }
        REGISTRY.register(name, FunctionRegistry.Variant.of(kinds, function));
    }

    /**
     * Reflectively scans additional packages (recursively) for indicator classes
     * with canonical constructor signatures and registers them as functions,
     * without overwriting existing names. The default package
     * {@code org.ta4j.core.indicators} is already scanned once at startup; use this
     * method for indicator classes in your own packages.
     *
     * @param packages the packages to scan
     * @return the number of newly registered functions
     */
    public static int autoRegisterFunctions(String... packages) {
        return REGISTRY.autoRegister((String[]) packages.clone());
    }

    /** @return all currently registered function names */
    public static Set<String> getFunctionNames() {
        return REGISTRY.names();
    }

    /**
     * @return every registered function form, sorted by name and then by arity,
     *         e.g. {@code MACD(x)}, {@code MACD(x, n, n)}; {@code x} is a series,
     *         {@code n} a positive integer constant, {@code k} a number and
     *         {@code a} any argument (see {@link ArgumentKind})
     * @since 0.22.3
     */
    public static List<FunctionSignature> getFunctionSignatures() {
        return REGISTRY.signatures();
    }

    /** @return the original expression string */
    public String getExpression() {
        return expression;
    }

    @Override
    protected Num calculate(int index) {
        return compiled.getValue(index);
    }

    @Override
    public int getCountOfUnstableBars() {
        return compiled.getCountOfUnstableBars();
    }

    @Override
    public String toString() {
        return "ExpressionIndicator: " + expression;
    }

    // ------------------------------------------------------------- compiler

    /**
     * Compiles the parsed AST into a tree of ta4j indicators, validating names,
     * arity and argument types on the way.
     */
    private static final class Compiler {

        private final BarSeries series;
        private final Map<String, Number> parameters;

        Compiler(BarSeries series, Map<String, Number> parameters) {
            this.series = series;
            this.parameters = parameters;
        }

        /** Structural validation only (no series required). */
        void validate(ExpressionParser.Node node) {
            if (node instanceof ExpressionParser.NumberNode) {
                return;
            }
            if (node instanceof ExpressionParser.NameNode name) {
                resolveName(name);
                return;
            }
            ExpressionParser.CallNode call = (ExpressionParser.CallNode) node;
            requireForm(call);
            for (ExpressionParser.Node arg : call.args) {
                validate(arg);
            }
        }

        Indicator<Num> compile(ExpressionParser.Node node) {
            if (series == null) {
                throw new IllegalStateException("compilation requires a bar series");
            }
            if (node instanceof ExpressionParser.NumberNode number) {
                return new ConstantIndicator<>(series, series.numFactory().numOf(number.value));
            }
            if (node instanceof ExpressionParser.NameNode name) {
                return resolveNameToIndicator(name);
            }
            ExpressionParser.CallNode call = (ExpressionParser.CallNode) node;
            requireForm(call);
            List<ExpressionArgument> args = new ArrayList<>(call.args.size());
            for (ExpressionParser.Node arg : call.args) {
                if (arg instanceof ExpressionParser.NumberNode number) {
                    args.add(ExpressionArgument.ofConstant(series.numFactory().numOf(number.value), series));
                } else if (arg instanceof ExpressionParser.NameNode name && isParameterReference(name)) {
                    args.add(
                            ExpressionArgument.ofConstant(series.numFactory().numOf(findParameter(name.name)), series));
                } else {
                    args.add(ExpressionArgument.ofIndicator(compile(arg)));
                }
            }
            // the concrete argument values may select a more specific form than the
            // one the syntactic check accepted (e.g. an RSIIndicator argument)
            FunctionRegistry.Group group = REGISTRY.get(call.name);
            FunctionRegistry.Variant resolved = group.resolve(args);
            if (resolved == null) {
                String hint = group.explainMismatch(args);
                throw new ExpressionValidationException(noFormMessage(call, group) + (hint == null ? "" : " - " + hint),
                        call.namePosition);
            }
            return build(resolved, args, call.name, call.namePosition);
        }

        /**
         * Checks the name, the arity and the argument kinds of a call without a bar
         * series.
         */
        private void requireForm(ExpressionParser.CallNode call) {
            FunctionRegistry.Group group = REGISTRY.get(call.name);
            if (group == null) {
                throw new ExpressionValidationException("unknown function '" + call.name + "'", call.namePosition);
            }
            int count = call.args.size();
            if (count < group.minArgs() || count > group.maxArgs()) {
                throw new ExpressionValidationException("function '" + call.name + "' expects " + describeArity(group)
                        + " argument(s) but got " + count + " (forms: " + group.describeForms() + ")",
                        call.namePosition);
            }
            List<Boolean> numbers = argumentShapes(call.args);
            for (FunctionRegistry.Variant variant : group.variants()) {
                if (variant.acceptsShape(count, numbers)) {
                    return;
                }
            }
            throw new ExpressionValidationException(noFormMessage(call, group), call.namePosition);
        }

        /** One flag per argument: true for a numeric constant, false for a series. */
        private List<Boolean> argumentShapes(List<ExpressionParser.Node> args) {
            List<Boolean> numbers = new ArrayList<>(args.size());
            for (ExpressionParser.Node arg : args) {
                numbers.add(arg instanceof ExpressionParser.NumberNode
                        || (arg instanceof ExpressionParser.NameNode name && isParameterReference(name)));
            }
            return numbers;
        }

        private static String describeArity(FunctionRegistry.Group group) {
            int minArgs = group.minArgs();
            int maxArgs = group.maxArgs();
            if (maxArgs == FunctionSignature.UNBOUNDED) {
                return "at least " + minArgs;
            }
            return minArgs == maxArgs ? String.valueOf(minArgs) : "between " + minArgs + " and " + maxArgs;
        }

        private static String noFormMessage(ExpressionParser.CallNode call, FunctionRegistry.Group group) {
            return "function '" + call.name + "' has no form for these arguments (forms: " + group.describeForms()
                    + ", where x is a series, n a positive integer, k a number" + " and a any argument)";
        }

        /** Validates a bare name: nullary function or parameter. */
        private void resolveName(ExpressionParser.NameNode name) {
            FunctionRegistry.Group group = REGISTRY.get(name.name);
            if (group != null) {
                if (group.resolve(List.of()) == null && findParameter(name.name) == null) {
                    throw new ExpressionValidationException(
                            "function '" + name.name + "' requires arguments (write it as '" + name.name
                                    + "(...)') or define a parameter named '" + name.name + "'",
                            name.position);
                }
                return;
            }
            if (findParameter(name.name) == null) {
                throw new ExpressionValidationException("unknown identifier '" + name.name + "'", name.position);
            }
        }

        private Indicator<Num> resolveNameToIndicator(ExpressionParser.NameNode name) {
            FunctionRegistry.Group group = REGISTRY.get(name.name);
            if (group != null) {
                FunctionRegistry.Variant nullary = group.resolve(List.of());
                if (nullary != null) {
                    return build(nullary, List.of(), name.name, name.position);
                }
            }
            Number parameter = findParameter(name.name);
            if (parameter != null) {
                return new ConstantIndicator<>(series, series.numFactory().numOf(parameter));
            }
            if (group != null) {
                throw new ExpressionValidationException(
                        "function '" + name.name + "' requires arguments but none were given", name.position);
            }
            throw new ExpressionValidationException("unknown identifier '" + name.name + "'", name.position);
        }

        private Indicator<Num> build(FunctionRegistry.Variant form, List<ExpressionArgument> args, String name,
                int position) {
            try {
                return form.function().apply(args, series);
            } catch (ExpressionValidationException | IllegalArgumentException e) {
                throw new ExpressionValidationException(e.getMessage() + " [in call to '" + name + "']", position);
            }
        }

        private Number findParameter(String name) {
            Number value = parameters.get(name);
            if (value != null) {
                return value;
            }
            for (Map.Entry<String, Number> entry : parameters.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name)) {
                    return entry.getValue();
                }
            }
            return null;
        }

        /** A bare name that is a parameter and not a registered function. */
        private boolean isParameterReference(ExpressionParser.NameNode name) {
            return REGISTRY.get(name.name) == null && findParameter(name.name) != null;
        }
    }

    // --------------------------------------------------- generic indicators

    /**
     * Applies a double unary operator (used for functions not covered by the
     * built-in unary/binary operations, e.g. trig, exp, comparisons).
     */
    static final class Map1Indicator extends CachedIndicator<Num> {
        private final Indicator<Num> operand;
        private final DoubleUnaryOperator operator;

        Map1Indicator(Indicator<Num> operand, DoubleUnaryOperator operator) {
            super(operand);
            this.operand = operand;
            this.operator = operator;
        }

        @Override
        protected Num calculate(int index) {
            double result = operator.applyAsDouble(operand.getValue(index).doubleValue());
            return toNum(result);
        }

        private Num toNum(double result) {
            if (Double.isNaN(result) || Double.isInfinite(result)) {
                return NaN.NaN;
            }
            return getBarSeries().numFactory().numOf(result);
        }

        @Override
        public int getCountOfUnstableBars() {
            return operand.getCountOfUnstableBars();
        }
    }

    /**
     * Applies a double binary operator (comparisons, logic, div, etc.).
     */
    static final class Map2Indicator extends CachedIndicator<Num> {
        private final Indicator<Num> left;
        private final Indicator<Num> right;
        private final DoubleBinaryOperator operator;

        Map2Indicator(Indicator<Num> left, Indicator<Num> right, DoubleBinaryOperator operator) {
            super(left);
            this.left = left;
            this.right = right;
            this.operator = operator;
        }

        @Override
        protected Num calculate(int index) {
            double result = operator.applyAsDouble(left.getValue(index).doubleValue(),
                    right.getValue(index).doubleValue());
            if (Double.isNaN(result) || Double.isInfinite(result)) {
                return NaN.NaN;
            }
            return getBarSeries().numFactory().numOf(result);
        }

        @Override
        public int getCountOfUnstableBars() {
            return Math.max(left.getCountOfUnstableBars(), right.getCountOfUnstableBars());
        }
    }

    // ------------------------------------------------------------ arguments

    private static Indicator<Num> indicator(List<ExpressionArgument> args, int i) {
        return args.get(i).indicator();
    }

    private static int period(List<ExpressionArgument> args, int i) {
        return args.get(i).positiveInt();
    }

    /**
     * Definition and registration of all built-in functions.
     */
    private static final class BuiltinFunctions {

        /**
         * Multiplier of the standard deviation in
         * {@code BollingerUpper/Lower/PercentB(x, n)}.
         */
        private static final double DEFAULT_BOLLINGER_K = 2;
        /**
         * A logical {@code true}, the same encoding as the one of
         * {@link BoolAsNumberIndicator}.
         */
        private static final double TRUE_VALUE = BoolAsNumberIndicator.TRUE;
        /** A logical {@code false}. */
        private static final double FALSE_VALUE = BoolAsNumberIndicator.FALSE;
        /** A bar that cannot be judged because an operand is not a number. */
        private static final double UNKNOWN_VALUE = BoolAsNumberIndicator.UNKNOWN;

        private static final DoubleBinaryOperator GREATER = (a, b) -> a > b ? TRUE_VALUE : FALSE_VALUE;
        private static final DoubleBinaryOperator GREATER_OR_EQUAL = (a, b) -> a >= b ? TRUE_VALUE : FALSE_VALUE;
        private static final DoubleBinaryOperator LESS = (a, b) -> a < b ? TRUE_VALUE : FALSE_VALUE;
        private static final DoubleBinaryOperator LESS_OR_EQUAL = (a, b) -> a <= b ? TRUE_VALUE : FALSE_VALUE;
        private static final DoubleBinaryOperator EQUAL = (a, b) -> a == b ? TRUE_VALUE : FALSE_VALUE;
        private static final DoubleBinaryOperator NOT_EQUAL = (a, b) -> a != b ? TRUE_VALUE : FALSE_VALUE;
        /** Signal line period of {@code MACDHist(x)}. */
        private static final int DEFAULT_MACD_SIGNAL = 9;
        /** Phase of {@code JMA(x, n)}: the neutral phase of Jouini/Mastorakis' JMA. */
        private static final double DEFAULT_JMA_PHASE = 50;
        /** Smoothing power of {@code JMA(x, n)}. */
        private static final double DEFAULT_JMA_POWER = 2;

        static void register(FunctionRegistry functions) {

            // --- data fields -------------------------------------------------
            reg(functions, "High", "", (args, s) -> new HighPriceIndicator(s));
            reg(functions, "Low", "", (args, s) -> new LowPriceIndicator(s));
            reg(functions, "Open", "", (args, s) -> new OpenPriceIndicator(s));
            reg(functions, "Close", "", (args, s) -> new ClosePriceIndicator(s));
            reg(functions, "Volume", "", (args, s) -> new VolumeIndicator(s));
            reg(functions, "Amount", "", (args, s) -> new AmountIndicator(s));
            reg(functions, "TypicalPrice", "", (args, s) -> new TypicalPriceIndicator(s));
            reg(functions, "MedianPrice", "", (args, s) -> new MedianPriceIndicator(s));

            // --- arithmetic --------------------------------------------------
            regVarArgs(functions, "Add", "a,a", (args, s) -> fold(args, BinaryOperationIndicator::sum));
            reg(functions, "Subtract", "x,x",
                    (args, s) -> BinaryOperationIndicator.difference(indicator(args, 0), indicator(args, 1)));
            regVarArgs(functions, "Multiply", "a,a", (args, s) -> fold(args, BinaryOperationIndicator::product));
            reg(functions, "Divide", "x,x",
                    (args, s) -> BinaryOperationIndicator.quotient(indicator(args, 0), indicator(args, 1)));
            regVarArgs(functions, "Min", "a,a", (args, s) -> fold(args, BinaryOperationIndicator::min));
            regVarArgs(functions, "Max", "a,a", (args, s) -> fold(args, BinaryOperationIndicator::max));
            regVarArgs(functions, "Avg", "a,a",
                    (args, s) -> new AverageIndicator(args.stream().map(ExpressionArgument::indicator).toList()));
            reg(functions, "Abs", "x", (args, s) -> UnaryOperationIndicator.abs(indicator(args, 0)));
            reg(functions, "Sqrt", "x", (args, s) -> UnaryOperationIndicator.sqrt(indicator(args, 0)));
            reg(functions, "Ln", "x", (args, s) -> UnaryOperationIndicator.log(indicator(args, 0)));
            reg(functions, "Neg", "x", (args, s) -> new Map1Indicator(indicator(args, 0), v -> -v));
            reg(functions, "Exp", "x", (args, s) -> new Map1Indicator(indicator(args, 0), Math::exp));
            reg(functions, "Log", "x", (args, s) -> new Map1Indicator(indicator(args, 0), Math::log10));
            reg(functions, "Pow", "x,n", (args, s) -> {
                int exponent = period(args, 1);
                return UnaryOperationIndicator.pow(indicator(args, 0), exponent);
            });
            reg(functions, "Modulo", "x,x",
                    (args, s) -> new Map2Indicator(indicator(args, 0), indicator(args, 1), (a, b) -> a % b));

            // --- comparisons (yield 1 = true, 0 = false, -1 = unknown) --------
            reg(functions, ">", "x,x", (args, s) -> compare(args, GREATER));
            reg(functions, "Greater", "x,x", (args, s) -> compare(args, GREATER));
            reg(functions, "GreaterThan", "x,x", (args, s) -> compare(args, GREATER));
            reg(functions, ">=", "x,x", (args, s) -> compare(args, GREATER_OR_EQUAL));
            reg(functions, "GreaterOrEqual", "x,x", (args, s) -> compare(args, GREATER_OR_EQUAL));
            reg(functions, "<", "x,x", (args, s) -> compare(args, LESS));
            reg(functions, "Less", "x,x", (args, s) -> compare(args, LESS));
            reg(functions, "LessThan", "x,x", (args, s) -> compare(args, LESS));
            reg(functions, "<=", "x,x", (args, s) -> compare(args, LESS_OR_EQUAL));
            reg(functions, "LessOrEqual", "x,x", (args, s) -> compare(args, LESS_OR_EQUAL));
            reg(functions, "=", "x,x", (args, s) -> compare(args, EQUAL));
            reg(functions, "Equal", "x,x", (args, s) -> compare(args, EQUAL));
            reg(functions, "!=", "x,x", (args, s) -> compare(args, NOT_EQUAL));
            reg(functions, "NotEqual", "x,x", (args, s) -> compare(args, NOT_EQUAL));

            // --- logic (three-valued: 1 = true, 0 = false, -1 = unknown) ------
            regVarArgs(functions, "And", "a,a", (args, s) -> foldLogic(args, Truth::and));
            regVarArgs(functions, "Or", "a,a", (args, s) -> foldLogic(args, Truth::or));
            reg(functions, "Not", "x",
                    (args, s) -> new Map1Indicator(indicator(args, 0), v -> Truth.of(v).not().value()));
            // the classic 1/0 mask: a true condition is 1, everything else is 0
            reg(functions, "Mask", "x", (args, s) -> new Map1Indicator(indicator(args, 0),
                    v -> Truth.of(v) == Truth.TRUE ? TRUE_VALUE : FALSE_VALUE));

            // --- moving averages ----------------------------------------------
            reg(functions, "SMA", "x,n", (args, s) -> new SMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "EMA", "x,n", (args, s) -> new EMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "WMA", "x,n", (args, s) -> new WMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "HMA", "x,n", (args, s) -> new HMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "DEMA", "x,n", (args, s) -> new DoubleEMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "TEMA", "x,n", (args, s) -> new TripleEMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "ZLEMA", "x,n", (args, s) -> new ZLEMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "TMA", "x,n", (args, s) -> new TMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "SMMA", "x,n", (args, s) -> new SMMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "KAMA", "x", (args, s) -> new KAMAIndicator(indicator(args, 0)));
            reg(functions, "KAMA", "x,n", (args, s) -> new KAMAIndicator(indicator(args, 0), period(args, 1),
                    period(args, 1), period(args, 1)));
            reg(functions, "KAMA", "x,n,n", (args, s) -> new KAMAIndicator(indicator(args, 0), period(args, 1),
                    period(args, 2), period(args, 2)));
            reg(functions, "VWMA", "x,n", (args, s) -> new VWMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "JMA", "x,n", (args, s) -> new JMAIndicator(indicator(args, 0), period(args, 1),
                    DEFAULT_JMA_PHASE, DEFAULT_JMA_POWER));
            reg(functions, "JMA", "x,n,k,k", (args, s) -> new JMAIndicator(indicator(args, 0), period(args, 1),
                    args.get(2).number().doubleValue(), args.get(3).number().doubleValue()));
            reg(functions, "KiJunV2", "x,x,n",
                    (args, s) -> new KiJunV2Indicator(indicator(args, 0), indicator(args, 1), period(args, 2)));

            // --- NSTRDIND "Library of Technical Analysis Indicators" name aliases ---
            // Doc abbreviations that are valid identifiers and do not collide are exposed
            // verbatim. "MovAvg" stands for the doc's "Avg" (simple moving average) because
            // the bare token "Avg" is already the arithmetic mean above. Doc names
            // containing
            // '%' or spaces (Stoch%K, MACD Signal, BB %B) are not valid tokens and keep the
            // ta4j identifiers instead.
            reg(functions, "MovAvg", "x,n", (args, s) -> new SMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "ExpAvg", "x,n", (args, s) -> new EMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "LinWgtAvg", "x,n", (args, s) -> new WMAIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "VolWgtAvg", "x,n", (args, s) -> new VWMAIndicator(indicator(args, 0), period(args, 1)));

            // --- NSTRDIND operator-function forms: single-name token, operands in parens
            // ---
            // The operator is ONE identifier token whose name encodes the operation
            // (e.g. "A>B"), and its two operands go in the parentheses:
            // A>B(Close, SMA(Close, 10)) -> Close > SMA(Close, 10)
            // The lexer already reads such a token as a single word (its characters are
            // valid
            // identifier characters); it is matched as an ordinary function name, so the
            // whole
            // language stays functional (no infix parser). Logic stays And/Or/Not (a word
            // like
            // "and" cannot carry operands in this style because identifiers contain no
            // spaces).
            reg(functions, "A>B", "x,x", (args, s) -> compare(args, GREATER));
            reg(functions, "A>=B", "x,x", (args, s) -> compare(args, GREATER_OR_EQUAL));
            reg(functions, "A<B", "x,x", (args, s) -> compare(args, LESS));
            reg(functions, "A<=B", "x,x", (args, s) -> compare(args, LESS_OR_EQUAL));
            reg(functions, "A=B", "x,x", (args, s) -> compare(args, EQUAL));
            reg(functions, "A!=B", "x,x", (args, s) -> compare(args, NOT_EQUAL));
            reg(functions, "A<>B", "x,x", (args, s) -> compare(args, NOT_EQUAL));
            reg(functions, "A+B", "x,x",
                    (args, s) -> BinaryOperationIndicator.sum(indicator(args, 0), indicator(args, 1)));
            reg(functions, "A-B", "x,x",
                    (args, s) -> BinaryOperationIndicator.difference(indicator(args, 0), indicator(args, 1)));
            reg(functions, "A*B", "x,x",
                    (args, s) -> BinaryOperationIndicator.product(indicator(args, 0), indicator(args, 1)));
            reg(functions, "A/B", "x,x",
                    (args, s) -> BinaryOperationIndicator.quotient(indicator(args, 0), indicator(args, 1)));
            reg(functions, "A%B", "x,x",
                    (args, s) -> new Map2Indicator(indicator(args, 0), indicator(args, 1), (a, b) -> a % b));

            // --- oscillators / channels ----------------------------------------
            reg(functions, "RSI", "x,n", (args, s) -> new RSIIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "CMO", "x,n", (args, s) -> new CMOIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "ROC", "x,n", (args, s) -> new ROCIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "Momentum", "x,n", (args, s) -> BinaryOperationIndicator.difference(indicator(args, 0),
                    new PreviousValueIndicator(indicator(args, 0), period(args, 1))));
            reg(functions, "UlcerIndex", "x,n",
                    (args, s) -> new UlcerIndexIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "Fisher", "x,n", (args, s) -> new FisherIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "NetMomentum", "x,n,k", (args, s) -> new NetMomentumIndicator(indicator(args, 0),
                    period(args, 1), args.get(2).number().doubleValue()));
            reg(functions, "NetMomentum", "x,n,k,k", (args, s) -> new NetMomentumIndicator(indicator(args, 0),
                    period(args, 1), args.get(2).number().doubleValue(), args.get(3).number().doubleValue()));
            reg(functions, "MACD", "x", (args, s) -> new MACDIndicator(indicator(args, 0)));
            reg(functions, "MACD", "x,n,n",
                    (args, s) -> new MACDIndicator(indicator(args, 0), period(args, 1), period(args, 2)));
            reg(functions, "MACDSignal", "x,n",
                    (args, s) -> new EMAIndicator(new MACDIndicator(indicator(args, 0)), period(args, 1)));
            reg(functions, "MACDSignal", "x,n,n,n", (args, s) -> new EMAIndicator(
                    new MACDIndicator(indicator(args, 0), period(args, 2), period(args, 3)), period(args, 1)));
            reg(functions, "MACDHist", "x", (args, s) -> macdHistogram(args, DEFAULT_MACD_SIGNAL, 12, 26));
            reg(functions, "MACDHist", "x,n", (args, s) -> macdHistogram(args, period(args, 1), 12, 26));
            reg(functions, "MACDHist", "x,n,n,n",
                    (args, s) -> macdHistogram(args, period(args, 1), period(args, 2), period(args, 3)));
            reg(functions, "PPO", "x", (args, s) -> new PPOIndicator(indicator(args, 0)));
            reg(functions, "PPO", "x,n,n",
                    (args, s) -> new PPOIndicator(indicator(args, 0), period(args, 1), period(args, 2)));
            reg(functions, "BollingerUpper", "x,n", (args, s) -> bollingerUpper(args));
            reg(functions, "BollingerUpper", "x,n,k", (args, s) -> bollingerUpper(args));
            reg(functions, "BollingerLower", "x,n", (args, s) -> bollingerLower(args));
            reg(functions, "BollingerLower", "x,n,k", (args, s) -> bollingerLower(args));
            reg(functions, "BollingerBandWidth", "x,n",
                    (args, s) -> new BollingerBandWidthIndicator(bollingerUpper(args), bollingerMiddle(args),
                            bollingerLower(args)));
            reg(functions, "BollingerBandWidth", "x,n,k",
                    (args, s) -> new BollingerBandWidthIndicator(bollingerUpper(args), bollingerMiddle(args),
                            bollingerLower(args)));
            reg(functions, "BollingerMiddle", "x,n", (args, s) -> bollingerMiddle(args));
            reg(functions, "BollingerPercentB", "x,n",
                    (args, s) -> new PercentBIndicator(indicator(args, 0), period(args, 1), DEFAULT_BOLLINGER_K));
            reg(functions, "BollingerPercentB", "x,n,k", (args, s) -> new PercentBIndicator(indicator(args, 0),
                    period(args, 1), args.get(2).number().doubleValue()));
            reg(functions, "KeltnerUpper", "x,n,k", (args, s) -> new KeltnerChannelUpperIndicator(keltnerMiddle(args),
                    args.get(2).number().doubleValue(), period(args, 1)));
            reg(functions, "KeltnerUpper", "x,n,n,k", (args, s) -> new KeltnerChannelUpperIndicator(keltnerMiddle(args),
                    args.get(3).number().doubleValue(), period(args, 2)));
            reg(functions, "KeltnerLower", "x,n,k", (args, s) -> new KeltnerChannelLowerIndicator(keltnerMiddle(args),
                    args.get(2).number().doubleValue(), period(args, 1)));
            reg(functions, "KeltnerLower", "x,n,n,k", (args, s) -> new KeltnerChannelLowerIndicator(keltnerMiddle(args),
                    args.get(3).number().doubleValue(), period(args, 2)));
            reg(functions, "DonchianUpper", "n", (args, s) -> new DonchianChannelUpperIndicator(s, period(args, 0)));
            reg(functions, "DonchianLower", "n", (args, s) -> new DonchianChannelLowerIndicator(s, period(args, 0)));
            reg(functions, "DonchianMiddle", "n", (args, s) -> new DonchianChannelMiddleIndicator(s, period(args, 0)));
            reg(functions, "SuperTrend", "", (args, s) -> new SuperTrendIndicator(s));
            reg(functions, "SuperTrend", "n,k",
                    (args, s) -> new SuperTrendIndicator(s, period(args, 0), args.get(1).number().doubleValue()));

            // --- volume ----------------------------------------------------------
            reg(functions, "OBV", "", (args, s) -> new OnBalanceVolumeIndicator(s));
            reg(functions, "MFI", "n", (args, s) -> new MoneyFlowIndexIndicator(s, period(args, 0)));

            // --- statistics / helpers ---------------------------------------------
            reg(functions, "StdDev", "x,n",
                    (args, s) -> new StandardDeviationIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "Variance", "x,n", (args, s) -> new VarianceIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "MeanDev", "x,n",
                    (args, s) -> new MeanDeviationIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "StdErr", "x,n",
                    (args, s) -> new StandardErrorIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "MaxValue", "x,n",
                    (args, s) -> new HighestValueIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "MinValue", "x,n",
                    (args, s) -> new LowestValueIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "Lag", "x", (args, s) -> new PreviousValueIndicator(indicator(args, 0)));
            reg(functions, "Lag", "x,n", (args, s) -> new PreviousValueIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "Sum", "x,n", (args, s) -> new RunningTotalIndicator(indicator(args, 0), period(args, 1)));

            // --- trigonometry (NSTRDIND: degrees + radians) ---------------------
            reg(functions, "Sin", "x", (args, s) -> UnaryOperationIndicator.sin(indicator(args, 0)));
            reg(functions, "Cos", "x", (args, s) -> UnaryOperationIndicator.cos(indicator(args, 0)));
            reg(functions, "Tan", "x", (args, s) -> UnaryOperationIndicator.tan(indicator(args, 0)));
            reg(functions, "ASin", "x", (args, s) -> UnaryOperationIndicator.asin(indicator(args, 0)));
            reg(functions, "ACos", "x", (args, s) -> UnaryOperationIndicator.acos(indicator(args, 0)));
            reg(functions, "ATan", "x", (args, s) -> UnaryOperationIndicator.atan(indicator(args, 0)));
            reg(functions, "Sinh", "x", (args, s) -> UnaryOperationIndicator.sinh(indicator(args, 0)));
            reg(functions, "Cosh", "x", (args, s) -> UnaryOperationIndicator.cosh(indicator(args, 0)));
            reg(functions, "Tanh", "x", (args, s) -> UnaryOperationIndicator.tanh(indicator(args, 0)));
            reg(functions, "SinD", "x", (args, s) -> UnaryOperationIndicator.sinD(indicator(args, 0)));
            reg(functions, "CosD", "x", (args, s) -> UnaryOperationIndicator.cosD(indicator(args, 0)));
            reg(functions, "TanD", "x", (args, s) -> UnaryOperationIndicator.tanD(indicator(args, 0)));
            reg(functions, "ASinD", "x", (args, s) -> UnaryOperationIndicator.asinD(indicator(args, 0)));
            reg(functions, "ACosD", "x", (args, s) -> UnaryOperationIndicator.acosD(indicator(args, 0)));
            reg(functions, "ATanD", "x", (args, s) -> UnaryOperationIndicator.atanD(indicator(args, 0)));
            reg(functions, "SinhD", "x", (args, s) -> UnaryOperationIndicator.sinhD(indicator(args, 0)));
            reg(functions, "CoshD", "x", (args, s) -> UnaryOperationIndicator.coshD(indicator(args, 0)));
            reg(functions, "TanhD", "x", (args, s) -> UnaryOperationIndicator.tanhD(indicator(args, 0)));

            // --- remaining NSTRDIND logic operators -----------------------------
            reg(functions, "Xor", "x,x", (args, s) -> logic(args, Truth::xor));
            reg(functions, "Nand", "x,x", (args, s) -> logic(args, (a, b) -> a.and(b).not()));
            reg(functions, "Nor", "x,x", (args, s) -> logic(args, (a, b) -> a.or(b).not()));

            // --- XY regression (NSTRDIND: Linear XY Regression) ------------------
            reg(functions, "XYRegressionR", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.R));
            reg(functions, "XYRegressionRSquared", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.R_SQUARED));
            reg(functions, "XYRegressionSlope", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.SLOPE));
            reg(functions, "XYRegressionIntercept", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.Y_INTERCEPT));
            reg(functions, "XYRegressionXIntercept", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.X_INTERCEPT));
            reg(functions, "XYRegressionStdError", "x,x,n", (args, s) -> xyRegression(args, s,
                    org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType.STD_ERROR));

            // --- two-series statistics (NSTRDIND: Correlation / Covariance) ----
            reg(functions, "Covariance", "x,x,n",
                    (args, s) -> new CovarianceIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "Correlation", "x,x,n", (args, s) -> new CorrelationCoefficientIndicator(indicator(args, 0),
                    indicator(args, 1), period(args, 2)));
            reg(functions, "CorrelationCoefficient", "x,x,n", (args,
                    s) -> new CorrelationCoefficientIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "PearsonCorrelation", "x,x,n", (args,
                    s) -> new PearsonCorrelationIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
        }

        /**
         * MACD histogram: the MACD line minus its signal line (EMA of the MACD line).
         */
        private static Indicator<Num> macdHistogram(List<ExpressionArgument> args, int signalBarCount,
                int shortBarCount, int longBarCount) {
            MACDIndicator macd = new MACDIndicator(indicator(args, 0), shortBarCount, longBarCount);
            return BinaryOperationIndicator.difference(macd, new EMAIndicator(macd, signalBarCount));
        }

        /**
         * Middle Keltner line: EMA of the (first) input series over the first period.
         */
        private static KeltnerChannelMiddleIndicator keltnerMiddle(List<ExpressionArgument> args) {
            return new KeltnerChannelMiddleIndicator(indicator(args, 0), period(args, 1));
        }

        private static Indicator<Num> xyRegression(List<ExpressionArgument> args, BarSeries series,
                org.ta4j.core.indicators.statistics.XYRegressionIndicator.XYRegressionType type) {
            return new org.ta4j.core.indicators.statistics.XYRegressionIndicator(indicator(args, 0), indicator(args, 1),
                    period(args, 2), type);
        }

        /**
         * Registers the forms that take more than one input series. They are registered
         * after {@link FunctionRegistry#autoRegister(String...)} because most of them
         * extend the names the scan derived from the indicator classes.
         *
         * @param functions the registry to add the forms to
         */
        static void registerExplicitInputForms(FunctionRegistry functions) {

            // --- price structure ---------------------------------------------
            reg(functions, "TR", "x,x,x",
                    (args, s) -> new TRIndicator(indicator(args, 0), indicator(args, 1), indicator(args, 2)));
            reg(functions, "ATR", "x,x,x,n", (args, s) -> new ATRIndicator(indicator(args, 0), indicator(args, 1),
                    indicator(args, 2), period(args, 3)));
            reg(functions, "MedianPrice", "x,x",
                    (args, s) -> new MedianPriceIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "TypicalPrice", "x,x,x",
                    (args, s) -> new TypicalPriceIndicator(indicator(args, 0), indicator(args, 1), indicator(args, 2)));
            reg(functions, "CloseLocationValue", "x,x,x", (args,
                    s) -> new CloseLocationValueIndicator(indicator(args, 0), indicator(args, 1), indicator(args, 2)));
            reg(functions, "PlusDM", "x,x", (args, s) -> new PlusDMIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "MinusDM", "x,x", (args, s) -> new MinusDMIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "PlusDI", "x,x,n",
                    (args, s) -> new PlusDIIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "MinusDI", "x,x,n",
                    (args, s) -> new MinusDIIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "DX", "x,x", (args, s) -> new DXIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "ADX", "x,x,n",
                    (args, s) -> new ADXIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "AroonOscillator", "x,x",
                    (args, s) -> new AroonOscillatorIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "DonchianUpper", "x,n",
                    (args, s) -> new DonchianChannelUpperIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "DonchianLower", "x,n",
                    (args, s) -> new DonchianChannelLowerIndicator(indicator(args, 0), period(args, 1)));
            reg(functions, "DonchianMiddle", "x,x",
                    (args, s) -> new DonchianChannelMiddleIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "DonchianChannelMiddle", "x,x",
                    (args, s) -> new DonchianChannelMiddleIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "ChandelierExitLong", "x,x,k",
                    (args, s) -> new ChandelierExitLongIndicator(indicator(args, 0), indicator(args, 1),
                            args.get(2).number().doubleValue()));
            reg(functions, "ChandelierExitShort", "x,x,k",
                    (args, s) -> new ChandelierExitShortIndicator(indicator(args, 0), indicator(args, 1),
                            args.get(2).number().doubleValue()));
            reg(functions, "Chop", "x,x,x,n,n", (args, s) -> new ChopIndicator(indicator(args, 0), indicator(args, 1),
                    indicator(args, 2), period(args, 3), period(args, 4)));
            reg(functions, "MassIndex", "x,x,n,n", (args, s) -> new MassIndexIndicator(indicator(args, 0),
                    indicator(args, 1), period(args, 2), period(args, 3)));
            reg(functions, "IntraDayMomentumIndex", "x,x,n", (args,
                    s) -> new IntraDayMomentumIndexIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "IchimokuLine", "x,x,n",
                    (args, s) -> new IchimokuLineIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "IchimokuTenkanSen", "x,x,n", (args, s) -> new IchimokuTenkanSenIndicator(indicator(args, 0),
                    indicator(args, 1), period(args, 2)));
            reg(functions, "IchimokuKijunSen", "x,x,n", (args, s) -> new IchimokuKijunSenIndicator(indicator(args, 0),
                    indicator(args, 1), period(args, 2)));
            reg(functions, "IchimokuSenkouSpanA", "x,x,n", (args,
                    s) -> new IchimokuSenkouSpanAIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "IchimokuSenkouSpanB", "x,x,n,n",
                    (args, s) -> new IchimokuSenkouSpanBIndicator(indicator(args, 0), indicator(args, 1),
                            period(args, 2), period(args, 3)));

            // --- volume -------------------------------------------------------
            reg(functions, "OBV", "x,x",
                    (args, s) -> new OnBalanceVolumeIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "OnBalanceVolume", "x,x",
                    (args, s) -> new OnBalanceVolumeIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "NVI", "x,x", (args, s) -> new NVIIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "PVI", "x,x", (args, s) -> new PVIIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "VWAP", "x,x,n",
                    (args, s) -> new VWAPIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "MFI", "x,x,n",
                    (args, s) -> new MoneyFlowIndexIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "TimeSegmentedVolume", "x,x,n", (args,
                    s) -> new TimeSegmentedVolumeIndicator(indicator(args, 0), indicator(args, 1), period(args, 2)));
            reg(functions, "AccumulationDistribution", "x,x",
                    (args, s) -> new AccumulationDistributionIndicator(indicator(args, 0), indicator(args, 1)));
            reg(functions, "ChaikinMoneyFlow", "x,x,n", (args, s) -> new ChaikinMoneyFlowIndicator(indicator(args, 0),
                    indicator(args, 1), period(args, 2)));
            reg(functions, "III", "x,x,x,x", (args, s) -> new IIIIndicator(indicator(args, 0), indicator(args, 1),
                    indicator(args, 2), indicator(args, 3)));

            // --- Boolean signals ----------------------------------------------
            // Candle patterns, trends and renko bricks signal Boolean; the scan registers
            // their default forms and encodes the result with BoolAsNumberIndicator
            // (1 = true, 0 = false, -1 = the bar is not judged yet). The forms below add
            // what the scan cannot bind: the threshold parameters (Num and double) and the
            // crossings, whose constructors take two series.
            reg(functions, "CrossesAbove", "x,x",
                    (args, s) -> signal(new CrossIndicator(indicator(args, 1), indicator(args, 0))));
            reg(functions, "CrossesBelow", "x,x",
                    (args, s) -> signal(new CrossIndicator(indicator(args, 0), indicator(args, 1))));

            reg(functions, "RenkoUp", "x,k",
                    (args, s) -> signal(new RenkoUpIndicator(indicator(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "RenkoUp", "x,k,n", (args, s) -> signal(
                    new RenkoUpIndicator(indicator(args, 0), args.get(1).number().doubleValue(), period(args, 2))));
            reg(functions, "RenkoDown", "x,k", (args,
                    s) -> signal(new RenkoDownIndicator(indicator(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "RenkoDown", "x,k,n", (args, s) -> signal(
                    new RenkoDownIndicator(indicator(args, 0), args.get(1).number().doubleValue(), period(args, 2))));
            reg(functions, "RenkoX", "x,k",
                    (args, s) -> signal(new RenkoXIndicator(indicator(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "RenkoX", "x,k,n", (args, s) -> signal(
                    new RenkoXIndicator(indicator(args, 0), args.get(1).number().doubleValue(), period(args, 2))));

            reg(functions, "UpTrend", "n,k",
                    (args, s) -> signal(new UpTrendIndicator(s, period(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "DownTrend", "n,k", (args,
                    s) -> signal(new DownTrendIndicator(s, period(args, 0), args.get(1).number().doubleValue())));

            reg(functions, "Doji", "n,k",
                    (args, s) -> signal(new DojiIndicator(s, period(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "Hammer", "k,k", (args, s) -> signal(
                    new HammerIndicator(s, args.get(0).number().doubleValue(), args.get(1).number().doubleValue())));
            reg(functions, "HangingMan", "k,k", (args, s) -> signal(new HangingManIndicator(s,
                    args.get(0).number().doubleValue(), args.get(1).number().doubleValue())));
            reg(functions, "InvertedHammer", "k,k", (args, s) -> signal(new InvertedHammerIndicator(s,
                    args.get(0).number().doubleValue(), args.get(1).number().doubleValue())));
            reg(functions, "ShootingStar", "k,k", (args, s) -> signal(new ShootingStarIndicator(s,
                    args.get(0).number().doubleValue(), args.get(1).number().doubleValue())));
            reg(functions, "BearishKicker", "k",
                    (args, s) -> signal(new BearishKickerIndicator(s, number(args, 0, s))));
            reg(functions, "BullishKicker", "k",
                    (args, s) -> signal(new BullishKickerIndicator(s, number(args, 0, s))));
            reg(functions, "DarkCloud", "k", (args, s) -> signal(new DarkCloudIndicator(s, number(args, 0, s))));
            reg(functions, "Piercing", "k", (args, s) -> signal(new PiercingIndicator(s, number(args, 0, s))));
            reg(functions, "EveningStar", "k,k",
                    (args, s) -> signal(new EveningStarIndicator(s, number(args, 0, s), number(args, 1, s))));
            reg(functions, "MorningStar", "k,k",
                    (args, s) -> signal(new MorningStarIndicator(s, number(args, 0, s), number(args, 1, s))));
            reg(functions, "ThreeBlackCrows", "n,k", (args,
                    s) -> signal(new ThreeBlackCrowsIndicator(s, period(args, 0), args.get(1).number().doubleValue())));
            reg(functions, "ThreeWhiteSoldiers", "n,k",
                    (args, s) -> signal(new ThreeWhiteSoldiersIndicator(s, period(args, 0), number(args, 1, s))));
            reg(functions, "BearishMarubozu", "n,k,k,k",
                    (args, s) -> signal(
                            new BearishMarubozuIndicator(s, period(args, 0), args.get(1).number().doubleValue(),
                                    args.get(2).number().doubleValue(), args.get(3).number().doubleValue())));
            reg(functions, "BullishMarubozu", "n,k,k,k",
                    (args, s) -> signal(
                            new BullishMarubozuIndicator(s, period(args, 0), args.get(1).number().doubleValue(),
                                    args.get(2).number().doubleValue(), args.get(3).number().doubleValue())));
        }

        /**
         * Exposes a Boolean signal as a number: 1 for true, 0 for false and -1 while
         * the signal is not available for the bar yet.
         */
        private static Indicator<Num> signal(Indicator<Boolean> indicator) {
            return new BoolAsNumberIndicator(indicator);
        }

        /** @return the argument as a {@link Num} of the series' own number factory */
        private static Num number(List<ExpressionArgument> args, int i, BarSeries series) {
            return series.numFactory().numOf(args.get(i).number().doubleValue());
        }

        /** Registers a fixed-arity form of a function, e.g. {@code "x,n"}. */
        private static void reg(FunctionRegistry functions, String name, String kinds, ExpressionFunction function) {
            functions.register(name, FunctionRegistry.Variant.of(kinds, function));
        }

        /** Registers a var-args form of a function, e.g. {@code "a,a"} for 2+. */
        private static void regVarArgs(FunctionRegistry functions, String name, String kinds,
                ExpressionFunction function) {
            functions.register(name, FunctionRegistry.Variant.varArgs(kinds, function));
        }

        private static Indicator<Num> fold(List<ExpressionArgument> args, BinaryOperator<Indicator<Num>> operator) {
            Indicator<Num> result = args.get(0).indicator();
            for (int i = 1; i < args.size(); i++) {
                result = operator.apply(result, args.get(i).indicator());
            }
            return result;
        }

        /**
         * Compares the two arguments of a comparison function: 1 when the test holds, 0
         * when it does not and -1 when one of the two is not a number, i.e. when
         * nothing can be said about the bar yet.
         */
        private static Indicator<Num> compare(List<ExpressionArgument> args, DoubleBinaryOperator test) {
            return new Map2Indicator(indicator(args, 0), indicator(args, 1),
                    (a, b) -> Double.isNaN(a) || Double.isNaN(b) ? UNKNOWN_VALUE : test.applyAsDouble(a, b));
        }

        /** Applies a logical operator to the two arguments of a call. */
        private static Indicator<Num> logic(List<ExpressionArgument> args, BinaryOperator<Truth> operator) {
            return logic(indicator(args, 0), indicator(args, 1), operator);
        }

        private static Indicator<Num> logic(Indicator<Num> left, Indicator<Num> right, BinaryOperator<Truth> operator) {
            return new Map2Indicator(left, right, (a, b) -> operator.apply(Truth.of(a), Truth.of(b)).value());
        }

        /**
         * Folds all arguments of a var-args logic function into one three-valued
         * result.
         */
        private static Indicator<Num> foldLogic(List<ExpressionArgument> args, BinaryOperator<Truth> operator) {
            Indicator<Num> result = indicator(args, 0);
            for (int i = 1; i < args.size(); i++) {
                result = logic(result, indicator(args, i), operator);
            }
            return result;
        }

        /**
         * The three states of a logical value of the expression language: true is
         * {@code 1}, false is {@code 0} and a bar that cannot be judged is {@code -1}.
         *
         * <p>
         * An operand is unknown when it is {@code NaN} or already {@code -1}; every
         * other value is read the classic way, i.e. zero is false and anything else is
         * true. The operators are the three-valued (Kleene) ones: unknown only decides
         * the result when the known operands no longer do, so
         * {@code And(false, unknown)} is false while {@code And(true, unknown)} is
         * unknown.
         */
        private enum Truth {
            TRUE, FALSE, UNKNOWN;

            static Truth of(double value) {
                if (Double.isNaN(value) || value == UNKNOWN_VALUE) {
                    return UNKNOWN;
                }
                return value == FALSE_VALUE ? FALSE : TRUE;
            }

            double value() {
                switch (this) {
                case TRUE:
                    return TRUE_VALUE;
                case FALSE:
                    return FALSE_VALUE;
                default:
                    return UNKNOWN_VALUE;
                }
            }

            Truth not() {
                switch (this) {
                case TRUE:
                    return FALSE;
                case FALSE:
                    return TRUE;
                default:
                    return UNKNOWN;
                }
            }

            Truth and(Truth other) {
                if (this == FALSE || other == FALSE) {
                    return FALSE;
                }
                return this == UNKNOWN || other == UNKNOWN ? UNKNOWN : TRUE;
            }

            Truth or(Truth other) {
                if (this == TRUE || other == TRUE) {
                    return TRUE;
                }
                return this == UNKNOWN || other == UNKNOWN ? UNKNOWN : FALSE;
            }

            Truth xor(Truth other) {
                if (this == UNKNOWN || other == UNKNOWN) {
                    return UNKNOWN;
                }
                return this == other ? FALSE : TRUE;
            }
        }

        private static BollingerBandsMiddleIndicator bollingerMiddle(List<ExpressionArgument> args) {
            // the middle band of a Bollinger band of (x, n) is SMA(x, n)
            return new BollingerBandsMiddleIndicator(
                    new SMAIndicator(args.get(0).indicator(), args.get(1).positiveInt()));
        }

        private static Indicator<Num> deviation(List<ExpressionArgument> args) {
            return new StandardDeviationIndicator(args.get(0).indicator(), args.get(1).positiveInt());
        }

        private static Num multiplier(List<ExpressionArgument> args, BarSeries series) {
            double k = args.size() > 2 ? args.get(2).number().doubleValue() : DEFAULT_BOLLINGER_K;
            return series.numFactory().numOf(k);
        }

        private static BollingerBandsUpperIndicator bollingerUpper(List<ExpressionArgument> args) {
            return new BollingerBandsUpperIndicator(bollingerMiddle(args), deviation(args),
                    multiplier(args, args.get(0).indicator().getBarSeries()));
        }

        private static BollingerBandsLowerIndicator bollingerLower(List<ExpressionArgument> args) {
            return new BollingerBandsLowerIndicator(bollingerMiddle(args), deviation(args),
                    multiplier(args, args.get(0).indicator().getBarSeries()));
        }
    }
}
