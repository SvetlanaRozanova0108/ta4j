/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.ta4j.core.TestUtils.assertNumEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.BaseBarSeriesBuilder;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.AbstractIndicatorTest;
import org.ta4j.core.indicators.ATRIndicator;
import org.ta4j.core.indicators.RSIIndicator;
import org.ta4j.core.indicators.StochasticRSIIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.TRIndicator;
import org.ta4j.core.num.Num;
import org.ta4j.core.num.NumFactory;

/**
 * Guards the function forms of {@link ExpressionIndicator}: every built-in form
 * is listed in a golden snapshot and every built-in form is compiled against a
 * real bar series.
 *
 * <p>
 * The snapshot {@code src/test/resources/expression-function-signatures.txt}
 * holds one rendered form per line, e.g. {@code ATR(n)} and {@code ATR(x, n)}.
 * It is deliberately a golden file: adding an indicator (or another constructor
 * of one) changes the language, and that has to be reviewed by regenerating the
 * file with {@code -Dexpression.signatures.update=true}.
 */
public class ExpressionFunctionSignatureTest extends AbstractIndicatorTest<Indicator<Num>, Num> {

    private static final Path SNAPSHOT = Path.of("src", "test", "resources", "expression-function-signatures.txt");

    /**
     * Functions registered by tests: registrations are global and tests run in any
     * order, so they are filtered out of every view of the built-in language.
     */
    private static final Set<String> TEST_FUNCTIONS = Set.of("DOUBLE", "TESTSMOOTHED");

    /** Substitutes used to build one expression per form. */
    private static final String SERIES = "Close";
    private static final String PERIOD = "7";
    private static final String NUMBER = "2.5";
    private static final String ANY = "1";

    /**
     * Forms whose arguments cannot be substituted generically: they expect a
     * concrete indicator (a moving average, a swing indicator) or values that their
     * constructor rejects when they are equal.
     */
    private static final Map<String, String> SPECIFIC_FORMS = specificForms();

    /**
     * Forms whose required argument is an indicator that no expression can build:
     * the Elliott indicators work on a scenario indicator, which is not a series of
     * {@code Num}. They must keep reporting the input type they need.
     */
    private static final Map<String, String> UNBUILDABLE_FORMS = Map.of("ELLIOTTPROJECTION(x)",
            "ElliottScenarioIndicator", "ELLIOTTINVALIDATIONLEVEL(x)", "ElliottScenarioIndicator");

    private BarSeries series;

    public ExpressionFunctionSignatureTest(NumFactory numFactory) {
        super(numFactory);
    }

    private static Map<String, String> specificForms() {
        Map<String, String> forms = new LinkedHashMap<>();
        forms.put("ATR(x, n)", "ATR(TR(), 7)");
        forms.put("MVWAP(x, n)", "MVWAP(VWAP(7), 7)");
        forms.put("DISTANCEFROMMA(x)", "DISTANCEFROMMA(SMA(Close, 7))");
        forms.put("SGMA(x, n, n)", "SGMA(Close, 15, 3)");
        forms.put("TRENDLINERESISTANCE(x, n, n)", "TrendLineResistance(RecentFractalSwingHigh(3), 3, 3)");
        forms.put("TRENDLINESUPPORT(x, n, n)", "TrendLineSupport(RecentFractalSwingLow(3), 3, 3)");
        forms.put("SWINGPOINTMARKER(x)", "SwingPointMarker(RecentFractalSwingHigh(3))");
        // the decay factor of NetMomentum has to stay within (0, 1], the generic number
        // does not
        forms.put("NetMomentum(x, n, k, k)", "NetMomentum(RSI(Close, 7), 7, 50, 0.9)");
        return forms;
    }

    @Before
    public void setUp() {
        series = new BaseBarSeriesBuilder().withNumFactory(numFactory).withName("signatures").build();
        Instant begin = Instant.parse("2024-01-02T00:00:00Z");
        double previousClose = 100;
        for (int i = 0; i < 60; i++) {
            double open = previousClose;
            double close = 100 + i + (i % 5) * 3.0;
            Instant barBegin = begin.plus(Duration.ofDays(i));
            series.barBuilder()
                    .beginTime(barBegin)
                    .endTime(barBegin.plus(Duration.ofDays(1)))
                    .openPrice(open)
                    .highPrice(Math.max(open, close) + 2)
                    .lowPrice(Math.min(open, close) - 2)
                    .closePrice(close)
                    .volume(1000 + i)
                    .amount(close * (1000 + i))
                    .trades(3)
                    .add();
            previousClose = close;
        }
    }

    // -------------------------------------------------------------- snapshot

    @Test
    public void everyFormIsListedInSnapshot() throws IOException {
        List<String> rendered = builtInForms().stream().map(FunctionSignature::describe).toList();
        if (Boolean.getBoolean("expression.signatures.update")) {
            Files.write(SNAPSHOT, rendered, StandardCharsets.UTF_8);
        }
        assertTrue("the snapshot " + SNAPSHOT + " is missing: run with -Dexpression.signatures.update=true",
                Files.isRegularFile(SNAPSHOT));
        assertEquals(Files.readAllLines(SNAPSHOT, StandardCharsets.UTF_8), rendered);
    }

    @Test
    public void everyNameHasAtLeastOneForm() {
        long names = ExpressionIndicator.getFunctionNames().stream().filter(name -> !isTestFunction(name)).count();
        long renderedNames = builtInForms().stream().map(FunctionSignature::name).distinct().count();
        assertEquals(names, renderedNames);
    }

    // ------------------------------------------------------------- compilable

    @Test
    public void everyFormCompilesAgainstASeries() {
        for (FunctionSignature signature : builtInForms()) {
            String expression = expression(signature);
            if (UNBUILDABLE_FORMS.containsKey(signature.describe())) {
                // such a form can only be reached by registering the indicator it needs
                // by hand; it must name the input type that is required
                ExpressionValidationException e = assertThrows(ExpressionValidationException.class,
                        () -> new ExpressionIndicator(series, expression));
                assertTrue(e.getMessage(), e.getMessage().contains(UNBUILDABLE_FORMS.get(signature.describe())));
                continue;
            }
            new ExpressionIndicator(series, expression);
        }
    }

    @Test
    public void everyFormPassesValidation() {
        for (FunctionSignature signature : builtInForms()) {
            if (UNBUILDABLE_FORMS.containsKey(signature.describe())) {
                continue;
            }
            ExpressionIndicator.validate(expression(signature), Map.of());
        }
    }

    // ------------------------------------------------------------- invariants

    @Test
    public void formsOfOneNameDiffer() {
        Map<String, List<String>> byName = new LinkedHashMap<>();
        for (FunctionSignature signature : builtInForms()) {
            byName.computeIfAbsent(signature.name(), key -> new ArrayList<>()).add(signature.describe());
        }
        for (Map.Entry<String, List<String>> entry : byName.entrySet()) {
            assertEquals(entry.getKey() + " has duplicate forms", entry.getValue().size(),
                    entry.getValue().stream().distinct().count());
        }
    }

    @Test
    public void formsDeclareTheirArityConsistently() {
        for (FunctionSignature signature : builtInForms()) {
            String form = signature.describe();
            assertTrue(form, signature.minArgs() <= signature.maxArgs());
            assertTrue(form, signature.parameters().size() >= signature.minArgs());
            assertTrue(form, signature.parameters().size() <= signature.maxArgs());
            if (signature.isVarArgs()) {
                assertEquals(form, FunctionSignature.UNBOUNDED, signature.maxArgs());
            } else {
                assertEquals(form, signature.minArgs(), signature.parameters().size());
                assertEquals(form, String.valueOf(signature.minArgs()), signature.describeArity());
            }
        }
    }

    // ------------------------------------------------------ explicit input series

    @Test
    public void seriesArgumentAndSeriesFromBarsAreEquivalentForTrueRange() {
        Indicator<Num> fromBars = new ExpressionIndicator(series, "ATR(7)");
        Indicator<Num> explicit = new ExpressionIndicator(series, "ATR(TR(), 7)");
        Indicator<Num> expected = new ATRIndicator(new TRIndicator(series), 7);
        for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
            assertNumEquals(expected.getValue(i), fromBars.getValue(i));
            assertNumEquals(expected.getValue(i), explicit.getValue(i));
        }
    }

    @Test
    public void narrowInputTypeIsPreferredAndGenericInputIsAccepted() {
        // the (RSIIndicator, n) form is used when the argument really is an RSI ...
        Indicator<Num> narrow = new ExpressionIndicator(series, "StochasticRSI(RSI(Close, 14), 7)");
        Indicator<Num> narrowExpected = new StochasticRSIIndicator(
                new RSIIndicator(new ClosePriceIndicator(series), 14), 7);
        // ... while any other series is turned into an RSI of its own by (x, n)
        Indicator<Num> generic = new ExpressionIndicator(series, "StochasticRSI(Close, 14)");
        Indicator<Num> genericExpected = new StochasticRSIIndicator(new ClosePriceIndicator(series), 14);
        for (int i = series.getBeginIndex() + 20; i <= series.getEndIndex(); i++) {
            assertNumEquals(narrowExpected.getValue(i), narrow.getValue(i));
            assertNumEquals(genericExpected.getValue(i), generic.getValue(i));
        }
    }

    @Test
    public void requiredInputTypeIsNamedInTheError() {
        ExpressionValidationException e = assertThrows(ExpressionValidationException.class,
                () -> new ExpressionIndicator(series, "ATR(Close, 7)"));
        assertTrue(e.getMessage(), e.getMessage().contains("TRIndicator"));
        assertTrue(e.getMessage(), e.getMessage().contains("ATR(x, n)"));
    }

    // ------------------------------------------------------------------ helpers

    private String expression(FunctionSignature signature) {
        String specific = SPECIFIC_FORMS.get(signature.describe());
        if (specific != null) {
            return specific;
        }
        StringBuilder expression = new StringBuilder(signature.name()).append('(');
        int count = Math.max(signature.minArgs(), signature.parameters().size());
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                expression.append(", ");
            }
            expression.append(argument(signature.parameters().get(i)));
        }
        return expression.append(')').toString();
    }

    private static String argument(ArgumentKind kind) {
        return switch (kind) {
        case INDICATOR -> SERIES;
        case PERIOD -> PERIOD;
        case NUMBER -> NUMBER;
        case ANY -> ANY;
        };
    }

    private static List<FunctionSignature> builtInForms() {
        return ExpressionIndicator.getFunctionSignatures()
                .stream()
                .filter(signature -> !isTestFunction(signature.name()))
                .toList();
    }

    private static boolean isTestFunction(String name) {
        return TEST_FUNCTIONS.contains(name.toUpperCase(Locale.ROOT));
    }
}
