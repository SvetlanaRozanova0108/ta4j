/*
 * SPDX-License-Identifier: MIT
 */
package org.ta4j.core.indicators.expression;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.net.JarURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import org.ta4j.core.BarSeries;
import org.ta4j.core.Indicator;
import org.ta4j.core.indicators.helpers.BoolAsNumberIndicator;
import org.ta4j.core.num.Num;

/**
 * Registry of the functions available to {@link ExpressionIndicator}.
 *
 * <p>
 * A function is registered under a name as a set of {@linkplain Variant
 * variants}: one entry per callable form, e.g. {@code ATR(n)} and
 * {@code ATR(x, n)} are two variants of the same name. When a call is resolved,
 * the first variant (in registration order) whose arity,
 * {@linkplain ArgumentKind argument kinds} and input types match the arguments
 * is used, which mirrors Java overload resolution: the most specific form comes
 * first.
 *
 * <p>
 * Besides explicitly registered functions (built-ins and user registrations)
 * the registry can be filled by a one-time reflective scan
 * ({@link #autoRegister(String...)}) over indicator classes. Every public
 * constructor of such a class whose parameters are one {@code BarSeries} and/or
 * at most one {@code Indicator} and up to two {@code int}s becomes a variant;
 * the {@code BarSeries} parameter is filled from the series of the expression,
 * so it is not an argument of the call. The function name is the class simple
 * name without the trailing {@code Indicator}, upper-cased. Names that are
 * already registered (built-ins, aliases) are never overwritten. Classes that
 * signal {@code Boolean} (candle patterns, trends) are scanned as well; their
 * result is encoded by {@link BoolAsNumberIndicator} as 1 (true), 0 (false) and
 * -1 (not judged yet), because an expression only carries numbers.
 */
final class FunctionRegistry {

    /**
     * Input type used for an argument position that accepts any indicator; every
     * argument of an expression is an {@code Indicator<Num>}, so this always
     * matches.
     */
    private static final Class<?> ANY_INPUT = Indicator.class;

    private final Map<String, Group> functions = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    synchronized Group get(String name) {
        return functions.get(name.toUpperCase(Locale.ROOT));
    }

    /**
     * Adds a variant to the given function name, creating the function when it is
     * not registered yet.
     *
     * @throws IllegalArgumentException if an existing variant of the same name
     *                                  already accepts every argument the new one
     *                                  would accept (the new form could never be
     *                                  selected)
     */
    synchronized void register(String name, Variant variant) {
        String key = name.toUpperCase(Locale.ROOT);
        Group group = functions.computeIfAbsent(key, k -> new Group(name));
        if (!group.add(variant)) {
            throw new IllegalArgumentException(
                    "function '" + name + "' already has a form accepting the arguments of this registration (forms: "
                            + group.describeForms() + ")");
        }
    }

    /**
     * Registers all variants of an auto-scanned class under one name, unless that
     * name is taken (built-ins and user functions always win).
     *
     * @return true when the name was new and all variants were registered
     */
    synchronized boolean registerIfAbsent(String name, List<Variant> variants) {
        if (variants.isEmpty() || functions.containsKey(name.toUpperCase(Locale.ROOT))) {
            return false;
        }
        Group group = new Group(name);
        for (Variant variant : variants) {
            group.add(variant);
        }
        functions.put(name.toUpperCase(Locale.ROOT), group);
        return true;
    }

    synchronized Set<String> names() {
        return Set.copyOf(functions.keySet());
    }

    /** @return every registered form, sorted by name and then by arity */
    synchronized List<FunctionSignature> signatures() {
        List<FunctionSignature> signatures = new ArrayList<>();
        for (Group group : functions.values()) {
            signatures.addAll(group.signatures());
        }
        return List.copyOf(signatures);
    }

    synchronized int size() {
        return functions.size();
    }

    // ------------------------------------------------------------- scanning

    /**
     * Reflectively scans the given packages for concrete indicator classes and
     * registers every supported constructor of them as a variant of their derived
     * name. Already registered names (built-ins, aliases, user functions) are never
     * overwritten. Intended to run once at startup.
     *
     * @param packageNames the packages to scan recursively, e.g.
     *                     {@code "org.ta4j.core.indicators"}
     * @return the number of newly registered function names
     */
    int autoRegister(String... packageNames) {
        Set<String> classNames = new LinkedHashSet<>();
        for (String packageName : packageNames) {
            classNames.addAll(findClasses(packageName));
        }
        int added = 0;
        for (String className : classNames) {
            Class<?> candidate = load(className);
            if (!isRegistrable(candidate)) {
                continue;
            }
            if (registerIfAbsent(deriveName(candidate), buildVariants(candidate))) {
                added++;
            }
        }
        return added;
    }

    private static Class<?> load(String className) {
        for (ClassLoader loader : classLoaders()) {
            try {
                return Class.forName(className, false, loader);
            } catch (Throwable ignored) {
                // try the next loader
            }
        }
        return null;
    }

    private static Iterable<ClassLoader> classLoaders() {
        LinkedHashSet<ClassLoader> loaders = new LinkedHashSet<>();
        try {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            if (contextLoader != null) {
                loaders.add(contextLoader);
            }
        } catch (SecurityException ignored) {
            // ignore
        }
        loaders.add(FunctionRegistry.class.getClassLoader());
        return loaders;
    }

    private static Set<String> findClasses(String packageName) {
        Set<String> classNames = new LinkedHashSet<>();
        String path = packageName.replace('.', '/');
        for (ClassLoader loader : classLoaders()) {
            try {
                Enumeration<URL> resources = loader.getResources(path);
                while (resources.hasMoreElements()) {
                    URL url = resources.nextElement();
                    if ("file".equals(url.getProtocol())) {
                        collectFromDirectory(new File(url.toURI()), packageName.replace('.', '/'), classNames);
                    } else if ("jar".equals(url.getProtocol())) {
                        collectFromJar(url, path, classNames);
                    }
                }
            } catch (Exception ignored) {
                // a missing/broken package root simply contributes nothing
            }
        }
        return classNames;
    }

    private static void collectFromDirectory(File dir, String packagePath, Set<String> out) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                collectFromDirectory(file, packagePath + '/' + file.getName(), out);
            } else if (file.getName().endsWith(".class")) {
                String relative = packagePath + '/' + file.getName().substring(0, file.getName().length() - 6);
                out.add(relative.replace('/', '.'));
            }
        }
    }

    private static void collectFromJar(URL url, String path, Set<String> out) {
        try {
            JarURLConnection connection = (JarURLConnection) url.openConnection();
            connection.setUseCaches(false);
            JarFile jarFile = connection.getJarFile();
            Iterator<JarEntry> entries = jarFile.entries().asIterator();
            while (entries.hasNext()) {
                JarEntry entry = entries.next();
                String entryName = entry.getName();
                if (entryName.endsWith(".class") && entryName.startsWith(path + "/")) {
                    out.add(entryName.substring(0, entryName.length() - 6).replace('/', '.'));
                }
            }
        } catch (Exception ignored) {
            // unreadable jar contributes nothing
        }
    }

    private static boolean isRegistrable(Class<?> c) {
        if (c == null || c.isInterface() || java.lang.reflect.Modifier.isAbstract(c.getModifiers())
                || !java.lang.reflect.Modifier.isPublic(c.getModifiers())) {
            return false;
        }
        String simple = c.getSimpleName();
        if (!simple.endsWith("Indicator") || simple.startsWith("Abstract") || simple.contains("Test")) {
            return false;
        }
        Class<?> signalType = indicatorTypeArgument(c);
        // a Boolean signal is exposed through the numeric encoding of
        // BoolAsNumberIndicator
        return Indicator.class.isAssignableFrom(c) && (signalType == Num.class || signalType == Boolean.class);
    }

    private static String deriveName(Class<?> c) {
        String simple = c.getSimpleName();
        return simple.substring(0, simple.length() - "Indicator".length()).toUpperCase(Locale.ROOT);
    }

    // ---------------------------------------------------- constructor binding

    /**
     * Builds one variant per supported constructor of the class, ordered the way
     * they are resolved: by increasing number of arguments and, within one number
     * of arguments, with the most specific input type first, so that a constructor
     * that asks for e.g. an {@code RSIIndicator} keeps the calls it was written
     * for.
     * <p>
     * The order is derived from the parameter types alone and never from the order
     * of {@link Class#getConstructors()}, which the JVM does not specify: two runs
     * have to register the same language.
     */
    private static List<Variant> buildVariants(Class<?> c) {
        List<Variant> variants = new ArrayList<>();
        for (Constructor<?> ctor : c.getConstructors()) {
            if (supportedSignature(ctor.getParameterTypes())) {
                Variant variant = toVariant(c, ctor);
                if (variant != null) {
                    variants.add(variant);
                }
            }
        }
        variants.sort(Comparator.comparingInt(Variant::arity)
                .thenComparingInt(FunctionRegistry::specificity)
                .thenComparing(FunctionRegistry::rankKey));
        return variants;
    }

    /**
     * Forms that ask for a concrete indicator are more specific than generic ones.
     */
    private static int specificity(Variant variant) {
        for (Class<?> inputType : variant.inputTypes()) {
            if (inputType != ANY_INPUT) {
                return 0;
            }
        }
        return 1;
    }

    /**
     * Total order for forms of the same arity and specificity. Two forms with the
     * same kinds and the same input types would be the same constructor, so this
     * key is unique per form.
     */
    private static String rankKey(Variant variant) {
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < variant.arity(); i++) {
            key.append(variant.kindAt(i).token())
                    .append(':')
                    .append(variant.inputTypeAt(i) == ANY_INPUT ? "*" : variant.inputTypeAt(i).getName())
                    .append(';');
        }
        return key.toString();
    }

    /**
     * Builds a variant for a supported constructor, or {@code null} when the
     * constructor cannot be bound.
     */
    private static Variant toVariant(Class<?> c, Constructor<?> ctor) {
        Class<?>[] parameterTypes = ctor.getParameterTypes();
        Type[] genericParameterTypes = ctor.getGenericParameterTypes();
        List<ArgumentKind> kinds = new ArrayList<>();
        List<Class<?>> inputTypes = new ArrayList<>();
        for (int i = 0; i < parameterTypes.length; i++) {
            Class<?> parameterType = parameterTypes[i];
            if (parameterType == BarSeries.class) {
                continue;
            }
            if (Indicator.class.isAssignableFrom(parameterType)) {
                Class<?> argument = indicatorArgumentOf(parameterType, genericParameterTypes[i]);
                if (argument != null && argument != Num.class) {
                    return null; // an expression only carries Num series, e.g. no Indicator<Boolean>
                }
                kinds.add(ArgumentKind.INDICATOR);
                inputTypes.add(parameterType);
            } else if (parameterType == int.class) {
                kinds.add(ArgumentKind.PERIOD);
                inputTypes.add(ANY_INPUT);
            } else {
                return null;
            }
        }
        boolean booleanSignal = indicatorTypeArgument(c) == Boolean.class;
        ExpressionFunction function = (args, series) -> {
            Object[] initArgs = new Object[parameterTypes.length];
            int argIndex = 0;
            for (int i = 0; i < parameterTypes.length; i++) {
                if (parameterTypes[i] == BarSeries.class) {
                    initArgs[i] = series;
                } else if (Indicator.class.isAssignableFrom(parameterTypes[i])) {
                    initArgs[i] = args.get(argIndex++).indicator();
                } else {
                    initArgs[i] = args.get(argIndex++).positiveInt();
                }
            }
            try {
                Indicator<?> indicator = (Indicator<?>) ctor.newInstance(initArgs);
                return booleanSignal ? new BoolAsNumberIndicator((Indicator<Boolean>) indicator)
                        : (Indicator<Num>) indicator;
            } catch (InstantiationException | IllegalAccessException e) {
                throw new ExpressionValidationException(
                        "cannot instantiate " + c.getSimpleName() + ": " + e.getMessage());
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                throw new ExpressionValidationException(c.getSimpleName() + ": " + cause.getMessage());
            } catch (IllegalArgumentException e) {
                throw new ExpressionValidationException(
                        c.getSimpleName() + ": incompatible arguments (" + e.getMessage() + ")");
            }
        };
        int arity = kinds.size();
        return new Variant(kinds, inputTypes, arity, arity, function);
    }

    /**
     * @param parameterType        the raw type of a constructor parameter
     * @param genericParameterType the declared type of the same parameter
     * @return the type a parameter of type {@code Indicator<X} signals ({@code Num}
     *         for a price series; a concrete class such as {@code RSIIndicator} is
     *         asked for its own signal type), or {@code null} when the type is not
     *         spelled out (a raw or generic {@code Indicator}, which is treated as
     *         a {@code Num} series)
     */
    private static Class<?> indicatorArgumentOf(Class<?> parameterType, Type genericParameterType) {
        if (genericParameterType instanceof ParameterizedType type && rawType(type) == Indicator.class
                && type.getActualTypeArguments()[0] instanceof Class<?> argument) {
            return argument;
        }
        return parameterType == Indicator.class ? null : indicatorTypeArgument(parameterType);
    }

    private static boolean supportedSignature(Class<?>[] parameterTypes) {
        boolean hasSeries = false;
        boolean hasIndicator = false;
        boolean hasInt = false;
        for (Class<?> parameterType : parameterTypes) {
            if (parameterType == BarSeries.class) {
                if (hasSeries) {
                    return false;
                }
                hasSeries = true;
            } else if (Indicator.class.isAssignableFrom(parameterType)) {
                if (hasIndicator) {
                    return false; // only a single indicator argument is supported
                }
                hasIndicator = true;
            } else if (parameterType == int.class) {
                hasInt = true;
            } else {
                return false;
            }
        }
        if (!hasSeries && !hasIndicator) {
            return false; // a constructor without series and without indicator input
        }
        // at most two int parameters (e.g. diBarCount, adxBarCount)
        long intCount = Arrays.stream(parameterTypes).filter(t -> t == int.class).count();
        return intCount <= 2 && (!hasInt || hasSeries || hasIndicator);
    }

    // --------------------------------------------------- generic resolution

    /**
     * Resolves the type argument {@code X} of the implemented {@code Indicator<X}
     * through the whole class hierarchy (with type-variable substitution), or
     * {@code null} when it cannot be resolved.
     */
    static Class<?> indicatorTypeArgument(Class<?> c) {
        Map<TypeVariable<?>, Class<?>> bindings = new HashMap<>();
        Class<?> current = c;
        while (current != null && current != Object.class) {
            for (Type iface : current.getGenericInterfaces()) {
                if (rawType(iface) == Indicator.class) {
                    return resolveArgument(iface, bindings);
                }
            }
            Type supertype = current.getGenericSuperclass();
            if (supertype == null) {
                return null;
            }
            Class<?> superRaw = rawType(supertype);
            if (superRaw == Indicator.class) {
                return resolveArgument(supertype, bindings);
            }
            if (supertype instanceof ParameterizedType parameterized && superRaw != null) {
                TypeVariable<?>[] superParams = superRaw.getTypeParameters();
                Type[] actuals = parameterized.getActualTypeArguments();
                for (int i = 0; i < Math.min(superParams.length, actuals.length); i++) {
                    Class<?> bound = resolveClass(actuals[i], bindings);
                    if (bound != null) {
                        bindings.putIfAbsent(superParams[i], bound);
                    }
                }
            }
            current = superRaw;
        }
        return null;
    }

    private static Class<?> resolveArgument(Type parameterized, Map<TypeVariable<?>, Class<?>> bindings) {
        if (parameterized instanceof ParameterizedType type) {
            return resolveClass(type.getActualTypeArguments()[0], bindings);
        }
        return null;
    }

    private static Class<?> resolveClass(Type type, Map<TypeVariable<?>, Class<?>> bindings) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        if (type instanceof TypeVariable<?> variable) {
            return bindings.get(variable);
        }
        return null;
    }

    private static Class<?> rawType(Type type) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        if (type instanceof ParameterizedType parameterized) {
            return (Class<?>) parameterized.getRawType();
        }
        return null;
    }

    // ------------------------------------------------------------- variants

    /**
     * One callable form of a function: the kinds of its arguments, the runtime type
     * required for its indicator arguments and the factory building the indicator
     * for a matching call.
     */
    record Variant(List<ArgumentKind> kinds, List<Class<?>> inputTypes, int minArgs, int maxArgs,
            ExpressionFunction function) {

        Variant {
            kinds = List.copyOf(kinds);
            inputTypes = List.copyOf(inputTypes);
            if (inputTypes.size() != kinds.size()) {
                throw new IllegalArgumentException("every argument position needs an input type");
            }
        }

        /**
         * @param kindsSpec the kinds of the fixed argument positions, e.g.
         *                  {@code "x,n"} (see {@link ArgumentKind#parse(String)})
         * @param function  the factory building the indicator for a matching call
         * @return a variant of exactly {@code kindsSpec.length()} arguments that
         *         accepts any indicator at every position
         */
        static Variant of(String kindsSpec, ExpressionFunction function) {
            List<ArgumentKind> kinds = ArgumentKind.parse(kindsSpec);
            return new Variant(kinds, Collections.nCopies(kinds.size(), ANY_INPUT), kinds.size(), kinds.size(),
                    function);
        }

        /** @return a var-args variant that accepts anything at every position */
        static Variant varArgs(String kindsSpec, ExpressionFunction function) {
            List<ArgumentKind> kinds = ArgumentKind.parse(kindsSpec);
            return new Variant(kinds, Collections.nCopies(kinds.size(), ANY_INPUT), kinds.size(),
                    FunctionSignature.UNBOUNDED, function);
        }

        /** @return a variant accepting anything at every position of the range */
        static Variant any(int minArgs, int maxArgs, ExpressionFunction function) {
            return new Variant(Collections.nCopies(minArgs, ArgumentKind.ANY), Collections.nCopies(minArgs, ANY_INPUT),
                    minArgs, maxArgs, function);
        }

        /** @return the number of declared (fixed) argument positions */
        int arity() {
            return kinds.size();
        }

        /**
         * @return the kind of the given position (positions beyond the declared ones
         *         accept any kind)
         */
        ArgumentKind kindAt(int position) {
            return position < kinds.size() ? kinds.get(position) : ArgumentKind.ANY;
        }

        Class<?> inputTypeAt(int position) {
            return position < inputTypes.size() ? inputTypes.get(position) : ANY_INPUT;
        }

        boolean matchesArity(int count) {
            return count >= minArgs && count <= maxArgs;
        }

        /** @return true when compiled arguments may use this form */
        boolean accepts(List<ExpressionArgument> args) {
            if (!matchesArity(args.size())) {
                return false;
            }
            for (int i = 0; i < args.size(); i++) {
                ExpressionArgument arg = args.get(i);
                if (!kindAt(i).accepts(arg.isNumber()) || !inputTypeAt(i).isInstance(arg.indicator())) {
                    return false;
                }
            }
            return true;
        }

        /**
         * @param count   the number of arguments of a call
         * @param numbers one flag per argument: true for a numeric constant
         * @return true when the shape of the arguments (without their runtime types)
         *         may use this form
         */
        boolean acceptsShape(int count, List<Boolean> numbers) {
            if (!matchesArity(count)) {
                return false;
            }
            for (int i = 0; i < count; i++) {
                if (!kindAt(i).accepts(numbers.get(i))) {
                    return false;
                }
            }
            return true;
        }

        /** @return true when this form accepts every argument list of the other */
        boolean covers(Variant other) {
            if (minArgs != other.minArgs || maxArgs != other.maxArgs) {
                return false;
            }
            for (int i = 0; i < other.kinds.size(); i++) {
                if (!covers(kindAt(i), other.kindAt(i)) || inputTypeAt(i) != ANY_INPUT) {
                    return false;
                }
            }
            return true;
        }

        private static boolean covers(ArgumentKind broader, ArgumentKind narrower) {
            return broader == narrower || broader == ArgumentKind.ANY || broader == ArgumentKind.INDICATOR
                    || (broader == ArgumentKind.NUMBER && narrower == ArgumentKind.PERIOD);
        }

        /** @return this form for the given function name */
        FunctionSignature signature(String name) {
            return new FunctionSignature(name, minArgs, maxArgs, kinds);
        }
    }

    /** All variants registered under one name, in resolution order. */
    static final class Group {

        private final String name;
        private final List<Variant> variants = new ArrayList<>();

        Group(String name) {
            this.name = name;
        }

        /**
         * Appends a variant unless an existing one already accepts everything it would
         * accept.
         *
         * @return true when the variant was added
         */
        boolean add(Variant variant) {
            for (Variant existing : variants) {
                if (existing.covers(variant)) {
                    return false;
                }
            }
            variants.add(variant);
            return true;
        }

        List<Variant> variants() {
            return List.copyOf(variants);
        }

        int minArgs() {
            return variants.stream().mapToInt(Variant::minArgs).min().orElse(0);
        }

        int maxArgs() {
            return variants.stream().mapToInt(Variant::maxArgs).max().orElse(0);
        }

        /** @return the most specific form matching the arguments, or null */
        Variant resolve(List<ExpressionArgument> args) {
            for (Variant variant : variants) {
                if (variant.accepts(args)) {
                    return variant;
                }
            }
            return null;
        }

        /** @return true when some form matches the shape of the arguments */
        boolean acceptsShape(int count, List<Boolean> numbers) {
            for (Variant variant : variants) {
                if (variant.acceptsShape(count, numbers)) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Explains why no form matched already compiled arguments: forms that are
         * written in the right way but expect a more specific indicator are named with
         * the type they need.
         *
         * @param args the arguments of the call
         * @return the hint, or {@code null} when no form was rejected by its input type
         */
        String explainMismatch(List<ExpressionArgument> args) {
            for (Variant variant : variants) {
                if (!variant.matchesArity(args.size())) {
                    continue;
                }
                for (int i = 0; i < args.size(); i++) {
                    Class<?> required = variant.inputTypeAt(i);
                    if (required != ANY_INPUT && !required.isInstance(args.get(i).indicator())) {
                        return "the form " + variant.signature(name).describe() + " needs a " + required.getSimpleName()
                                + " as argument " + (i + 1) + " (e.g. "
                                + required.getSimpleName().replace("Indicator", "") + "(...))";
                    }
                }
            }
            return null;
        }

        /**
         * @return one signature per distinguishable form of this function; two
         *         overloads that are written in the same way (e.g. an
         *         {@code Indicator<Num>} parameter and a more specific indicator
         *         parameter) are reported once, for the most specific of them
         */
        List<FunctionSignature> signatures() {
            List<FunctionSignature> signatures = new ArrayList<>();
            for (Variant variant : variants) {
                FunctionSignature signature = variant.signature(name);
                boolean rendered = signatures.stream().anyMatch(known -> known.describe().equals(signature.describe()));
                if (!rendered) {
                    signatures.add(signature);
                }
            }
            return signatures;
        }

        /**
         * @return all forms of this function, e.g. {@code "MACD(x) | MACD(x, n, n)"}
         */
        String describeForms() {
            return signatures().stream().map(FunctionSignature::describe).collect(Collectors.joining(" | "));
        }

        @Override
        public String toString() {
            return describeForms();
        }
    }
}
