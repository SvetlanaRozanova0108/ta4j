# Индикаторы-выражения (`ExpressionIndicator`) — инструкция

Документ описывает, как писать строки-выражения для `org.ta4j.core.indicators.expression.ExpressionIndicator`: синтаксис, как разрешаются имена и параметры, какие функции доступны и какие аргументы каждая требует.

Списки функций и форм в разделе 8 сверены с фактическим реестром движка (`ExpressionIndicator.getFunctionNames()` и
`ExpressionIndicator.getFunctionSignatures()`): **307 имён, 429 форм**.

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

Большинство из них принимает и явные входные серии — тот же индекс, применённый к другим рядам:
`TR(high, low, close)`, `TypicalPrice(high, low, close)`, `MedianPrice(high, low)`, `CloseLocationValue(high, low, close)`,
`PlusDM(high, low)`, `MinusDM(high, low)`.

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

## 5. Сравнения и логика (результат 1 / 0 / −1)

| Оператор | Синонимы | Арность |
|---|---|---|
| `>` | `Greater`, `GreaterThan`, `A>B` | 2 |
| `>=` | `GreaterOrEqual`, `A>=B` | 2 |
| `<` | `Less`, `LessThan`, `A<B` | 2 |
| `<=` | `LessOrEqual`, `A<=B` | 2 |
| `=` | `Equal`, `A=B` | 2 (точное равенство double) |
| `!=` | `NotEqual`, `A!=B`, `A<>B` | 2 |
| `And` | | 2+ (сворачивает по Клини: 0 побеждает −1) |
| `Or` | | 2+ (сворачивает по Клини: 1 побеждает −1) |
| `Not` | | 1 |
| `Xor`, `Nand`, `Nor` | | 2 |
| `Mask` | | 1 — классическая маска 1/0 |
| `CrossesAbove(x, y)`, `CrossesBelow(x, y)` | | 2 — 1 в баре пересечения |

Три состояния: **1 — истина, 0 — ложь, −1 — «неизвестно»**. Операнд читается так: `NaN` и `−1` — неизвестно, `0` — ложь, любое другое число — истина (как и раньше). Неизвестно возникает, когда значение ещё нельзя вычислить: операнд `NaN` (индикатор на прогреве, либо он обёрнут в `Unstable(x, n)`), или булев индикатор ещё не прогрет. Именно поэтому у `−1` отдельное значение: «паттерна нет» (`0`) и «паттерн на этом баре не судится» (`−1`) — разные сигналы.

Логика трёхзначная (логика Клини): неизвестное участвует в решении, только когда известных значений уже не хватает.

| Операнды | `And` | `Or` |
|---|---|---|
| истина и истина | 1 | 1 |
| истина и ложь | 0 | 1 |
| истина и неизвестно | −1 | 1 |
| ложь и неизвестно | 0 | −1 |
| неизвестно и неизвестно | −1 | −1 |

`Not` меняет 1 и 0 местами, а −1 оставляет −1; `Nand` и `Nor` — это `Not` от `And` и `Or`.

В арифметике `−1` — обычное число, поэтому `condition * position` на прогреве даст −position. Для маски используйте `Mask(cond)`: 1 только при истине, иначе 0, то есть классическое поведение «неизвестно = ложь».

Скобочная форма `>`/`>=`/`<`/`<=`/`=`/`!=` работает и как функция (`>(Close, 1)`), и в lisp-нотации (`(> Close 1)`), но только со скобками вокруг вызова. Стандарт для правил — форма `A<op>B(...)`: она односложна и не ломается при смешении нотаций.

Пересечение уровня (crossover) встроено: `CrossesAbove(x, y)` даёт 1 на баре, когда `x` пересёк `y` снизу вверх, `CrossesBelow` — сверху вниз. Это `CrossIndicator` ta4j: пересечением считается переход через строгое неравенство, прогоны равенства пропускаются. Вручную то же самое собирается через `Lag`:

```
CrossesAbove(EMA(Close, 12), EMA(Close, 26))
// то же вручную (без пропуска равных значений)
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
| `JMA(x, n)`, `JMA(x, n, phase, power)` | адаптивная скользящая Джуршилова; по умолчанию phase = 50, power = 2 |
| `KiJunV2(high, low, n)` | Киун-сен v2: среднее минимума Low и максимума High за окно (обе серии — свои) |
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
| `MACDHist(x)`, `MACDHist(x, signal)`, `MACDHist(x, signal, short, long)` | гистограмма MACD: `Subtract(MACD(x[...]), MACDSignal(x, signal[...]))`, сигнал по умолчанию 9 |
| `NetMomentum(x, n, pivot)`, `NetMomentum(x, n, pivot, decay)` | чистый моментум: сумма знаковых отклонений от уровня `pivot` (для RSI — 50); `decay` ∈ (0, 1], в трёхаргументной форме равен 1 (без затухания) |
| `PPO(x)`, `PPO(x, short, long)` | %MACD; арность 2 не зарегистрирована |
| `BollingerUpper(x, n[, k])`, `BollingerLower(x, n[, k])`, `BollingerBandWidth(x, n[, k])`, `BollingerPercentB(x, n[, k])`, `BollingerMiddle(x, n)` | k — множитель σ, по умолчанию 2; %B показывает, где внутри полос находится `x`; `BollingerMiddle(x, n)` = `BollingerBandsMiddle(SMA(x, n))` |
| `BollingerBandsMiddle(x)` | средняя полоса (SMA) от входной серии |
| `DonchianUpper(n)`, `DonchianUpper(x, n)`, `DonchianLower(n)`, `DonchianLower(x, n)`, `DonchianMiddle(n)`, `DonchianMiddle(lower, upper)` | верх/низ окна по High или Low; у `DonchianMiddle` две серии — нижняя и верхняя граница; авто-двойники `DonchianChannelUpper(x, n)`, `DonchianChannelLower(x, n)`, `DonchianChannelMiddle(x, x)` |
| `SuperTrend()`, `SuperTrend(n, multiplier)` | арность 1 не зарегистрирована; `SuperTrendUpperBand()`, `SuperTrendLowerBand()` |
| `KeltnerChannelMiddle(n)`, `KeltnerChannelMiddle(x, n)` | без `x` — по Close |
| `KeltnerUpper(x, n, k)`, `KeltnerUpper(x, n, atrN, k)`, `KeltnerLower(x, n, k)`, `KeltnerLower(x, n, atrN, k)` | полосы канала Кельтнера вокруг `EMA(x, n)`; `k` — множитель ATR, `atrN` — отдельный период ATR (по умолчанию равен `n`) |
| `ADX(n)`, `ADX(n1, n2)`, `ADX(+DI, -DI, n)` | второй вариант — отдельные периоды DI и ADX; третья форма принимает готовые ряды +DI и -DI. Узкой формы `ADX(x, n)` нет: из ряда DX используйте `MMA(DX(...), n)` |
| `DX(n)`, `DX(+DI, -DI)`, `PlusDI(n)`, `PlusDI(atr, +DM, n)`, `MinusDI(n)`, `MinusDI(atr, -DM, n)`, `PlusDM([high, low])`, `MinusDM([high, low])` | `DX` — два направления, `DI` — сглаженный ATR и соответствующий DM, `DM` — пара High/Low |
| `CCI(n)`, `CCI(x, n)` | без `x` — по типичной цене |
| `WilliamsR(n)`, `WilliamsR(x, n)` | `x` — цена против High/Low серии |
| `RWIHigh(n)`, `RWIHigh(x, n)`, `RWILow(n)`, `RWILow(x, n)` | `x` заменяет High/Low текущего бара, экстремум окна — из баров |
| `ATR(n)`, `ATR(TR(), n)`, `ATR(high, low, close, n)` | форма `(x, n)` принимает только `TRIndicator`; тройка цен строит TR сама |
| `AroonUp(n)`, `AroonUp(x, n)`, `AroonDown(n)`, `AroonDown(x, n)`, `AroonOscillator(n)`, `AroonOscillator(up, down)` | без `x` — по High/Low; осциллятор принимает готовые ряды AroonUp и AroonDown |
| `TrueStrengthIndex(x)`, `TrueStrengthIndex(x, short, long)`, `ConnorsRsi(x)`, `KST(x)`, `SchaffTrendCycle(x)`, `CoppockCurve(x)`, `Streak(x)` | |
| `MacdV()`, `MacdV(x)`, `MacdV(n1, n2)`, `MacdV(x, n1, n2)` | MACD по объёму |
| `SqueezePro(n)`, `SqueezePro(x, n)`, `Chop(n, scaleTo)`, `Chop(tr, hh, ll, n, scaleTo)`, `IntraDayMomentumIndex(n)`, `IntraDayMomentumIndex(open, close, n)`, `KRI(n)`, `KRI(x, n)`, `MassIndex(n1, n2)`, `MassIndex(high, low, n1, n2)`, `RAVI(x, n1, n2)` | `SqueezePro(x, n)` — моментум и полосы Боллинджера по другой серии, ширина канала Кельтнера — по TR и High/Low баров; `Chop(tr, hh, ll, n, scaleTo)` — сумма TR и границы окна, обычно `ATR(x, 1)`, `MaxValue(High, n)`, `MinValue(Low, n)`; `IntraDayMomentumIndex(open, close, n)` — тело свечи считается как `close - open` |
| `IchimokuLine([n])`, `IchimokuLine(high, low, n)`, `IchimokuTenkanSen([n])`, `IchimokuTenkanSen(high, low, n)`, `IchimokuKijunSen([n])`, `IchimokuKijunSen(high, low, n)`, `IchimokuSenkouSpanA([n1, n2])`, `IchimokuSenkouSpanA(conversion, base, offset)`, `IchimokuSenkouSpanB([n[, offset]])`, `IchimokuSenkouSpanB(high, low, n, offset)`, `IchimokuChikouSpan([n])`, `IchimokuChikouSpan(x, n)` | периоды по умолчанию — 9/26/52 |
| `ParabolicSar()`, `ChandelierExitLong()`, `ChandelierExitLong(hh, atr, k)`, `ChandelierExitShort()`, `ChandelierExitShort(ll, atr, k)`, `AwesomeOscillator()`, `AwesomeOscillator(x)`, `AwesomeOscillator(x, n1, n2)`, `TrendLineSupport([n][, n])`, `TrendLineResistance([n][, n])`, `RecentFractalSwingHigh([n])`, `RecentFractalSwingLow([n])`, `RecentZigZagSwingHigh()`, `RecentZigZagSwingLow()` | без аргументов — дефолты классов; `ChandelierExitLong(hh, atr, k)` ждёт готовый максимум High за окно (`MaxValue(High, n)`) и ATR, `ChandelierExitShort(ll, atr, k)` — минимум Low и ATR |
| `AccelerationDeceleration()`, `AccelerationDeceleration(x)`, `AccelerationDeceleration(n1, n2)`, `AccelerationDeceleration(x, n1, n2)` | без `x` — по MedianPrice |

### Объёмные / поток денег
`OBV([close, volume])` (он же `OnBalanceVolume`), `MFI([price, volume,] n)` (он же `MoneyFlowIndex`),
`NVI([price, volume])`, `PVI([price, volume])`, `PVO([n][, n])`, `PVO(x)`, `PVO(x, short, long)`,
`VWAP([price, volume,] n)`, `AccumulationDistribution([clv, volume])`, `ChaikinMoneyFlow([clv, volume,] n)`,
`ChaikinOscillator([x,] n1, n2)`, `TimeSegmentedVolume([close, volume,] n)`, `ROCV([volume,] n)`,
`RelativeVolumeStandardDeviation([volume,] n)`, `III([high, low, close, volume])`,
`MVWAP(VWAP(n), n)` (первый аргумент — именно `VWAPIndicator`).

Явный вход — обычный аргумент `x`: `VWAP(TypicalPrice, Volume, 14)`, `MFI(TypicalPrice, Volume, 14)`,
`AccumulationDistribution(CloseLocationValue, Volume)`, `III(High, Low, Close, Volume)`. Без него ряд берётся
из баров серии (цена — типичная или закрытия, объём — объём бара), то есть короткие формы не меняются.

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

Меры связи двух серий (тоже `x, y, n`): `Covariance(x, y, n)`, `Correlation(x, y, n)` (он же
`CorrelationCoefficient`), `PearsonCorrelation(x, y, n)`.

```
// коррляция закрытия с типичной ценой за 20 баров
XYRegressionR(Close, TypicalPrice, 20)
```

### Сигналы: свечи, тренды, Renko, пересечения (1 / 0 / −1)

Это булевы индикаторы ta4j, переведённые в число (`BoolAsNumberIndicator`): 1 — сигнал есть, 0 — сигнала нет, −1 — бар ещё не судится (паттерн не прогрет). Аргументы повторяют конструкторы ta4j; формы без аргументов берут значения по умолчанию. Свечные паттерны читают бары серии напрямую, поэтому формы с явным входом (`x`) у них нет.

| Функция | Параметры |
|---|---|
| `BullishEngulfing()`, `BearishEngulfing()`, `BullishHarami()`, `BearishHarami()`, `ThreeInsideUp()`, `ThreeInsideDown()` | только форма по умолчанию |
| `BullishMarubozu([n, body, upperShadow, lowerShadow])`, `BearishMarubozu(...)` | тело против среднего за `n` (5) и максимальные доли теней (0.05) |
| `Doji(n, k)` | тело меньше среднего тела за `n` баров, умноженного на `k` |
| `Hammer([body, upperWick])`, `HangingMan(...)` — по умолчанию 2 и 1; `InvertedHammer(...)`, `ShootingStar(...)` — 1 и 2 | отношения тела к нижней и верхней тени |
| `BullishKicker([k])`, `BearishKicker([k])`, `DarkCloud([k])`, `Piercing([k])` | `k` — порог крупного тела, по умолчанию 0.03 |
| `MorningStar([small, big])`, `EveningStar([small, big])` | пороги малого (0.015) и крупного (0.03) тела |
| `ThreeWhiteSoldiers(n, k)`, `ThreeBlackCrows(n, k)` | среднее тени за `n` баров и множитель `k` |
| `UpTrend([n[, strength]])`, `DownTrend(...)` | сила тренда по ADX за `n` (5) с порогом `strength` (25) |
| `RenkoUp(price, size[, bricks])`, `RenkoDown(...)`, `RenkoX(...)` | кирпичи по `size`; сигнал, если `bricks` кирпичей подряд (1, у `RenkoX` — 3) |
| `CrossesAbove(x, y)`, `CrossesBelow(x, y)` | 1 в баре, когда `x` пересёк `y` снизу вверх / сверху вниз |

```
// входить, только если бычье поглощение подтверждено восходящим трендом
And(BullishEngulfing(), UpTrend())

// то же с явными порогами: ADX за 10 баров сильнее 30
And(BullishEngulfing(), UpTrend(10, 30))

// выход: закрытие пересело Tenkan-sen сверху вниз
CrossesBelow(Close, IchimokuTenkanSen(9))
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

Классы-индикаторы `Indicator<Boolean>` (свечные паттерны, тренды, Renko) сканируются теми же правилами: их результат кодируется числом 1 / 0 / −1 (`BoolAsNumberIndicator`), поэтому `BullishEngulfing()` или `UpTrend(10)` — полноценные операнды арифметики и логики.

Параметр `BarSeries` аргументом не считается: серия подставляется из выражения. Конструктор с узким параметром вместо `Indicator<Num>` (например `(RSIIndicator, int)`) даёт ту же запись `имя(x, n)`, но более приоритетную.

Имя = имя класса без суффикса `Indicator`, регистронезависимо. Уже зарегистрированные ручные имена (SMA, RSI, ...) никогда не перезаписываются, зато к ним **дописываются** остальные формы: `SuperTrend()` остаётся и получает `SuperTrend(n, k)`. Не регистрируются: конструкторы с параметром-индикатором, чей тип не `Num` и не `Boolean` (`Indicator<ElliottScenario>`), классы с нестандартными конструкторами и классы, сигнал которых не `Num` и не `Boolean` (`DateTimeIndicator`). Выражение, которое так и не получило имени, собирается вручную через `registerFunction`.

Ваш код: `ExpressionIndicator.autoRegisterFunctions("com.myco.indicators")` — тем же правилом подхватятся ваши классы после добавления в classpath (повторный вызов безопасно дозаполняет словарь).

Нюансы авто-записей:

- **Регистрируются все поддерживаемые конструкторы класса**, а не один: `KRI(14)` и `KRI(Close, 14)` — две формы одной функции. Старые выражения (`ATR(14)`, `SuperTrend()`, `DonchianUpper(20)`) продолжают резолвиться в тот же конструктор, что и раньше.
- **Порядок разрешения:** сначала совпадение по числу аргументов, внутри одного числа — от самой узкой формы к самой общей. Поэтому `StochasticRsi(RSI(Close, 14), 14)` идёт в конструктор `(RSIIndicator, int)`, а `StochasticRsi(Close, 14)` — в `(Indicator<Num>, int)`. Форма, полностью перекрытая уже зарегистрированной, отбрасывается.
- **Позиции `int` требуют числовой константы** (литерал или параметр). Подвыражение-индикатор там отсеивает уже `validate()` — сообщение перечисляет все формы функции.
- **Тип входной серии проверяется на компиляции по конкретному выбору формы.** Узкие типы (`StochasticRsi` → `RSIIndicator`, `ATR(x, n)` → `TRIndicator`, `MVWAP` → `VWAPIndicator`, `TrendLineSupport`/`TrendLineResistance` и `SwingPointMarker` → `RecentSwingIndicator`) совпадают только если вложенный вызов действительно собирает этот класс; иначе — `ExpressionValidationException` с именем нужного типа и примером (`... the form ATR(x, n) needs a TRIndicator as argument 1 (e.g. TRIndicator(...))`). Эллиоттические индикаторы (аргумент `ElliottScenarioIndicator`, `ElliottPhaseIndicator`) в реестр не попадают вовсе, поэтому из выражений недоступны — только через `registerFunction`.

---

## 8. Приложение: полный список функций (307 имён, 429 форм)

Регистр имён в строке не важен (`aroonup`, `AroonUp` и `AROONUP` — одно имя); ниже имена приведены так, как их зарегистрировал реестр — авто-записи всегда верхним регистром. Роли аргументов: `x` — числовая серия, `n`/`s`/`l` — целый период ≥ 1 (литерал или параметр), `k` — вещественное число, `a` — серия или число.

У одного имени может быть несколько форм — это перегрузки, собранные со всех поддерживаемых конструкторов класса (например `ATR(n)` и `ATR(x, n)`). Разрешение вызова идёт по числу аргументов, а внутри одного числа — от самой узкой формы к самой общей. Машиночитаемые списки: `ExpressionIndicator.getFunctionSignatures()` в рантайме и golden-файл `ta4j-core/src/test/resources/expression-function-signatures.txt` в репозитории (обновляется `mvn -pl ta4j-core test -Dtest=ExpressionFunctionSignatureTest -Dexpression.signatures.update=true`).

### Varargs (минимум 2 аргумента) — 7 форм

`(a, a...)` — 2 и более аргумента, каждый — серия или число (7):
`Add And Avg Max Min Multiply Or`

### Без аргументов — 101 форма

`()` — аргументов нет — индикатор берёт OHLCV из серии (101):
`ACCELERATIONDECELERATION ACCUMULATIONDISTRIBUTION APRILFLAG AUGUSTFLAG AWESOMEOSCILLATOR Amount BEARISHENGULFING BEARISHHARAMI BEARISHKICKER BEARISHMARUBOZU BULLISHENGULFING BULLISHHARAMI BULLISHKICKER BULLISHMARUBOZU CHAIKINOSCILLATOR CHANDELIEREXITLONG CHANDELIEREXITSHORT CLOSELOCATIONVALUE CLOSEPRICE CLOSEPRICEDIFFERENCE CLOSEPRICERATIO Close DARKCLOUD DAYCLOSE DAYHIGH DAYLOW DAYOFMONTH DAYOFWEEK DAYOPEN DAYRANGE DAYSUNTILTHIRDFRIDAY DAYVOLUME DECEMBERFLAG DOWNTREND EVENINGSTAR FEBRUARYFLAG FRIDAYFLAG HAMMER HANGINGMAN HIGHPRICE HOUROFDAY High ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN III INVERTEDHAMMER JANUARYFLAG JULYFLAG JUNEFLAG LOWERSHADOW LOWPRICE Low MACDV MARCHFLAG MAYFLAG MINUSDM MINUTEOFHOUR MONDAYFLAG MONTHOFYEAR MORNINGSTAR MedianPrice NOVEMBERFLAG NVI OBV OCTOBERFLAG ONBALANCEVOLUME OPENPRICE Open PARABOLICSAR PIERCING PLUSDM PVI PVO REALBODY RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RECENTZIGZAGSWINGHIGH RECENTZIGZAGSWINGLOW SATURDAYFLAG SEPTEMBERFLAG SHOOTINGSTAR SUNDAYFLAG SUPERTRENDLOWERBAND SUPERTRENDUPPERBAND SuperTrend THREEINSIDEDOWN THREEINSIDEUP THURSDAYFLAG TIMEOFDAY TR TRENDLINERESISTANCE TRENDLINESUPPORT TUESDAYFLAG TypicalPrice UPPERSHADOW UPTREND Volume WEDNESDAYFLAG`

### Один аргумент — 101 форма

`(k)` — один вещественный порог (4):
`BEARISHKICKER BULLISHKICKER DARKCLOUD PIERCING`

`(n)` — один аргумент — целый период (серия берётся из баров) (44):
`ADX AROONDOWN AROONOSCILLATOR AROONUP ATR CCI CHAIKINMONEYFLOW DONCHIANCHANNELLOWER DONCHIANCHANNELMIDDLE DONCHIANCHANNELUPPER DOWNTREND DPO DX DonchianLower DonchianMiddle DonchianUpper ICHIMOKUCHIKOUSPAN ICHIMOKUKIJUNSEN ICHIMOKULINE ICHIMOKUSENKOUSPANB ICHIMOKUTENKANSEN INTRADAYMOMENTUMINDEX KELTNERCHANNELMIDDLE KRI MFI MINUSDI MONEYFLOWINDEX PLUSDI PVO RECENTFRACTALSWINGHIGH RECENTFRACTALSWINGLOW RELATIVEVOLUMESTANDARDDEVIATION ROCV RWIHIGH RWILOW SQUEEZEPRO STOCHASTICOSCILLATORK STOCHASTICRSI TIMESEGMENTEDVOLUME TRENDLINERESISTANCE TRENDLINESUPPORT UPTREND VWAP WILLIAMSR`

`(x)` — один аргумент — входная серия (53):
`ACCELERATIONDECELERATION ACos ACosD ASin ASinD ATan ATanD AWESOMEOSCILLATOR Abs BOLLINGERBANDSMIDDLE CONNORSRSI COPPOCKCURVE CUMULATIVEPRODUCT Cos CosD Cosh CoshD DIFFERENCE DIFFERENCEPERCENTAGE DISTANCEFROMMA Exp GAIN KALMANFILTER KAMA KST LOSS Lag Ln Log MACD MACDHist MACDV Mask Neg Not PERCENTAGECHANGE PPO PREVIOUSVALUE PVO SCHAFFTRENDCYCLE STOCHASTICOSCILLATORD STREAK SWINGPOINTMARKER Sin SinD Sinh SinhD Sqrt TRUESTRENGTHINDEX Tan TanD Tanh TanhD`

### Два аргумента — 153 формы

`(k, k)` — два вещественных порога (6):
`EVENINGSTAR HAMMER HANGINGMAN INVERTEDHAMMER MORNINGSTAR SHOOTINGSTAR`

`(n, k)` — период + вещественный множитель (6):
`DOWNTREND Doji SuperTrend ThreeBlackCrows ThreeWhiteSoldiers UPTREND`

`(n, n)` — два целых периода (серия берётся из баров) (11):
`ACCELERATIONDECELERATION ADX CHAIKINOSCILLATOR CHOP ICHIMOKUSENKOUSPANA ICHIMOKUSENKOUSPANB MACDV MASSINDEX PVO TRENDLINERESISTANCE TRENDLINESUPPORT`

`(x, k)` — серия + вещественный размер (кирпич Renko) (3):
`RenkoDown RenkoUp RenkoX`

`(x, n)` — серия + период (81):
`AROONDOWN AROONUP ATMA ATR BollingerBandWidth BollingerLower BollingerMiddle BollingerPercentB BollingerUpper CCI CMO DEMA DONCHIANCHANNELLOWER DONCHIANCHANNELUPPER DOUBLEEMA DPO DonchianLower DonchianUpper EMA ExpAvg Fisher HIGHESTVALUE HMA ICHIMOKUCHIKOUSPAN ICHIMOKUSENKOUSPANB JMA KAMA KELTNERCHANNELMIDDLE KRI LOWESTVALUE LSMA LWMA Lag LinWgtAvg MACDHist MACDSignal MCGINLEYMA MEANDEVIATION MMA MVWAP MaxValue MeanDev MinValue Momentum MovAvg PERCENTRANK PERIODICALGROWTHRATE PREVIOUSVALUE Pow RELATIVEVOLUMESTANDARDDEVIATION ROC ROCV RSI RUNNINGTOTAL RWIHIGH RWILOW SIGMA SIMPLELINEARREGRESSION SMA SMMA SQUEEZEPRO STANDARDDEVIATION STANDARDERROR STOCHASTIC STOCHASTICOSCILLATORK STOCHASTICRSI StdDev StdErr Sum TEMA TMA TRIPLEEMA UNSTABLE UlcerIndex VWMA Variance VolWgtAvg WILDERSMA WILLIAMSR WMA ZLEMA`

`(x, x)` — две серии (операторы, биномиальные функции и индикаторы с двумя входами) (46):
`!= < <= = > >= A!=B A%B A*B A+B A-B A/B A<=B A<>B A<B A=B A>=B A>B ACCUMULATIONDISTRIBUTION AROONOSCILLATOR CrossesAbove CrossesBelow DONCHIANCHANNELMIDDLE DX Divide DonchianMiddle Equal Greater GreaterOrEqual GreaterThan Less LessOrEqual LessThan MINUSDM MedianPrice Modulo NVI Nand Nor NotEqual OBV ONBALANCEVOLUME PLUSDM PVI Subtract Xor`

### Три аргумента — 54 формы

`(x, k, n)` — серия + размер + число кирпичей подряд (3):
`RenkoDown RenkoUp RenkoX`

`(x, n, k)` — серия + период + вещественный множитель (7):
`BollingerBandWidth BollingerLower BollingerPercentB BollingerUpper KeltnerLower KeltnerUpper NetMomentum`

`(x, n, n)` — серия + два периода (16):
`ACCELERATIONDECELERATION AWESOMEOSCILLATOR CHAIKINOSCILLATOR DMA EDMA KAMA MACD MACDV PPO PVO RAVI SGMA TRENDLINERESISTANCE TRENDLINESUPPORT TRUESTRENGTHINDEX VIDYA`

`(x, x, k)` — две серии + вещественный множитель (2):
`CHANDELIEREXITLONG CHANDELIEREXITSHORT`

`(x, x, n)` — две серии + период (23):
`ADX CHAIKINMONEYFLOW Correlation CorrelationCoefficient Covariance ICHIMOKUKIJUNSEN ICHIMOKULINE ICHIMOKUSENKOUSPANA ICHIMOKUTENKANSEN INTRADAYMOMENTUMINDEX KiJunV2 MFI MINUSDI PLUSDI PearsonCorrelation TIMESEGMENTEDVOLUME VWAP XYRegressionIntercept XYRegressionR XYRegressionRSquared XYRegressionSlope XYRegressionStdError XYRegressionXIntercept`

`(x, x, x)` — три серии (например High, Low и Close) (3):
`CLOSELOCATIONVALUE TR TypicalPrice`

### Четыре аргумента — 12 форм

`(n, k, k, k)` — период + три вещественных множителя (2):
`BEARISHMARUBOZU BULLISHMARUBOZU`

`(x, n, k, k)` — серия + период + вещественное число + вещественное число (2):
`JMA NetMomentum`

`(x, n, n, k)` — серия + период + период + вещественное число (2):
`KeltnerLower KeltnerUpper`

`(x, n, n, n)` — серия + три периода (2):
`MACDHist MACDSignal`

`(x, x, n, n)` — две серии + два периода (2):
`ICHIMOKUSENKOUSPANB MASSINDEX`

`(x, x, x, n)` — три серии + период (1):
`ATR`

`(x, x, x, x)` — серия + серия + серия + серия (1):
`III`

### Пять аргументов — 1 форма

`(x, x, x, n, n)` — три серии + два периода (1):
`CHOP`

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
| `ElliottProjection(x)`, `ElliottInvalidationLevel(x)` | аргумент не `Num` (`ElliottScenarioIndicator`) — такие конструкторы скан не регистрирует вообще, имя в языке не появится; только `registerFunction` |

Известные расхождения реестра с каноном «входной ряд — первый параметр» и план закрытия пробелов по
индикаторам — в `docs/proposed/expression-indicator-series-parameter-inventory.md`.
