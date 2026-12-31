/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.ta4j.core.TestUtils.assertIndicatorEquals;
import static org.ta4j.core.TestUtils.assertNumEquals;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.BaseBarSeriesBuilder;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.AccelerationDecelerationIndicator;
import org.ta4j.core.indicators.MACDIndicator;
import org.ta4j.core.indicators.NetMomentumIndicator;
import org.ta4j.core.indicators.averages.EMAIndicator;
import org.ta4j.core.indicators.averages.JMAIndicator;
import org.ta4j.core.indicators.averages.KiJunV2Indicator;
import org.ta4j.core.indicators.averages.SMAIndicator;
import org.ta4j.core.indicators.bollinger.PercentBIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelLowerIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelMiddleIndicator;
import org.ta4j.core.indicators.keltner.KeltnerChannelUpperIndicator;
import org.ta4j.core.indicators.numeric.BinaryOperationIndicator;
import org.ta4j.core.indicators.statistics.CorrelationCoefficientIndicator;
import org.ta4j.core.indicators.statistics.CovarianceIndicator;
import org.ta4j.core.indicators.statistics.PearsonCorrelationIndicator;
import org.ta4j.core.indicators.statistics.VarianceIndicator;
import org.ta4j.core.indicators.CCIIndicator;
import org.ta4j.core.indicators.helpers.AverageIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;
import org.ta4j.core.indicators.helpers.LowPriceIndicator;
import org.ta4j.core.indicators.helpers.MedianPriceIndicator;
import org.ta4j.core.indicators.helpers.TRIndicator;
import org.ta4j.core.indicators.helpers.TypicalPriceIndicator;
import org.ta4j.core.indicators.RWIHighIndicator;
import org.ta4j.core.indicators.RWILowIndicator;
import org.ta4j.core.indicators.RSIIndicator;
import org.ta4j.core.indicators.SqueezeProIndicator;
import org.ta4j.core.indicators.StochasticOscillatorKIndicator;
import org.ta4j.core.indicators.WilliamsRIndicator;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

public class ExpressionIndicatorTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private BarSeries series;

    public ExpressionIndicatorTest(NumFactory numFactory) {
        super(numFactory);
    }

    @Before
    public void setUp() {
        series = new BaseBarSeriesBuilder().withNumFactory(numFactory).withName("expr").build();
        double[] closes = { 10, 11, 12, 11, 13, 14, 13, 15, 16, 15, 17, 18, 17, 19, 20, 19, 21, 22, 23, 22 };
        Instant begin = Instant.parse("2024-01-02T00:00:00Z");
        double previousClose = 10;
        for (int i = 0; i < closes.length; i++) {
            double open = previousClose;
            double close = closes[i];
            double high = Math.max(open, close) + 1;
            double low = Math.min(open, close) - 1;
            Instant barBegin = begin.plus(Duration.ofDays(i));
            series.barBuilder()
                    .beginTime(barBegin)
                    .endTime(barBegin.plus(Duration.ofDays(1)))
                    .openPrice(open)
                    .highPrice(high)
                    .lowPrice(low)
                    .closePrice(close)
                    .volume(100 + i)
                    .amount(close * (100 + i))
                    .trades(1)
                    .add();
            previousClose = close;
        }
    }

    // ---------------------------------------------------------- equivalence

    @Test
    public void funcCallNotationMatchesDirectIndicator() {
        Indicator<Num> expected = new SMAIndicator(new ClosePriceIndicator(series), 3);
        Indicator<Num> actual = new ExpressionIndicator(series, "SMA(Close, 3)");
        for (int i = 2; i <= series.getEndIndex(); i++) {
            assertNumEquals(expected.getValue(i), actual.getValue(i));
        }
    }

    @Test
    public void lispNotationMatchesFuncCallNotation() {
        Indicator<Num> funcStyle = new ExpressionIndicator(series, "SMA(Close, 3)");
        Indicator<Num> lispStyle = new ExpressionIndicator(series, "(SMA Close 3)");
        for (int i = 0; i <= series.getEndIndex(); i++) {
            assertNumEquals(funcStyle.getValue(i), lispStyle.getValue(i));
        }
    }

    @Test
    public void avgOfHighLowMatchesAverageIndicator() {
        Indicator<Num> expected = new AverageIndicator(new HighPriceIndicator(series), new LowPriceIndicator(series));
        Indicator<Num> actual = new ExpressionIndicator(series, "Avg(High, Low)");
        for (int i = 0; i <= series.getEndIndex(); i++) {
            assertNumEquals(expected.getValue(i), actual.getValue(i));
        }
    }

    @Test
    public void userExampleComputesComparisonOfSmoothedRsi() {
        Indicator<Num> mid = new AverageIndicator(new HighPriceIndicator(series), new LowPriceIndicator(series));
        Indicator<Num> rsi = new RSIIndicator(mid, 5);
        Indicator<Num> smoothed = new SMAIndicator(rsi, 10);

        Indicator<Num> lisp = new ExpressionIndicator(series,
                "(> (SMA (RSI (AVG High Low) 5) 10) (RSI (AVG High Low) 5))");
        Indicator<Num> call = new ExpressionIndicator(series,
                "Greater(SMA(RSI(AVG(High, Low), 5), 10), RSI(AVG(High, Low), 5))");

        for (int i = 0; i <= series.getEndIndex(); i++) {
            boolean expectedValue = smoothed.getValue(i).doubleValue() > rsi.getValue(i).doubleValue();
            double expected = expectedValue ? 1 : 0;
            assertNumEquals(expected, lisp.getValue(i));
            assertNumEquals(expected, call.getValue(i));
        }
    }

    @Test
    public void parametersReplaceLiterals() {
        Map<String, Number> parameters = Map.of("rsiPeriod", 5, "smaPeriod", 10);
        Indicator<Num> withParams = new ExpressionIndicator(series, "SMA(RSI(AVG(High, Low), rsiPeriod), smaPeriod)",
                parameters);
        Indicator<Num> withLiterals = new ExpressionIndicator(series, "SMA(RSI(AVG(High, Low), 5), 10)");
        for (int i = 0; i <= series.getEndIndex(); i++) {
            assertNumEquals(withLiterals.getValue(i), withParams.getValue(i));
        }
    }

    // ------------------------------------------------------- arithmetic/logic

    @Test
    public void arithmeticFunctions() {
        assertNumEquals(6, new ExpressionIndicator(series, "Add(1, 2, 3)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Subtract(Divide(10, 2), Multiply(2, 2))").getValue(0));
        assertNumEquals(2.5, new ExpressionIndicator(series, "(Divide (Add 2 3) 2)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Min(1, 2)").getValue(0));
        assertNumEquals(2, new ExpressionIndicator(series, "Max(1, 2)").getValue(0));
        assertNumEquals(2, new ExpressionIndicator(series, "Abs(-2)").getValue(0));
        assertNumEquals(3, new ExpressionIndicator(series, "Sqrt(9)").getValue(0));
        assertNumEquals(8, new ExpressionIndicator(series, "Pow(2, 3)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Modulo(7, 3)").getValue(0));
    }

    @Test
    public void comparisonsYieldOneOrZero() {
        assertNumEquals(1, new ExpressionIndicator(series, "GreaterThan(2, 1)").getValue(0));
        assertNumEquals(0, new ExpressionIndicator(series, "(> 1 2)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "(<= 1 2)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "(= 2 2)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "(!= 2 3)").getValue(0));
    }

    @Test
    public void logicFunctions() {
        assertNumEquals(1, new ExpressionIndicator(series, "And(1, 2)").getValue(0));
        assertNumEquals(0, new ExpressionIndicator(series, "And(1, 0)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Or(0, 3)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Not(0)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Not(GreaterThan(1, 2))").getValue(0));
    }

    @Test
    public void comparisonAgainstIndicator() {
        Indicator<Num> cmp = new ExpressionIndicator(series, "(> Close (SMA Close 5))");
        Indicator<Num> close = new ClosePriceIndicator(series);
        Indicator<Num> sma = new SMAIndicator(close, 5);
        for (int i = 4; i <= series.getEndIndex(); i++) {
            double expected = close.getValue(i).doubleValue() > sma.getValue(i).doubleValue() ? 1 : 0;
            assertNumEquals(expected, cmp.getValue(i));
        }
    }

    // ------------------------------------------------------------- nesting

    @Test
    public void deepNestingIsNotLimited() {
        StringBuilder expression = new StringBuilder("Close");
        for (int i = 0; i < 50; i++) {
            expression.insert(0, "SMA(").append(", 2)");
        }
        Indicator<Num> indicator = new ExpressionIndicator(series, expression.toString());
        Indicator<Num> expected = new ClosePriceIndicator(series);
        for (int i = 0; i < 50; i++) {
            expected = new SMAIndicator(expected, 2);
        }
        for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
            assertNumEquals(expected.getValue(i), indicator.getValue(i));
        }
    }

    @Test
    public void mixedNotations() {
        Indicator<Num> mixed = new ExpressionIndicator(series, "(> (SMA Close, 3) (EMA Close 3))");
        Indicator<Num> sma = new SMAIndicator(new ClosePriceIndicator(series), 3);
        Indicator<Num> ema = new EMAIndicator(new ClosePriceIndicator(series), 3);
        for (int i = 0; i <= series.getEndIndex(); i++) {
            double expected = sma.getValue(i).doubleValue() > ema.getValue(i).doubleValue() ? 1 : 0;
            assertNumEquals(expected, mixed.getValue(i));
        }
    }

    // ----------------------------------------------------------- validation

    @Test
    public void validateAcceptsKnownSyntax() {
        ExpressionIndicator.validate("SMA(RSI(AVG(High, Low), 5), 10)", Map.of());
        ExpressionIndicator.validate("(> (SMA (RSI (AVG High Low) rsiPeriod) 10) (RSI (AVG High Low) rsiPeriod))",
                Map.of("rsiPeriod", 5));
    }

    @Test
    public void validateRejectsUnknownFunction() {
        ExpressionValidationException e = assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("FOO(Close)", Map.of()));
        assertTrue(e.getMessage().contains("FOO"));
        assertEquals(0, e.getPosition());
    }

    @Test
    public void validateRejectsUnknownIdentifier() {
        assertThrows(ExpressionValidationException.class, () -> ExpressionIndicator.validate("SMA(Nope, 2)", Map.of()));
    }

    @Test
    public void validateRejectsWrongArity() {
        assertThrows(ExpressionValidationException.class, () -> ExpressionIndicator.validate("SMA(Close)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("Subtract(1, 2, 3)", Map.of()));
    }

    @Test
    public void validateRejectsUnbalancedParentheses() {
        assertThrows(ExpressionValidationException.class, () -> ExpressionIndicator.validate("SMA(Close, 2", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("SMA(Close, 2))", Map.of()));
    }

    @Test
    public void validateRejectsMissingParameter() {
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("SMA(RSI(AVG(High, Low), rsiPeriod), 10)", Map.of()));
    }

    @Test
    public void compileRejectsInvalidPeriod() {
        assertThrows(ExpressionValidationException.class, () -> new ExpressionIndicator(series, "SMA(Close, 0)"));
        assertThrows(ExpressionValidationException.class, () -> new ExpressionIndicator(series, "SMA(Close, 2.5)"));
    }

    // --------------------------------------------------------- extensibility

    @Test
    public void autoRegisteredFunctions() {
        // (BarSeries, int) signature indicator auto-registered at startup
        assertTrue(ExpressionIndicator.getFunctionNames().contains("WILLIAMSR"));
        // (BarSeries) signature calendar indicators and flags
        assertTrue(ExpressionIndicator.getFunctionNames().contains("DAYOFWEEK"));
        assertTrue(ExpressionIndicator.getFunctionNames().contains("SUNDAYFLAG"));

        Indicator<Num> auto = new ExpressionIndicator(series, "(WilliamsR 5)");
        Indicator<Num> expected = new org.ta4j.core.indicators.WilliamsRIndicator(series, 5);
        for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
            assertNumEquals(expected.getValue(i), auto.getValue(i));
        }

        // 2024-01-02 is a Tuesday
        assertNumEquals(0, new ExpressionIndicator(series, "MondayFlag").getValue(0));
    }

    @Test
    public void trigLogicAndRegressionFunctions() {
        assertNumEquals(0.0, new ExpressionIndicator(series, "Sin(0)").getValue(0));
        assertNumEquals(1.0, new ExpressionIndicator(series, "CosD(0)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Xor(1, 0)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "Nand(0, 1)").getValue(0));
        assertNumEquals(1, new ExpressionIndicator(series, "(Nor 0 0)").getValue(0));
        // a series correlated with itself has R = 1
        assertNumEquals(1.0, new ExpressionIndicator(series, "XYRegressionR(Close, Close, 5)").getValue(4));
    }

    @Test
    public void customFunctionRegistration() {
        try {
            ExpressionIndicator.registerFunction("Double", 1, 1,
                    (args, s) -> new org.ta4j.core.indicators.numeric.BinaryOperationIndicator(
                            org.ta4j.core.indicators.numeric.BinaryOperationIndicator.Operation.PLUS,
                            args.get(0).indicator(), args.get(0).indicator()));
            assertNumEquals(20, new ExpressionIndicator(series, "Double(Close)").getValue(0));
            assertNumEquals(20, new ExpressionIndicator(series, "(Double Close)").getValue(0));
            assertTrue(ExpressionIndicator.getFunctionNames().contains("DOUBLE"));
        } catch (IllegalArgumentException alreadyRegistered) {
            // another parameterized test case already registered the function
            assertNumEquals(20, new ExpressionIndicator(series, "Double(Close)").getValue(0));
        }
    }

    // ---------------------------------------------------------- NSTRDIND
    // functional forms

    @Test
    public void nstrdindOperatorFunctionForms() {
        // "A>B" is one function-name token with its two operands in parentheses; equals
        // the word form.
        Indicator<Num> gt = new ExpressionIndicator(series, "A>B(Close, SMA(Close, 3))");
        Indicator<Num> gtRef = new ExpressionIndicator(series, "Greater(Close, SMA(Close, 3))");
        Indicator<Num> ge = new ExpressionIndicator(series, "A>=B(Close, SMA(Close, 3))");
        Indicator<Num> geRef = new ExpressionIndicator(series, "GreaterOrEqual(Close, SMA(Close, 3))");
        Indicator<Num> ne = new ExpressionIndicator(series, "A!=B(Close, SMA(Close, 3))");
        Indicator<Num> neRef = new ExpressionIndicator(series, "NotEqual(Close, SMA(Close, 3))");
        Indicator<Num> sum = new ExpressionIndicator(series, "A+B(Close, Close)");
        Indicator<Num> sumRef = new ExpressionIndicator(series, "Add(Close, Close)");
        Indicator<Num> prod = new ExpressionIndicator(series, "A*B(Close, 2)");
        Indicator<Num> prodRef = new ExpressionIndicator(series, "Multiply(Close, 2)");
        for (int i = 0; i <= series.getEndIndex(); i++) {
            assertNumEquals(gtRef.getValue(i), gt.getValue(i));
            assertNumEquals(geRef.getValue(i), ge.getValue(i));
            assertNumEquals(neRef.getValue(i), ne.getValue(i));
            assertNumEquals(sumRef.getValue(i), sum.getValue(i));
            assertNumEquals(prodRef.getValue(i), prod.getValue(i));
        }
        // logic stays And/Or/Not and nests the A>B comparisons; must equal the
        // word-function form
        Indicator<Num> logic = new ExpressionIndicator(series, "And(A>B(Close, SMA(Close, 3)), A<B(Close, 1000))");
        Indicator<Num> logicRef = new ExpressionIndicator(series,
                "And(Greater(Close, SMA(Close, 3)), Less(Close, 1000))");
        for (int i = 3; i <= series.getEndIndex(); i++) {
            assertNumEquals(logicRef.getValue(i), logic.getValue(i));
        }
    }

    @Test
    public void nstrdindNameAliasesMatchTa4jIndicators() {
        Indicator<Num> ema = new ExpressionIndicator(series, "ExpAvg(Close, 3)");
        Indicator<Num> sma = new ExpressionIndicator(series, "MovAvg(Close, 3)");
        Indicator<Num> wma = new ExpressionIndicator(series, "LinWgtAvg(Close, 3)");
        Indicator<Num> vwma = new ExpressionIndicator(series, "VolWgtAvg(Close, 3)");
        Indicator<Num> emaRef = new ExpressionIndicator(series, "EMA(Close, 3)");
        Indicator<Num> smaRef = new ExpressionIndicator(series, "SMA(Close, 3)");
        Indicator<Num> wmaRef = new ExpressionIndicator(series, "WMA(Close, 3)");
        Indicator<Num> vwmaRef = new ExpressionIndicator(series, "VWMA(Close, 3)");
        for (int i = 3; i <= series.getEndIndex(); i++) {
            assertNumEquals(emaRef.getValue(i), ema.getValue(i));
            assertNumEquals(smaRef.getValue(i), sma.getValue(i));
            assertNumEquals(wmaRef.getValue(i), wma.getValue(i));
            assertNumEquals(vwmaRef.getValue(i), vwma.getValue(i));
        }
    }

    // --------------------------------------------------------- forms (overloads)

    @Test
    public void everyDocumentedFormOfAMultiFormFunctionIsValid() {
        String[] expressions = { "MACD(Close)", "MACD(Close, 12, 26)", "MACDSignal(Close, 9)",
                "MACDSignal(Close, 9, 12, 26)", "PPO(Close)", "PPO(Close, 12, 26)", "KAMA(Close)", "KAMA(Close, 10)",
                "KAMA(Close, 10, 30)", "BollingerUpper(Close, 20)", "BollingerUpper(Close, 20, 2.5)",
                "BollingerLower(Close, 20)", "BollingerLower(Close, 20, 2.5)", "BollingerBandWidth(Close, 20)",
                "BollingerBandWidth(Close, 20, 2.5)", "Lag(Close)", "Lag(Close, 3)", "Sum(Close, 3)", "SuperTrend()",
                "SuperTrend(10, 2.5)", "ATR(14)", "ATR(TR(), 14)", "DonchianUpper(20)", "DonchianMiddle(20)",
                "DonchianLower(20)", "MFI(14)", "OBV()", "Pow(Close, 2)", "Add(1, 2, 3)", "Multiply(Close, 2, 3)", };
        for (String expression : expressions) {
            ExpressionIndicator.validate(expression, Map.of());
        }
    }

    @Test
    public void indicatorsWithAnExplicitInputMatchTheirJavaConstructors() {
        assertExpressionMatches("CCI(TypicalPrice, 5)", new CCIIndicator(series, 5));
        assertExpressionMatches("CCI(Close, 5)", new CCIIndicator(new ClosePriceIndicator(series), 5));
        assertExpressionMatches("AccelerationDeceleration(MedianPrice)", new AccelerationDecelerationIndicator(series));
        assertExpressionMatches("AccelerationDeceleration(MedianPrice, 2, 3)",
                new AccelerationDecelerationIndicator(series, 2, 3));
        assertExpressionMatches("AccelerationDeceleration(Close, 2, 3)",
                new AccelerationDecelerationIndicator(new ClosePriceIndicator(series), 2, 3));
        assertExpressionMatches("RWIHigh(High, 5)", new RWIHighIndicator(series, 5));
        assertExpressionMatches("RWIHigh(Close, 5)", new RWIHighIndicator(new ClosePriceIndicator(series), 5));
        assertExpressionMatches("RWILow(Low, 5)", new RWILowIndicator(series, 5));
        assertExpressionMatches("RWILow(Close, 5)", new RWILowIndicator(new ClosePriceIndicator(series), 5));
        assertExpressionMatches("SqueezePro(Close, 5)", new SqueezeProIndicator(series, 5));
        assertExpressionMatches("SqueezePro(High, 5)", new SqueezeProIndicator(new HighPriceIndicator(series), 5));
        assertExpressionMatches("StochasticOscillatorK(Close, 5)", new StochasticOscillatorKIndicator(series, 5));
        assertExpressionMatches("StochasticOscillatorK(TypicalPrice, 5)",
                new StochasticOscillatorKIndicator(new TypicalPriceIndicator(series), 5));
        assertExpressionMatches("WilliamsR(Close, 5)", new WilliamsRIndicator(series, 5));
        assertExpressionMatches("WilliamsR(MedianPrice, 5)",
                new WilliamsRIndicator(new MedianPriceIndicator(series), 5));
    }

    private void assertExpressionMatches(String expression, Indicator<Num> expected) {
        assertIndicatorEquals(expected, new ExpressionIndicator(series, expression));
    }

    @Test
    public void twoSeriesStatisticsMatchTa4jIndicators() {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        HighPriceIndicator high = new HighPriceIndicator(series);
        assertExpressionMatches("Covariance(Close, High, 5)", new CovarianceIndicator(close, high, 5));
        assertExpressionMatches("Correlation(Close, High, 5)", new CorrelationCoefficientIndicator(close, high, 5));
        assertExpressionMatches("CorrelationCoefficient(Close, High, 5)",
                new CorrelationCoefficientIndicator(close, high, 5));
        assertExpressionMatches("PearsonCorrelation(Close, High, 5)", new PearsonCorrelationIndicator(close, high, 5));
        // a series correlated with itself is 1 and its own covariance is its variance,
        // which also proves that both inputs are used
        assertNumEquals(1.0, new ExpressionIndicator(series, "Correlation(Close, Close, 5)").getValue(9));
        assertExpressionMatches("Covariance(Close, Close, 5)", new VarianceIndicator(close, 5));
    }

    @Test
    public void adaptiveAveragesMatchTa4jIndicators() {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        assertExpressionMatches("JMA(Close, 5)", new JMAIndicator(close, 5, 50, 2));
        assertExpressionMatches("JMA(Close, 5, -100, 1)", new JMAIndicator(close, 5, -100, 1));
        assertExpressionMatches("KiJunV2(High, Low, 5)",
                new KiJunV2Indicator(new HighPriceIndicator(series), new LowPriceIndicator(series), 5));
    }

    @Test
    public void percentBAndKeltnerBandsMatchTa4jIndicators() {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        TypicalPriceIndicator typical = new TypicalPriceIndicator(series);
        assertIndicatorEquals(new ExpressionIndicator(series, "BollingerBandsMiddle(SMA(Close, 5))"),
                new ExpressionIndicator(series, "BollingerMiddle(Close, 5)"));
        assertExpressionMatches("BollingerPercentB(Close, 5)", new PercentBIndicator(close, 5, 2));
        assertExpressionMatches("BollingerPercentB(Close, 5, 1.5)", new PercentBIndicator(close, 5, 1.5));

        KeltnerChannelMiddleIndicator middle = new KeltnerChannelMiddleIndicator(typical, 5);
        assertExpressionMatches("KeltnerUpper(TypicalPrice, 5, 2)", new KeltnerChannelUpperIndicator(middle, 2, 5));
        assertExpressionMatches("KeltnerLower(TypicalPrice, 5, 2)", new KeltnerChannelLowerIndicator(middle, 2, 5));
        // the third number is the ATR period, the multiplier stays last
        assertExpressionMatches("KeltnerUpper(TypicalPrice, 5, 3, 2)", new KeltnerChannelUpperIndicator(middle, 2, 3));
        assertExpressionMatches("KeltnerLower(TypicalPrice, 5, 3, 2)", new KeltnerChannelLowerIndicator(middle, 2, 3));
    }

    @Test
    public void netMomentumAndMacdHistogramMatchTheirDefinitions() {
        RSIIndicator rsi = new RSIIndicator(new ClosePriceIndicator(series), 5);
        assertExpressionMatches("NetMomentum(RSI(Close, 5), 3, 50)", new NetMomentumIndicator(rsi, 3, 50.0));
        assertExpressionMatches("NetMomentum(RSI(Close, 5), 3, 50, 0.9)", new NetMomentumIndicator(rsi, 3, 50.0, 0.9));

        assertIndicatorEquals(new ExpressionIndicator(series, "Subtract(MACD(Close), MACDSignal(Close, 9))"),
                new ExpressionIndicator(series, "MACDHist(Close)"));
        assertIndicatorEquals(
                new ExpressionIndicator(series, "Subtract(MACD(Close, 5, 10), MACDSignal(Close, 3, 5, 10))"),
                new ExpressionIndicator(series, "MACDHist(Close, 3, 5, 10)"));
        assertIndicatorEquals(new ExpressionIndicator(series, "MACDHist(Close, 9)"),
                new ExpressionIndicator(series, "MACDHist(Close)"));

        MACDIndicator macd = new MACDIndicator(new ClosePriceIndicator(series), 5, 10);
        assertIndicatorEquals(BinaryOperationIndicator.difference(macd, new EMAIndicator(macd, 3)),
                new ExpressionIndicator(series, "MACDHist(Close, 3, 5, 10)"));
    }

    @Test
    public void validateRejectsAritiesBetweenTheForms() {
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("MACD(Close, 9)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("PPO(Close, 12)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("MACDSignal(Close)", Map.of()));
        assertThrows(ExpressionValidationException.class, () -> ExpressionIndicator.validate("KAMA()", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("BollingerUpper(Close)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("SuperTrend(10)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("MACDHist(Close, 9, 12)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("KeltnerUpper(Close, 5)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("Correlation(Close, 5)", Map.of()));
    }

    @Test
    public void arityErrorListsEveryFormOfTheFunction() {
        ExpressionValidationException e = assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("MACD(Close, 9)", Map.of()));
        assertTrue(e.getMessage().contains("MACD(x)"));
        assertTrue(e.getMessage().contains("MACD(x, n, n)"));
    }

    @Test
    public void validateRejectsSeriesWhereAConstantIsExpected() {
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("SMA(Close, RSI(Close, 14))", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("SuperTrend(RSI(Close, 14), 2)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("Pow(Close, SMA(Close, 3))", Map.of()));
    }

    @Test
    public void compileRejectsPeriodThatIsNotAPositiveInteger() {
        assertThrows(ExpressionValidationException.class, () -> new ExpressionIndicator(series, "Pow(Close, 0.5)"));
        assertThrows(ExpressionValidationException.class, () -> new ExpressionIndicator(series, "Pow(Close, 0)"));
    }

    @Test
    public void bareNameUsesTheFormWithoutArguments() {
        Indicator<Num> bare = new ExpressionIndicator(series, "SuperTrend");
        Indicator<Num> called = new ExpressionIndicator(series, "SuperTrend()");
        for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
            assertNumEquals(called.getValue(i), bare.getValue(i));
        }
        assertThrows(ExpressionValidationException.class, () -> ExpressionIndicator.validate("SMA", Map.of()));
    }

    @Test
    public void typedRegistrationDeclaresTheArgumentKinds() {
        ExpressionFunction twiceSmoothed = (args, s) -> new SMAIndicator(
                new SMAIndicator(args.get(0).indicator(), args.get(1).positiveInt()), args.get(1).positiveInt());
        assertThrows(IllegalArgumentException.class,
                () -> ExpressionIndicator.registerFunction("TestSmoothed", null, twiceSmoothed));
        try {
            ExpressionIndicator.registerFunction("TestSmoothed", "x,n", twiceSmoothed);
        } catch (IllegalArgumentException alreadyRegistered) {
            // another parameterized test case already registered this form
        }
        Indicator<Num> expected = new SMAIndicator(new SMAIndicator(new ClosePriceIndicator(series), 2), 2);
        Indicator<Num> actual = new ExpressionIndicator(series, "TestSmoothed(Close, 2)");
        assertNumEquals(expected.getValue(4), actual.getValue(4));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("TestSmoothed(Close, Close)", Map.of()));
        assertThrows(ExpressionValidationException.class,
                () -> ExpressionIndicator.validate("TestSmoothed(Close)", Map.of()));

        // an additional form of a registered function is an overload ...
        try {
            ExpressionIndicator.registerFunction("TestSmoothed", "x,n,n",
                    (args, s) -> new SMAIndicator(new SMAIndicator(args.get(0).indicator(), args.get(1).positiveInt()),
                            args.get(2).positiveInt()));
        } catch (IllegalArgumentException alreadyRegistered) {
            // another parameterized test case already registered this form
        }
        assertNumEquals(expected.getValue(4), new ExpressionIndicator(series, "TestSmoothed(Close, 2, 2)").getValue(4));

        // ... while a form that accepts the same arguments again is rejected
        assertThrows(IllegalArgumentException.class,
                () -> ExpressionIndicator.registerFunction("TestSmoothed", "x,n", twiceSmoothed));
    }
}
