/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.ta4j.core.BarSeries;
import org.ta4j.core.BaseBarSeriesBuilder;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.num.DoubleNum;

/**
 * Tests the rendering and the validation of {@link FunctionSignature} and
 * {@link ArgumentKind}.
 */
public class FunctionSignatureTest {

    @Test
    public void rendersSeriesAndPeriod() {
        FunctionSignature signature = new FunctionSignature("SMA", 2, 2,
                List.of(ArgumentKind.INDICATOR, ArgumentKind.PERIOD));
        assertEquals("SMA(x, n)", signature.describe());
        assertEquals("2", signature.describeArity());
        assertFalse(signature.isVarArgs());
        assertEquals("SMA(x, n)", signature.toString());
    }

    @Test
    public void rendersFormWithoutArguments() {
        FunctionSignature signature = new FunctionSignature("TR", 0, 0, List.of());
        assertEquals("TR()", signature.describe());
    }

    @Test
    public void rendersNumberAndAnyKinds() {
        FunctionSignature signature = new FunctionSignature("SUPERTREND", 2, 2,
                List.of(ArgumentKind.PERIOD, ArgumentKind.NUMBER));
        assertEquals("SUPERTREND(n, k)", signature.describe());
    }

    @Test
    public void rendersVarArgsForm() {
        FunctionSignature signature = new FunctionSignature("ADD", 2, FunctionSignature.UNBOUNDED,
                List.of(ArgumentKind.ANY, ArgumentKind.ANY));
        assertEquals("ADD(a, a...)", signature.describe());
        assertEquals("at least 2", signature.describeArity());
        assertTrue(signature.isVarArgs());
    }

    @Test
    public void parsesKindSpecifications() {
        assertEquals(List.of(), ArgumentKind.parse(""));
        assertEquals(List.of(ArgumentKind.INDICATOR), ArgumentKind.parse("x"));
        assertEquals(List.of(ArgumentKind.INDICATOR, ArgumentKind.PERIOD), ArgumentKind.parse("x,n"));
        assertEquals(List.of(ArgumentKind.INDICATOR, ArgumentKind.PERIOD, ArgumentKind.NUMBER, ArgumentKind.ANY),
                ArgumentKind.parse(" x , n,k ,a"));
        assertThrows(IllegalArgumentException.class, () -> ArgumentKind.parse("x,q"));
    }

    @Test
    public void kindsAcceptArgumentsByShape() {
        assertTrue(ArgumentKind.INDICATOR.accepts(true));
        assertTrue(ArgumentKind.INDICATOR.accepts(false));
        assertTrue(ArgumentKind.PERIOD.accepts(true));
        assertFalse(ArgumentKind.PERIOD.accepts(false));
        assertTrue(ArgumentKind.NUMBER.accepts(true));
        assertFalse(ArgumentKind.NUMBER.accepts(false));
        assertTrue(ArgumentKind.ANY.accepts(true));
        assertTrue(ArgumentKind.ANY.accepts(false));
    }

    @Test
    public void kindsAcceptCompiledArguments() {
        BarSeries series = new BaseBarSeriesBuilder().build();
        ExpressionArgument constant = ExpressionArgument.ofConstant(DoubleNum.valueOf(3), series);
        assertTrue(ArgumentKind.PERIOD.accepts(constant));
        assertTrue(ArgumentKind.INDICATOR.accepts(constant));
        assertTrue(ArgumentKind.NUMBER.accepts(constant));
        assertTrue(ArgumentKind.ANY.accepts(constant));

        ExpressionArgument indicator = ExpressionArgument.ofIndicator(new ClosePriceIndicator(series));
        assertTrue(ArgumentKind.INDICATOR.accepts(indicator));
        assertTrue(ArgumentKind.ANY.accepts(indicator));
        assertFalse(ArgumentKind.PERIOD.accepts(indicator));
        assertFalse(ArgumentKind.NUMBER.accepts(indicator));
    }

    @Test
    public void rejectsInconsistentSignatures() {
        assertThrows(IllegalArgumentException.class, () -> new FunctionSignature(" ", 1, 1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new FunctionSignature("SMA", 3, 2, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new FunctionSignature("SMA", 2, 2, List.of(ArgumentKind.INDICATOR)));
    }

    @Test
    public void registryExposesFormsOfTheExpressionLanguage() {
        List<FunctionSignature> signatures = ExpressionIndicator.getFunctionSignatures();
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("SMA(x, n)")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("Add(a, a...)")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("MACD(x)")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("MACD(x, n, n)")));
        // a legacy form and its explicit-input twin are both registered
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("ATR(n)")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("ATR(x, n)")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("SuperTrend()")));
        assertTrue(signatures.stream().anyMatch(s -> s.describe().equals("SuperTrend(n, k)")));
        // forms are sorted by name, so every name appears in one block
        List<String> names = signatures.stream().map(FunctionSignature::name).toList();
        for (int i = 1; i < names.size(); i++) {
            assertTrue(names.get(i).compareToIgnoreCase(names.get(i - 1)) >= 0);
        }
        // the documented example expressions keep their meaning
        ExpressionIndicator.validate("ATR(14)", Map.of());
        ExpressionIndicator.validate("SuperTrend()", Map.of());
        ExpressionIndicator.validate("DonchianUpper(20)", Map.of());
        ExpressionIndicator.validate("IchimokuTenkanSen()", Map.of());
    }
}
