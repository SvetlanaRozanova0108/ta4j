# Индикаторы-выражения (`ExpressionIndicator`) — инструкция

Документ описывает, как писать строки-выражения для `org.ta4j.core.indicators.expression.ExpressionIndicator`: синтаксис, как разрешаются имена и параметры, какие функции доступны и какие аргументы каждая требует.

Списки функций и форм в разделе 8 сверены с фактическим реестром движка (`ExpressionIndicator.getFunctionNames()` и
`ExpressionIndicator.getFunctionSignatures()`): **268 имён, 319 форм**.

---

## 1. Java API

```java
BarSeries series = ...;

// 1) простая строка
Indicator<Num> ind = new ExpressionIndicator(series, "SMA(Close, 10)");

// 2) строка + словарь параметров (имя -> число)
Map<String, Number> params = Map.of("rsiPeriod", 5, "smaPeriod", 10, "threshold", 50);
Indicator<Num> ind2 = new ExpressionIndicator(series, "(> RSI(Close, rsiPeriod) threshold)", params);

// 3) валидация без серии (синтаксис, имена, арность, роли аргументов) — до вычислений
ExpressionIndicator.validate("(> RSI(Close, rsiPeriod) threshold)", params);

// 4) свои функции (с ролями аргументов) и свои пакеты индикаторов
ExpressionIndicator.registerFunction("MyInd", "x,n",
        (args, s) -> new MyIndicator(args.get(0).indicator(), args.get(1).positiveInt()));
ExpressionIndicator.autoRegisterFunctions("com.mycompany.indicators");

// 5) машинные списки: имена и все формы (перегрузки) каждой функции
Set<String> names = ExpressionIndicator.getFunctionNames();
List<FunctionSignature> forms = ExpressionIndicator.getFunctionSignatures();
// forms.get(0).describe() -> "ATR(n)", "ATR(x, n)", "Add(a, a...)", ...
```

Значение выражения — всегда число `Num` (целые периоды — положительные целые числа). Результат сравнения/логики — `1` (истина) или `0` (ложь). Любое ненулевое число считается «истиной» в `And/Or/Not/Xor/Nand/Nor` (`NaN` — ложь).

Ошибки (неизвестное имя, неверная арность, незакрытая скобка, не-целый период и т.п.) — `ExpressionValidationException` с позицией символа в строке. Проверка делится на две фазы: `parse + validate` (структура, имена, арности и **роли** аргументов — сколько форм у функции, какие из них совпадают по числу аргументов и по «число/серия» в каждой позиции) и `compile` (фактические типы серий и построение дерева индикаторов) — обе выполняются в конструкторе, до первого `getValue`. Поэтому «валидное» по `validate()` выражение может всё ещё упасть при компиляции — например, если вложенный вызов не собирает тот конкретный индикатор, который нужен узкой форме (см. раздел 7).

---

## 2. Синтаксис

Три взаимозаменяемые нотации, можно смешивать в одной строке:

| Нотация | Пример |
|---|---|
| функциональная (скобки сразу после имени, аргументы через запятую) | `SMA(RSI(AVG(High, Low), 5), 10)` |
| оператор-функция (имя-токен содержит оператор, операнды в скобках) | `A>B(MovAvg(Close, 10), RSI(Close, 14))` |
| lisp-подобная (префиксная, аргументы через пробел, скобки вокруг всего вызова) | `(SMA (RSI (AVG High Low) 5) 10)` |

Правила:

- **Пример из ТЗ** `A>B(SMA(RSI(AVG(High,Low), 5), 10), RSI(AVG(High,Low), 5))` — это **готовое валидное выражение**: `A>B` — одно имя функции (его символы допустимы в идентификаторе), `A` и `B` внутри него — часть имени, а не переменные. Эквиваленты:
  ```
  Greater(SMA(RSI(AVG(High, Low), 5), 10), RSI(AVG(High, Low), 5))
  (> (SMA (RSI (AVG High Low) 5) 10) (RSI (AVG High Low) 5))
  ```
  Полный набор токенов-операторов — разделы 4–5.
- **Регистр имён функций не важен**: `rsi(...)`, `RSI(...)`, `Rsi(...)` — одно и то же.
- **Числовые литералы**: целые, дробные, экспоненциальные, отрицательные (`5`, `2.5`, `-1.5`, `1e3`).
- **Имена параметров** из словаря подставляются везде, где ожидается число: `SMA(Close, smaPeriod)`. Разрешение имён: сначала функции (в т.ч. данные `High`...), затем словарь параметров; литералы и параметры взаимозаменяемы. Имя параметра не должно совпадать с именем функции — функция имеет приоритет.
- **Пробелы и запятые** — свободные разделители; запятая необязательна в lisp-нотации: `SMA(Close 5)` ≡ `SMA(Close, 5)`.
- **Важно про скобки**: `(` должно стоять вплотную к имени, иначе имя разбирается как отдельный атом-идентификатор. Для функции с аргументами это ошибка: `SMA (Close, 5)` → `unexpected token '('`, а в позиции аргумента (`Add(SMA (Close, 5), 1)`) — `function 'SMA' requires arguments (write it as 'SMA(...)')`. Lisp-нотация работает только со скобкой вокруг всего вызова: `(SMA Close 5)`, `(> Close 1)`; голое `>` / `SMA` без скобок — ошибка (если только имя не зарегистрировано как 0-аргументное или не передано в словаре параметров).
- **Вложенность не ограничена**: `SMA(SMA(SMA(...,2),2),2)` любой глубины.
- Одиночную пару скобок без имени можно использовать как группировку: `((SMA Close 5))`.

Примеры «правильно/неправильно»:

```
SMA(Close, 3)                        // верно
(> (EMA Close 5) (EMA Close 20))     // верно (lisp)
A>B(EMA(Close, 5), EMA(Close, 20))   // верно (оператор-функция)
(Foo 1)                              // НЕВЕРНО: неизвестная функция 'Foo'
SMA(Close)                           // НЕВЕРНО: SMA требует 2 аргумента
SMA (Close, 3)                       // НЕВЕРНО: пробел перед скобкой — 'SMA' читается как атом
SMA(Close, 0)                        // НЕВЕРНО: период должен быть целым >= 1
SMA(Close, 2))                       // НЕВЕРНО: лишняя закрывающая скобка (at position 13)
SMA(Close, 5                         // НЕВЕРНО: missing ')' after 'SMA'
```

---

## 3. Данные (атомы)

Серия свечей доступна через атомы (без аргументов). Канонические имена и авто-алиасы:

| Атом | Значение | Алиасы (авто) |
|---|---|---|
| `High` | max цены свечи | `HighPrice` |
| `Low` | min цены свечи | `LowPrice` |
| `Open` | цена открытия | `OpenPrice` |
| `Close` | цена закрытия | `ClosePrice` |
| `Volume` | объём | |
| `Amount` | денежный объём | |
| `TypicalPrice` | (H+L+C)/3 | |
| `MedianPrice` | (H+L)/2 | |

Дополнительно доступны (авто-регистрация, все без аргументов): `TR`, `RealBody`, `UpperShadow`, `LowerShadow`, `CloseLocationValue`, `ClosePriceDifference`, `ClosePriceRatio`, `PlusDM`, `MinusDM`.

Пример: `(SMA (AVG High Low) 10)` ≡ `SMA(MedianPrice, 10)` — оба дают среднее (H+L)/2.

---

## 4. Арифметика и математика

| Функция | Форма оператора | Аргументы | Пример | Результат |
|---|---|---|---|---|
| `Add` | `A+B` | a, b, ... (2+) | `Add(1, 2, 3)` | 6 |
| `Subtract` | `A-B` | a, b (2) | `Subtract(Close, SMA(Close,5))` | отклонение от SMA |
| `Multiply` | `A*B` | a, b, ... (2+) | `Multiply(Close, 1.05)` | Close +5% |
| `Divide` | `A/B` | a, b (2) | `Divide(Close, Lag(Close, 1))` | отношение к прошлому закрытию |
| `Modulo` | `A%B` | a, b (2) | `Modulo(Close, 10)` | остаток |
| `Min` / `Max` | — | 2+ | `Max(1, 2, 3)` | 3 |
| `Avg` | — | 2+ | `Avg(High, Low)` | середина диапазона |
| `Abs`, `Sqrt`, `Ln` (натуральный), `Log` (десятичный), `Exp`, `Neg` | — | x (1) | `Abs(Subtract(Close, Open))` | |
| `Pow` | — | x, n (2), `n` — целое ≥ 1 | `Pow(Close, 2)` | квадрат |

Голый `Avg` — среднее арифметическое, а не скользящая средняя; скользящая — `MovAvg`/`SMA` (см. раздел 6).

Тригонометрия (аргумент 1): `Sin Cos Tan ASin ACos ATan Sinh Cosh Tanh` — в радианах; версии с суффиксом `D` (`SinD`, `ATanD`, `SinhD`, ...) — в градусах (у обратных в градусах результат; у гиперболических `*D` аргумент конвертируется deg→rad).

```
ASinD(0.5)          // 30
CosD(60)            // 0.5
ATan(Divide(Subtract(Close, PreviousValue(Close)), Close))  // угол движения в радианах
A-B(MaxValue(High, 10), A*B(ATR(14), 2))                     // уровень трейлинг-стопа
```

---

## 5. Сравнения и логика (результат 1/0)

| Оператор | Синонимы | Арность |
|---|---|---|
| `>` | `Greater`, `GreaterThan`, `A>B` | 2 |
| `>=` | `GreaterOrEqual`, `A>=B` | 2 |
| `<` | `Less`, `LessThan`, `A<B` | 2 |
| `<=` | `LessOrEqual`, `A<=B` | 2 |
| `=` | `Equal`, `A=B` | 2 (точное равенство double) |
| `!=` | `NotEqual`, `A!=B`, `A<>B` | 2 |
| `And` | | 2+ (все ненулевые) |
| `Or` | | 2+ (хотя бы один ненулевой) |
| `Not` | | 1 |
| `Xor`, `Nand`, `Nor` | | 2 |

Скобочная форма `>`/`>=`/`<`/`<=`/`=`/`!=` работает и как функция (`>(Close, 1)`), и в lisp-нотации (`(> Close 1)`), но только со скобками вокруг вызова. Стандарт для правил — форма `A<op>B(...)`: она односложна и не ломается при смешении нотаций.

Пересечение уровня (crossover) отдельным оператором не задаётся — эмулируется через `Lag`:

```
// X пересёк уровень L снизу вверх на текущем баре
And(A>B(X, L), A<=B(Lag(X, 1), L))
```

Примеры сигналов:

```
// «золотое пересечение»: медленная SMA выше быстрой EMA
(> (SMA Close 50) (EMA Close 20))
A>B(SMA(Close, 50), EMA(Close, 20))

// RSI-фильтр: RSI(14) > 50 И MACD-сигнал положителен
(And (> (RSI Close 14) 50) (> (MACD Close) 0))
And(A>B(RSI(Close, 14), 50), A>B(MACD(Close), 0))

// свеча закрылась выше максимума предыдущего дня (учитывается накопленный DayHigh со сдвигом)
A-B(Close, Lag(DayHigh, 1))
```

---

## 6. Индикаторы: группы и параметры

Обозначения: `x` — любая числовая серия (атом данных, вызов индикатора, арифметика); `n`, `s`, `l` — целые периоды (≥1), которые обязаны быть **числовым литералом или параметром** (серия в этой позиции — ошибка валидации); `k` — вещественное число (тоже константа); аргументы в скобках `[...]` — необязательные, т.е. у функции несколько форм: `BollingerUpper(x, n)` и `BollingerUpper(x, n, k)` — это две записи одной функции, а не диапазон арностей. Голое имя без скобок допустимо, только если у функции есть форма без аргументов: `SuperTrend` = `SuperTrend()`.

### Скользящие средние
| Функция | Параметры |
|---|---|
| `SMA(x, n)` | простое среднее |
| `EMA(x, n)` | экспоненциальная |
| `WMA(x, n)` / авто `LWMA` | линейно-взвешенная |
| `HMA(x, n)`, `DEMA`/`DoubleEMA(x, n)`, `TEMA`/`TripleEMA(x, n)`, `ZLEMA(x, n)`, `TMA(x, n)`, `SMMA(x, n)`, `LSMA(x, n)` | сглаженные |
| `VWMA(x, n)` | volume-weighted (объём берётся из серии) |
| `KAMA(x)` = (10, 2, 30); `KAMA(x, n)` = (n, n, n); `KAMA(x, n, m)` = (n, m, m) | адаптивная Кауфмана (effectiveRatio, fast, slow) |
| алиасы NSTRDIND: `MovAvg(x, n)`→SMA, `ExpAvg(x, n)`→EMA, `LinWgtAvg(x, n)`→WMA, `VolWgtAvg(x, n)`→VWMA | |
| авто: `MMA(x, n)`, `WILDERSMA(x, n)`, `ATMA(x, n)`, `MCGINLEYMA(x, n)`, `SGMA(x, n1, n2)`, `DMA(x, n1, n2)`, `EDMA(x, n1, n2)`, `VIDYA(x, n1, n2)` | см. приложение |

### Осцилляторы и каналы
| Функция | Параметры |
|---|---|
| `RSI(x, n)` | |
| `CMO(x, n)`, `ROC(x, n)`, `Momentum(x, n)`, `UlcerIndex(x, n)`, `Fisher(x, n)` | |
| `DPO(n)`, `DPO(x, n)` | без `x` — по Close |
| `Stochastic(x, n)` | базовый стохастик |
| `StochasticOscillatorK(n)`, `StochasticOscillatorK(x, n)`; `StochasticOscillatorD(x)` | K для произвольной серии считается против High/Low серии; D сглаживает входную серию, обычно в неё передают K-стохастик |
| `StochasticRsi(n)`, `StochasticRsi(x, n)` | в позиции `x` уместен `RSI(x, n)`; для другой серии RSI строится по ней самой |
| `MACD(x)`, `MACD(x, short, long)` | стандарт 12/26; арность 2 (`MACD(x, n)`) не зарегистрирована |
| `MACDSignal(x, signal)`, `MACDSignal(x, signal, short, long)` | сигнал = EMA от MACD; арность 3 не зарегистрирована |
| `PPO(x)`, `PPO(x, short, long)` | %MACD; арность 2 не зарегистрирована |
| `BollingerUpper(x, n[, k])`, `BollingerLower(x, n[, k])`, `BollingerBandWidth(x, n[, k])` | k — множитель σ, по умолчанию 2 |
| `BollingerBandsMiddle(x)` | средняя полоса (SMA) от входной серии |
| `DonchianUpper(n)`, `DonchianLower(n)`, `DonchianMiddle(n)` | по High/Low серии; есть авто-двойники `DonchianChannelUpper/Lower/Middle(n)` |
| `SuperTrend()`, `SuperTrend(n, multiplier)` | арность 1 не зарегистрирована; `SuperTrendUpperBand()`, `SuperTrendLowerBand()` |
| `KeltnerChannelMiddle(n)`, `KeltnerChannelMiddle(x, n)` | без `x` — по Close |
| `ADX(n)`, `ADX(n1, n2)` | второй вариант — отдельные периоды DI и ADX |
| `DX(n)`, `PlusDI(n)`, `MinusDI(n)` | авто, только периоды |
| `CCI(n)`, `CCI(x, n)` | без `x` — по типичной цене |
| `WilliamsR(n)`, `WilliamsR(x, n)` | `x` — цена против High/Low серии |
| `RWIHigh(n)`, `RWIHigh(x, n)`, `RWILow(n)`, `RWILow(x, n)` | `x` заменяет High/Low текущего бара, экстремум окна — из баров |
| `ATR(n)`, `ATR(TR(), n)` | вторая форма принимает только `TRIndicator` |
| `AroonUp(n)`, `AroonUp(x, n)`, `AroonDown(n)`, `AroonDown(x, n)`, `AroonOscillator(n)` | без `x` — по High/Low |
| `TrueStrengthIndex(x)`, `TrueStrengthIndex(x, short, long)`, `ConnorsRsi(x)`, `KST(x)`, `SchaffTrendCycle(x)`, `CoppockCurve(x)`, `Streak(x)` | |
| `MacdV()`, `MacdV(x)`, `MacdV(n1, n2)`, `MacdV(x, n1, n2)` | MACD по объёму |
| `SqueezePro(n)`, `SqueezePro(x, n)`, `Chop(n, scaleTo)`, `IntraDayMomentumIndex(n)`, `KRI(n)`, `KRI(x, n)`, `MassIndex(n1, n2)`, `RAVI(x, n1, n2)` | `SqueezePro(x, n)` — моментум и полосы Боллинджера по другой серии, ширина канала Кельтнера — по TR и High/Low баров; у `Chop` и `IntraDayMomentumIndex` аргументы — только периоды |
| `IchimokuTenkanSen([n])`, `IchimokuKijunSen([n])`, `IchimokuSenkouSpanA([n1, n2])`, `IchimokuSenkouSpanB([n[, offset]])`, `IchimokuChikouSpan([n])`, `IchimokuLine(n)` | периоды по умолчанию — 9/26/52 |
| `ParabolicSar()`, `ChandelierExitLong()`, `ChandelierExitShort()`, `AwesomeOscillator()`, `AwesomeOscillator(x)`, `AwesomeOscillator(x, n1, n2)`, `TrendLineSupport([n][, n])`, `TrendLineResistance([n][, n])`, `RecentFractalSwingHigh([n])`, `RecentFractalSwingLow([n])`, `RecentZigZagSwingHigh()`, `RecentZigZagSwingLow()` | без аргументов — дефолты классов |
| `AccelerationDeceleration()`, `AccelerationDeceleration(x)`, `AccelerationDeceleration(n1, n2)`, `AccelerationDeceleration(x, n1, n2)` | без `x` — по MedianPrice |

### Объёмные / поток денег
`OBV()` (он же `OnBalanceVolume()`), `MFI(n)` (он же `MoneyFlowIndex(n)`), авто: `AccumulationDistribution()`, `ChaikinMoneyFlow(n)`, `ChaikinOscillator([n1, n2])`, `NVI()`, `PVI()`, `PVO([n][, n])`, `VWAP(n)`, `MVWAP(VWAP(n), n)` (первый аргумент — именно `VWAPIndicator`), `ROCV(n)`, `TimeSegmentedVolume(n)`, `RelativeVolumeStandardDeviation(n)`, `III()`.

### Статистика и вспомогательные
| Функция | Параметры | Синоним (авто) |
|---|---|---|
| `StdDev(x, n)` | станд. отклонение | `StandardDeviation` |
| `Variance(x, n)` | | |
| `MeanDev(x, n)` | среднее отклонение | `MeanDeviation` |
| `StdErr(x, n)` | станд. ошибка среднего | `StandardError` |
| `MaxValue(x, n)` / `MinValue(x, n)` | макс/мин за окно | `HighestValue`/`LowestValue` |
| `Lag(x)`, `Lag(x, n)` | значение N баров назад | `PreviousValue(x)`, `PreviousValue(x, n)` |
| `Sum(x, n)` | сумма за окно | `RunningTotal` |
| `CumulativeProduct(x)` | накопительное произведение | |
| `Difference(x)`, `DifferencePercentage(x)`, `PercentageChange(x)`, `Gain(x)`, `Loss(x)` | | |
| `Sigma(x, n)`, `SimpleLinearRegression(x, n)`, `PeriodicalGrowthRate(x, n)`, `PercentRank(x, n)` | | |
| `DistanceFromMA(ma)` | (цена − MA)/MA, аргумент — готовая скользящая | |
| `Unstable(x, nBars)` | обнуляет (NaN) первые nBars баров | |
| `KalmanFilter(x)` | сглаживание Калмана | |
| `SwingPointMarker(swingIndicator)` | аргумент — индикатор свинга (`RecentFractalSwingHigh`, `RecentZigZagSwingLow`, ...) | |

XY-регрессия двух серий (все 3 аргумента — `x, y, n`):
`XYRegressionR`, `XYRegressionRSquared`, `XYRegressionSlope`, `XYRegressionIntercept` (Y), `XYRegressionXIntercept`, `XYRegressionStdError`.

```
// коррляция закрытия с типичной ценой за 20 баров
XYRegressionR(Close, TypicalPrice, 20)
```

### Календарь, время, intraday (все — без аргументов)
`DayOfWeek` (ISO 1=Пн..7=Вс), `DayOfMonth`, `MonthOfYear`, `HourOfDay`, `MinuteOfHour`, `TimeOfDay` (секунд от полуночи), `DaysUntilThirdFriday`; флаги `MondayFlag...SundayFlag`, `JanuaryFlag...DecemberFlag` (1/0); intraday-накопительные `DayOpen`, `DayHigh`, `DayLow`, `DayClose`, `DayVolume`, `DayRange` (в текущей зоне серии; на дневных данных равны самой свече).

```
// торговать только по вторникам–четвергам (Or принимает 2+ аргумента)
(Or TuesdayFlag WednesdayFlag ThursdayFlag)

// и только в первом квартале
(And (Or TuesdayFlag WednesdayFlag ThursdayFlag) (Add JanuaryFlag FebruaryFlag MarchFlag))
```

### Примеры сигналов целиком

```
// пример из ТЗ: сглаженный RSI выше несглаженного
(> (SMA (RSI (AVG High Low) 5) 10) (RSI (AVG High Low) 5))
A>B(MovAvg(RSI(AVG(High, Low), rsiPeriod), smaPeriod), RSI(AVG(High, Low), rsiPeriod))

// то же через словарь параметров {"rsiPeriod":5,"smaPeriod":10,"threshold":30}
(And (> Close (BollingerUpper Close 20)) (< (RSI Close 14) threshold))

// дневной диапазон растёт 3 дня подряд
(And (> DayRange (Lag DayRange 1)) (> Lag(DayRange, 1) Lag(DayRange, 2)))

// импульс: Close минус Close 5 баров назад, нормированный на Close
Divide(Momentum(Close, 5), Lag(Close, 5))

// уровень трейлинг-стопа лонга: максимум 10 баров минус 2 ATR
A-B(MaxValue(High, 10), A*B(ATR(14), 2))
```

---

## 7. Авто-регистрация (рефлексия)

При первом обращении к `ExpressionIndicator` (static-init, один раз) пакет `org.ta4j.core.indicators` рефлексивно сканируется и в словарь добавляются все классы-индикаторы `Indicator<Num>` с каноническими конструкторами:

| Конструктор класса | Функция |
|---|---|
| `(BarSeries)` | имя() |
| `(BarSeries, int)` | имя(n) |
| `(BarSeries, int, int)` | имя(n1, n2) |
| `(Indicator<Num>)` | имя(x) |
| `(Indicator<Num>, int)` | имя(x, n) |
| `(Indicator<Num>, int, int)` | имя(x, n1, n2) |

Параметр `BarSeries` аргументом не считается: серия подставляется из выражения. Конструктор с узким параметром вместо `Indicator<Num>` (например `(RSIIndicator, int)`) даёт ту же запись `имя(x, n)`, но более приоритетную.

Имя = имя класса без суффикса `Indicator`, регистронезависимо. Уже зарегистрированные ручные имена (SMA, RSI, ...) никогда не перезаписываются, зато к ним **дописываются** остальные формы: `SuperTrend()` остаётся и получает `SuperTrend(n, k)`. Классы с нестандартными конструкторами, а также возвращающие не `Num` (булевы свечные паттерны `Doji`, `Hammer` и т.п., `DateTimeIndicator`) — не регистрируются; для них используйте `registerFunction`.

Ваш код: `ExpressionIndicator.autoRegisterFunctions("com.myco.indicators")` — тем же правилом подхватятся ваши классы после добавления в classpath (повторный вызов безопасно дозаполняет словарь).

Нюансы авто-записей:

- **Регистрируются все поддерживаемые конструкторы класса**, а не один: `KRI(14)` и `KRI(Close, 14)` — две формы одной функции. Старые выражения (`ATR(14)`, `SuperTrend()`, `DonchianUpper(20)`) продолжают резолвиться в тот же конструктор, что и раньше.
- **Порядок разрешения:** сначала совпадение по числу аргументов, внутри одного числа — от самой узкой формы к самой общей. Поэтому `StochasticRsi(RSI(Close, 14), 14)` идёт в конструктор `(RSIIndicator, int)`, а `StochasticRsi(Close, 14)` — в `(Indicator<Num>, int)`. Форма, полностью перекрытая уже зарегистрированной, отбрасывается.
- **Позиции `int` требуют числовой константы** (литерал или параметр). Подвыражение-индикатор там отсеивает уже `validate()` — сообщение перечисляет все формы функции.
- **Тип входной серии проверяется на компиляции по конкретному выбору формы.** Узкие типы (`StochasticRsi` → `RSIIndicator`, `ATR(x, n)` → `TRIndicator`, `MVWAP` → `VWAPIndicator`, `TrendLineSupport`/`TrendLineResistance` и `SwingPointMarker` → `RecentSwingIndicator`, `ElliottProjection`/`ElliottInvalidationLevel` → `ElliottScenarioIndicator`) совпадают только если вложенный вызов действительно собирает этот класс; иначе — `ExpressionValidationException` с именем нужного типа и примером (`... the form ATR(x, n) needs a TRIndicator as argument 1 (e.g. TRIndicator(...))`). `ElliottScenarioIndicator` в реестре нет, поэтому эллиоттические функции из выражений недоступны — только через `registerFunction`.

---

## 8. Приложение: полный список функций (268 имён, 319 форм)

Регистр имён в строке не важен (`aroonup`, `AroonUp` и `AROONUP` — одно имя); ниже имена приведены так, как их зарегистрировал реестр — авто-записи всегда верхним регистром. Роли аргументов: `x` — числовая серия, `n`/`s`/`l` — целый период ≥ 1 (литерал или параметр), `k` — вещественное число, `a` — серия или число.

У одного имени может быть несколько форм — это перегрузки, собранные со всех поддерживаемых конструкторов класса (например `ATR(n)` и `ATR(x, n)`). Разрешение вызова идёт по числу аргументов, а внутри одного числа — от самой узкой формы к самой общей. Машиночитаемые списки: `ExpressionIndicator.getFunctionSignatures()` в рантайме и golden-файл `ta4j-core/src/test/resources/expression-function-signatures.txt` в репозитории (обновляется `mvn -pl ta4j-core test -Dtest=ExpressionFunctionSignatureTest -Dexpression.signatures.update=true`).

### Varargs (минимум 2 аргумента) — 7 форм

`(a, a...)` — 2 и более аргумента, каждый — серия или число (7):
`Add And Avg Max Min Multiply Or`
`Add And Avg Max Min Multiply Or`

### Без аргументов — 81 форма

`()` — аргументов нет — индикатор берёт OHLCV из серии (81):
`ACCELERATIONDECELERATION ACCUMULATIONDISTRIBUTION Amount APRILFLAG AUGUSTFLAG AWESOMEOSCILLATOR CHAIKINOSCILLATOR CHANDELIEREXITLONG CHANDELIEREXITSHORT Close CLOSELOCATIONVALUE CLOSEPRICE CLOSEPRICEDIFFERENCE CLOSEPRICERATIO DAYCLOSE DAYHIGH DAYLOW DAYOFMONTH DAYOFWEEK DAYOPEN DAYRANGE DAYSUNTILTHIRDFRIDAY DAYVOLUME DECEMBERFLAG FEBRUARYFLAG FRIDAYFLAG High HIGHPRICE HOUROFDAY ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN III JANUARYFLAG JULYFLAG JUNEFLAG Low LOWERSHADOW LOWPRICE MACDV MARCHFLAG MAYFLAG MedianPrice MINUSDM MINUTEOFHOUR MONDAYFLAG MONTHOFYEAR NOVEMBERFLAG NVI OBV OCTOBERFLAG ONBALANCEVOLUME Open OPENPRICE PARABOLICSAR PLUSDM PVI PVO REALBODY RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RECENTZIGZAGSWINGHIGH RECENTZIGZAGSWINGLOW SATURDAYFLAG SEPTEMBERFLAG SUNDAYFLAG SuperTrend SUPERTRENDLOWERBAND SUPERTRENDUPPERBAND THURSDAYFLAG TIMEOFDAY TR TRENDLINERESISTANCE TRENDLINESUPPORT TUESDAYFLAG TypicalPrice UPPERSHADOW Volume WEDNESDAYFLAG`
`ACCELERATIONDECELERATION ACCUMULATIONDISTRIBUTION Amount APRILFLAG AUGUSTFLAG AWESOMEOSCILLATOR CHAIKINOSCILLATOR CHANDELIEREXITLONG CHANDELIEREXITSHORT Close CLOSELOCATIONVALUE CLOSEPRICE CLOSEPRICEDIFFERENCE CLOSEPRICERATIO DAYCLOSE DAYHIGH DAYLOW DAYOFMONTH DAYOFWEEK DAYOPEN DAYRANGE DAYSUNTILTHIRDFRIDAY DAYVOLUME DECEMBERFLAG FEBRUARYFLAG FRIDAYFLAG High HIGHPRICE HOUROFDAY ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN III JANUARYFLAG JULYFLAG JUNEFLAG Low LOWERSHADOW LOWPRICE MACDV MARCHFLAG MAYFLAG MedianPrice MINUSDM MINUTEOFHOUR MONDAYFLAG MONTHOFYEAR NOVEMBERFLAG NVI OBV OCTOBERFLAG ONBALANCEVOLUME Open OPENPRICE PARABOLICSAR PLUSDM PVI PVO REALBODY RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RECENTZIGZAGSWINGHIGH RECENTZIGZAGSWINGLOW SATURDAYFLAG SEPTEMBERFLAG SUNDAYFLAG SuperTrend SUPERTRENDLOWERBAND SUPERTRENDUPPERBAND THURSDAYFLAG TIMEOFDAY TR TRENDLINERESISTANCE TRENDLINESUPPORT TUESDAYFLAG TypicalPrice UPPERSHADOW Volume WEDNESDAYFLAG`

### Один аргумент — 94 формы

`(n)` — один аргумент — целый период (серия берётся из баров) (42):
`ADX AROONDOWN AROONOSCILLATOR AROONUP ATR CCI CHAIKINMONEYFLOW DONCHIANCHANNELLOWER DONCHIANCHANNELMIDDLE DONCHIANCHANNELUPPER DonchianLower DonchianMiddle DonchianUpper DPO DX ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKULINE ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN INTRADAYMOMENTUMINDEX KELTNERCHANNELMIDDLE KRI MFI MINUSDI MONEYFLOWINDEX PLUSDI PVO RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RELATIVEVOLUMESTANDARDDEVIATION ROCV RWIHIGH RWILOW SQUEEZEPRO STOCHASTICOSCILLATORK STOCHASTICRSI TIMESEGMENTEDVOLUME TRENDLINERESISTANCE TRENDLINESUPPORT VWAP WILLIAMSR`
`ADX AROONDOWN AROONOSCILLATOR AROONUP ATR CCI CHAIKINMONEYFLOW DONCHIANCHANNELLOWER DONCHIANCHANNELMIDDLE DONCHIANCHANNELUPPER DonchianLower DonchianMiddle DonchianUpper DPO DX ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKULINE ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN INTRADAYMOMENTUMINDEX KELTNERCHANNELMIDDLE KRI MFI MINUSDI MONEYFLOWINDEX PLUSDI PVO RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RELATIVEVOLUMESTANDARDDEVIATION ROCV RWIHIGH RWILOW SQUEEZEPRO STOCHASTICOSCILLATORK STOCHASTICRSI TIMESEGMENTEDVOLUME TRENDLINERESISTANCE TRENDLINESUPPORT VWAP WILLIAMSR`

`(x)` — один аргумент — входная серия (52):
`Abs ACCELERATIONDECELERATION ACos ACosD ASin ASinD ATan ATanD AWESOMEOSCILLATOR BOLLINGERBANDSMIDDLE CONNORSRSI COPPOCKCURVE Cos CosD Cosh CoshD CUMULATIVEPRODUCT DIFFERENCE DIFFERENCEPERCENTAGE DISTANCEFROMMA ELLIOTTINVALIDATIONLEVEL ELLIOTTPROJECTION Exp GAIN KALMANFILTER KAMA KST Lag Ln Log LOSS MACD MACDV Neg Not PERCENTAGECHANGE PPO PREVIOUSVALUE SCHAFFTRENDCYCLE Sin SinD Sinh SinhD Sqrt STOCHASTICOSCILLATORD STREAK SWINGPOINTMARKER Tan TanD Tanh TanhD TRUESTRENGTHINDEX`
`Abs ACos ACosD ASin ASinD ATan ATanD AWESOMEOSCILLATOR BOLLINGERBANDSMIDDLE CONNORSRSI COPPOCKCURVE Cos CosD Cosh CoshD CUMULATIVEPRODUCT DIFFERENCE DIFFERENCEPERCENTAGE DISTANCEFROMMA ELLIOTTINVALIDATIONLEVEL ELLIOTTPROJECTION Exp GAIN KALMANFILTER KAMA KST Lag Ln Log LOSS MACD MACDV Neg Not PERCENTAGECHANGE PPO PREVIOUSVALUE SCHAFFTRENDCYCLE Sin SinD Sinh SinhD Sqrt STOCHASTICOSCILLATORD STREAK SWINGPOINTMARKER Tan TanD Tanh TanhD TRUESTRENGTHINDEX`

### Два аргумента — 113 форм

`(n, k)` — период + вещественный множитель (1):
`SuperTrend`
`SuperTrend`

`(n, n)` — два целых периода (серия берётся из баров) (11):
`ACCELERATIONDECELERATION ADX CHAIKINOSCILLATOR CHOP ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB MACDV MASSINDEX PVO TRENDLINERESISTANCE TRENDLINESUPPORT`
`ACCELERATIONDECELERATION ADX CHAIKINOSCILLATOR CHOP ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB MACDV MASSINDEX PVO TRENDLINERESISTANCE TRENDLINESUPPORT`

`(x, n)` — серия + период (69):
`AROONDOWN AROONUP ATMA ATR BollingerBandWidth BollingerLower BollingerUpper CCI CMO DEMA DOUBLEEMA DPO EMA ExpAvg Fisher HIGHESTVALUE HMA KAMA KELTNERCHANNELMIDDLE KRI Lag LinWgtAvg LOWESTVALUE LSMA LWMA MACDSignal MaxValue MCGINLEYMA MeanDev MEANDEVIATION MinValue MMA Momentum MovAvg MVWAP PERCENTRANK PERIODICALGROWTHRATE Pow PREVIOUSVALUE ROC RSI RUNNINGTOTAL RWIHIGH RWILOW SIGMA SIMPLELINEARREGRESSION SMA SMMA SQUEEZEPRO STANDARDDEVIATION STANDARDERROR StdDev StdErr STOCHASTIC STOCHASTICOSCILLATORK STOCHASTICRSI Sum TEMA TMA TRIPLEEMA UlcerIndex UNSTABLE Variance VolWgtAvg VWMA WILDERSMA WILLIAMSR WMA ZLEMA`
`AROONDOWN AROONUP ATMA ATR BollingerBandWidth BollingerLower BollingerUpper CMO DEMA DOUBLEEMA DPO EMA ExpAvg Fisher HIGHESTVALUE HMA KAMA KELTNERCHANNELMIDDLE KRI Lag LinWgtAvg LOWESTVALUE LSMA LWMA MACDSignal MaxValue MCGINLEYMA MeanDev MEANDEVIATION MinValue MMA Momentum MovAvg MVWAP PERCENTRANK PERIODICALGROWTHRATE Pow PREVIOUSVALUE ROC RSI RUNNINGTOTAL SIGMA SIMPLELINEARREGRESSION SMA SMMA STANDARDDEVIATION STANDARDERROR StdDev StdErr STOCHASTIC STOCHASTICRSI Sum TEMA TMA TRIPLEEMA UlcerIndex UNSTABLE Variance VolWgtAvg VWMA WILDERSMA WMA ZLEMA`

`(x, x)` — две серии (операторы и биномиальные функции) (32):
`!= < <= = > >= A!=B A%B A*B A+B A-B A/B A<=B A<>B A<B A=B A>=B A>B Divide Equal Greater GreaterOrEqual GreaterThan Less LessOrEqual LessThan Modulo Nand Nor NotEqual Subtract Xor`
`!= < <= = > >= A!=B A%B A*B A+B A-B A/B A<=B A<>B A<B A=B A>=B A>B Divide Equal Greater GreaterOrEqual GreaterThan Less LessOrEqual LessThan Modulo Nand Nor NotEqual Subtract Xor`

### Три аргумента — 23 формы

`(x, n, k)` — серия + период + вещественный множитель (3):
`BollingerBandWidth BollingerLower BollingerUpper`
`BollingerBandWidth BollingerLower BollingerUpper`

`(x, n, n)` — серия + два периода (14):
`ACCELERATIONDECELERATION AWESOMEOSCILLATOR DMA EDMA KAMA MACD MACDV PPO RAVI SGMA TRENDLINERESISTANCE TRENDLINESUPPORT TRUESTRENGTHINDEX VIDYA`
`AWESOMEOSCILLATOR DMA EDMA KAMA MACD MACDV PPO RAVI SGMA TRENDLINERESISTANCE TRENDLINESUPPORT TRUESTRENGTHINDEX VIDYA`

`(x, x, n)` — две серии + период (6):
`XYRegressionIntercept XYRegressionR XYRegressionRSquared XYRegressionSlope XYRegressionStdError XYRegressionXIntercept`
`XYRegressionIntercept XYRegressionR XYRegressionRSquared XYRegressionSlope XYRegressionStdError XYRegressionXIntercept`

### Четыре аргумента — 1 форма

`(x, n, n, n)` — серия + три периода (1):
`MACDSignal`
`MACDSignal`

Формы, которым нужен конкретный индикатор (другой аргумент — ошибка компиляции с именем нужного типа):

| Форма | Требуемый аргумент |
|---|---|
| `ATR(x, n)` | `TR()` — только `TRIndicator` |
| `MVWAP(x, n)` | `VWAP(n)` — только `VWAPIndicator` |
| `DistanceFromMA(x)` | готовая скользящая (`SMA`/`EMA`/`WMA`/...), конструктор проверяет список классов |
| `SwingPointMarker(x)` | swing-индикатор (`RecentFractalSwingHigh`, `RecentZigZagSwingLow`, ...) |
| `TrendLineResistance(x, n, n)`, `TrendLineSupport(x, n, n)` | swing-индикатор в позиции `x` |
| `StochasticOscillatorD(x)` | K-стохастик; любая другая серия трактуется как осциллятор K |
| `StochasticRsi(x, n)` | `RSI`; для любой другой серии RSI строится по ней самой |
| `SGMA(x, n, n)` | нечётный `n` и второй период < `n` (иначе конструктор бросает `IllegalArgumentException`) |
| `ElliottProjection(x)`, `ElliottInvalidationLevel(x)` | `ElliottScenarioIndicator`, которого в реестре нет — только через `registerFunction` |

Известные расхождения реестра с каноном «входной ряд — первый параметр» и план закрытия пробелов по
индикаторам — в `docs/proposed/expression-indicator-series-parameter-inventory.md`.
