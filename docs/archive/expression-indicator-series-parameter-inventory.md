# Инвентаризация функций `ExpressionIndicator`: явный входной ряд и план покрытия индикаторов

Документ в статусе «предложение» (PRD/инвентаризация). Источник данных — фактический реестр движка
(`ExpressionIndicator.getFunctionNames()` = **268 функций**) и рефлексия по скомпилированным классам
`org.ta4j.core.indicators.**` (все публичные конструкторы). Методика воспроизведения — приложение A.

Дата инвентаризации: 2026-12-31, ветка `expression-indicator`.

**Статус: выполнено.** Фазы P0–P5 закрыты (см. чеклист и «Итог P0+P1/P2/P3/P4/P5»), срез языка вырос с
268 имён / 268 форм до **307 имён / 429 форм**. P6 (enum-аргументы) и P7 (промежуточные значения не-`Num`)
осознанно вне цикла. Документ перенесён в `docs/archive/` как запись принятых решений.

---

## 1. Сводка

| Категория | Количество | Комментарий |
|---|---|---|
| Всего функций в реестре | 268 | |
| Ряд/вход указан явно (`x` первым аргументом) | 155 | `SMA(x, n)`, `RSI(x, n)`, `StdDev(x, n)`, `Lag(x)`, операторы и т.п. |
| Атомы данных и календаря (ряд — это и есть точка входа) | 53 | см. раздел 2.6 — менять не нужно |
| **Индикаторы с неявным рядом (ряд подставляется извне)** | **60** (работы требуют 59) | см. раздел 2 — это предмет работ |

Важное ограничение текущей модели: `ExpressionIndicator` строится ровно на одном `BarSeries`, и любой
под-индикатор (`x`) привязан к той же серии. Поэтому «указать временной ряд» внутри выражения сегодня
означает **явно указать входную последовательность** (`ATR(TR, 14)` вместо `ATR(14)`), а не выбрать другую
серию. Явная работа с несколькими сериями/таймфреймами — отдельная задача (раздел 5.6).

---

## 2. Функции, у которых входной ряд не является параметром

Всего таких имён в реестре — **60**; из них **59 требуют работы** (для `Fisher` перекрывающий built-in
`Fisher(x, n)` уже принимает вход явно). Разбивка: A1 = 8, A2 = 5, A3 = 5, A4 = 36, A5 = 5 (+ built-in-форма
`SuperTrend(n, k)` для функции из A4) + `Fisher`.

### 2.1 Группа A1 — входной ряд уже поддержан на уровне Java, не хватает только регистрации (8)

Движок выбирает *самый простой* поддерживаемый конструктор, поэтому Indicator-форма скрыта. Лечится
изменением режима авто-регистрации (см. 5.1–5.3), без нового кода в индикаторах.

| Сейчас | Целевая форма | Готовый конструктор в Java |
|---|---|---|
| `AwesomeOscillator()` | `AwesomeOscillator(x)`, `AwesomeOscillator(x, fast, slow)` | `AwesomeOscillatorIndicator(Indicator<Num>)`, `(Indicator<Num>, int, int)` |
| `DPO(n)` | `DPO(x, n)` | `DPOIndicator(Indicator<Num>, int)` |
| `KeltnerChannelMiddle(n)` | `KeltnerChannelMiddle(x, n)` | `KeltnerChannelMiddleIndicator(Indicator<Num>, int)` |
| `KRI(n)` | `KRI(x, n)` | `KRIIndicator(Indicator<Num>, int)` |
| `RecentFractalSwingHigh()` | `RecentFractalSwingHigh(x, n, left, right)` | `RecentFractalSwingHighIndicator(Indicator<Num>, int, int, int)` |
| `RecentFractalSwingLow()` | `RecentFractalSwingLow(x, n, left, right)` | `RecentFractalSwingLowIndicator(Indicator<Num>, int, int, int)` |
| `TrendLineSupport()` | `TrendLineSupport(x, n, m, k)` | `TrendLineSupportIndicator(Indicator<Num>, int, int, int)` |
| `TrendLineResistance()` | `TrendLineResistance(x, n, m, k)` | `TrendLineResistanceIndicator(Indicator<Num>, int, int, int)` |

`Fisher` в этот список не входит: built-in `Fisher(x, n)` уже перекрывает класс и вход там явный.

### 2.2 Группа A2 — готовый конструктор есть, но с узким (типизированным) входом (5)

| Сейчас | Целевая форма | Что есть в Java | Препятствие |
|---|---|---|---|
| `ATR(n)` | `ATR(x, n)` | `ATRIndicator(TRIndicator, int)` | закрыто в P1: форма `ATR(x, n)` требует `TRIndicator` и доступна как `ATR(TR(), n)`; ослаблять тип до `Indicator<Num>` не стали (см. «Итог P2») |
| `WilliamsR(n)` | `WilliamsR(x, n)` | `WilliamsRIndicator(ClosePriceIndicator, int, HighPriceIndicator, LowPriceIndicator)` | 4 аргумента, из них 3 индикатора; автоскан поддерживает один индикатор-аргумент |
| `StochasticOscillatorK(n)` | `StochasticOscillatorK(x, n)` | `(Indicator<Num>, int, Indicator<Num>, Indicator<Num>)` | 2 индикатор-аргумента; для канона `(x, n)` нужен новый convenience-конструктор |
| `RecentZigZagSwingHigh()` | `RecentZigZagSwingHigh(x, state)` | `(ZigZagStateIndicator, Indicator<Num>)` | `ZigZagState` — не `Num`, в реестр не регистрируется (блок группы B5) |
| `RecentZigZagSwingLow()` | `RecentZigZagSwingLow(x, state)` | `(ZigZagStateIndicator, Indicator<Num>)` | то же |

### 2.3 Группа A3 — единый `x` семантически осмысленен, но конструктора нет (5)

Нужен новый конструктор `(Indicator<Num>, ...)` по соглашению `indicators/AGENTS.md`
(«Provide a `BarSeries` convenience constructor and overloads that accept the underlying price indicator»).

| Сейчас | Целевая форма | Существующие конструкторы |
|---|---|---|
| `CCI(n)` | `CCI(x, n)` — классический CCI от типичной цены или любой серии | `CCIIndicator(BarSeries, int)` |
| `AccelerationDeceleration()` | `AccelerationDeceleration(x)`, `(x, fast, slow)` | `(BarSeries)`, `(BarSeries, int, int)` |
| `RWIHigh(n)` | `RWIHigh(x, n)` | `RWIHighIndicator(BarSeries, int)` |
| `RWILow(n)` | `RWILow(x, n)` | `RWILowIndicator(BarSeries, int)` |
| `SqueezePro(n)` | `SqueezePro(x, n)` | `(BarSeries, int)`, `(BarSeries, int, double, double, double, double)` |

### 2.4 Группа A4 — ряд неявный, но единый `x` недостаточен: нужно несколько входов (36)

> Закрыто в P3 (2026-12-31), кроме `SuperTrend`/полос и `ParabolicSar` — они читают `Bar`ы напрямую,
> см. «Итог P3». Целевые формы ниже уточнены фактическими конструкторами.

Для этих функций «один входной ряд» — псевдо-параметр: им нужны разные последовательности
(High/Low, Close/Volume, +DM/−DM). Правильная целевая форма — несколько явных входов; делается
ручными обёртками в `BuiltinFunctions` (ручной `reg` допускает любое число аргументов-индикаторов —
пример: `XYRegressionR(x, y, n)`), без изменения движка.

Объёмные/денежные (12): `OnBalanceVolume`/`OBV`, `AccumulationDistribution`, `ChaikinMoneyFlow`,
`ChaikinOscillator`, `MoneyFlowIndex`/`MFI`, `NVI`, `PVI`, `PVO`, `ROCV`,
`RelativeVolumeStandardDeviation`, `TimeSegmentedVolume`, `VWAP`, плюс `III`.
Целевые формы: `OBV(x, volume)`, `MFI(high, low, close, volume, n)`, `VWAP(price, volume, n)`,
`ChaikinMoneyFlow(high, low, close, volume, n)` и т.п.

Каналы/тренды/OHLC-структурные (23): `ADX`, `DX`, `PlusDI`, `MinusDI`, `AroonOscillator`,
`DonchianChannelUpper/Lower/Middle`, `ChandelierExitLong/Short`, `Chop`, `MassIndex`,
`IntraDayMomentumIndex`, `ParabolicSar`, `SuperTrend`, `SuperTrendUpperBand`, `SuperTrendLowerBand`,
`IchimokuTenkanSen`, `IchimokuKijunSen`, `IchimokuSenkouSpanA`, `IchimokuSenkouSpanB`,
`IchimokuChikouSpan`, `IchimokuLine`.
Целевые формы: `ADX(plusDM, minusDM, n[, smooth])`, `DonchianUpper(x, n)` (≡ `MaxValue(x, n)` — можно
реализовать прямо в реестре без нового Java-кода), `IchimokuTenkanSen(high, low, n)`,
`SuperTrend(high, low, n, k)`, `ParabolicSar(high, low)`, `Chop(high, low, n[, scaleTo])`.

### 2.5 Группа A5 — built-in-функции с неявной серией (6 имён)

> Закрыто в P3 (2026-12-31): `DonchianUpper(x, n)`, `DonchianLower(x, n)`, `DonchianMiddle(lower, upper)`,
> `MFI(price, volume, n)`, `OBV(close, volume)`; `SuperTrend` — сознательный отказ (читает `Bar`ы).

Заложены в `ExpressionIndicator.BuiltinFunctions`, всегда берут `BarSeries` выражения. В статистику как
отдельные имена здесь считаются `DonchianUpper/Lower/Middle`, `MFI`, `OBV` (5 шт.); `SuperTrend` уже учтён
в A4 как `SUPERTREND`, здесь он упомянут как built-in-форма:

| Функция | Сейчас | Целевая форма |
|---|---|---|
| `DonchianUpper` / `DonchianLower` / `DonchianMiddle` | `(n)` | `(x, n)` |
| `MFI` | `(n)` | `(high, low, close, volume, n)` |
| `SuperTrend` | `()` / `(n, k)` | `(high, low, n, k)` |
| `OBV` | `()` | `(x, volume)` |

### 2.6 Где отсутствующий `x` — это норма (менять не нужно)

* Атомы OHLCV и производные от свечи (21): `Close ClosePrice Open OpenPrice High HighPrice Low LowPrice
  Volume Amount TypicalPrice MedianPrice TR RealBody UpperShadow LowerShadow CloseLocationValue
  ClosePriceDifference ClosePriceRatio PlusDM MinusDM`. Это и есть корни дерева выражений: именно они
  «указывают ряд»; `x`-параметр им взять неоткуда.
* Календарь/внутридневные накопительные (32): `DayOfWeek DayOfMonth MonthOfYear HourOfDay MinuteOfHour
  TimeOfDay DaysUntilThirdFriday DayOpen DayHigh DayLow DayClose DayVolume DayRange` + флаги
  дней недели и месяцев. Вход — метка времени свечи, а не ценовая последовательность.
* `DistanceFromMA(ma)` и `SwingPointMarker(swing)` — формально конструктор `(BarSeries, Indicator)`,
  но вход там уже явный (готовая скользящая / свинг-индикатор), `BarSeries` нужен только для `NumFactory`.

---

## 3. Дополнительно: «спрятанные» арности уже подключённых функций (29)

Отдельный, более дешёвый класс проблемы: ряд функций зарегистрирован, но с *меньшими* возможностями, чем
разрешает Java-класс (пункт «выбирается самый простой конструктор»). Чинится тем же изменением автоскана,
новый код индикаторов не нужен.

| Функция | Доступно сейчас | Есть в Java, но недоступно из выражения |
|---|---|---|
| `AccelerationDeceleration` | `(BarSeries)` | `(BarSeries, int, int)` |
| `ADX` | `(BarSeries, int)` | `(BarSeries, int, int)` — нет сглаживания ADX |
| `AroonUp` / `AroonDown` | `(Indicator, int)` | `(BarSeries, int)` (второстепенно) |
| `ATR` | `(BarSeries, int)` | `(TRIndicator, int)` |
| `AwesomeOscillator` | `(BarSeries)` | `(Indicator)`, `(Indicator, int, int)` |
| `ChaikinOscillator` | `(BarSeries)` | `(BarSeries, int, int)` |
| `DPO` | `(BarSeries, int)` | `(Indicator, int)` |
| `Fisher` | built-in `(x, n)` | `(Indicator, int)` совпадает; прочие overloads — см. класс |
| `IchimokuTenkanSen` / `KijunSen` / `ChikouSpan` | `()` | `(BarSeries, int)` — период нельзя задать |
| `IchimokuSenkouSpanA` | `()` | `(BarSeries, int, int)` |
| `IchimokuSenkouSpanB` | `()` | `(BarSeries, int)`, `(BarSeries, int, int)` |
| `KeltnerChannelMiddle` | `(BarSeries, int)` | `(Indicator, int)` |
| `KRI` | `(BarSeries, int)` | `(Indicator, int)` |
| `MACD` | built-in `(x)`, `(x, s, l)` | `(Indicator, int, int)` совпадает |
| `MACDV` | `(x)` | `(x, int, int)`, `(BarSeries, int, int)` |
| `PPO` | built-in `(x)`, `(x, s, l)` | `(Indicator, int, int)` совпадает |
| `PreviousValue` | built-in `Lag(x[, n])` | — |
| `PVO` | `()` | `(BarSeries, int)`, `(BarSeries, int, int)` |
| `RecentFractalSwingHigh` / `Low` | `()` | `(BarSeries, int)` |
| `StochasticOscillatorD` | `(StochasticOscillatorKIndicator)` | `(Indicator<Num>)` |
| `StochasticRSI` | `(RSIIndicator, int)` | `(Indicator<Num>, int)` |
| `TrendLineSupport` / `Resistance` | `()` | `(BarSeries, int)`, `(BarSeries, int, int)` |
| `TrueStrengthIndex` | `(x)` | `(x, fast, slow)` |
| `VolumeIndicator` | `(BarSeries)` | `(BarSeries, int)` (второстепенно) |

Итого: как минимум 20 функций можно «докачать» параметрами без нового кода индикаторов.

---

## 4. Индикаторы, которых нет в интерпретаторе, и план добавления

Классы-индикаторы `Indicator<Num>` с нестандартными конструкторами и индикаторы не-`Num` автоскан
регистрировать не может. Всего: **27** классов с неподдерживаемым конструктором и **45** индикаторов с
не-`Num` типом значения (36 `Boolean`, 9 прочих).

### B1 — статистика двух рядов (3), добавляется вручную, без изменения движка

`CorrelationCoefficientIndicator`, `CovarianceIndicator`, `PearsonCorrelationIndicator`
— все `(Indicator<Num>, Indicator<Num>, int)`.
План: `reg("Correlation", 3, 3, ...)`, `reg("Covariance", 3, 3, ...)`, `reg("PearsonCorrelation", 3, 3, ...)`
по образцу существующих `XYRegression*(x, y, n)`. Арность: `(x, y, n)` — входной ряд первым.

### B2 — нужны вещественные параметры `double`/`Num` (6), движок уже поддерживает (`args.get(i).number()`)

| Класс | Целевая функция |
|---|---|
| `PercentBIndicator(Indicator, int, double)` | `BollingerPercentB(x, n[, k])` — закрывает дыру «%B» в руководстве |
| `JMAIndicator(Indicator, int, double, double)` | `JMA(x, n[, alpha, beta])` |
| `NetMomentumIndicator(Indicator, int, Number[, Number])` | `NetMomentum(x, n, pivot[, pivot2])` |
| `KiJunV2Indicator(Indicator, Indicator, int)` | `KiJunV2(x, y, n)` |
| `KeltnerChannelUpperIndicator(middle, mult, int)` | `KeltnerUpper(x, n, mult)` (composable из `KeltnerChannelMiddle`) |
| `KeltnerChannelLowerIndicator(middle, mult, int)` | `KeltnerLower(x, n, mult)` |

### B3 — Boolean-индикаторы: нужен мост `Bool → Num` (28 реализуемых) ✅

Проблема: значение типа `Boolean` не проходит проверку `indicatorTypeArgument(c) == Num.class`.
План: обёртка `BoolAsNumberIndicator` (`true → 1`, `false → 0`, `NaN` при прогреве) + регистрация паттернов
арностью 0/1/2 (пороги — числами).

Реализовано в P5, кроме `Converges`/`Diverges` (enum-параметр → B4). Кодировка изменена на трёхзначную:
`true → 1`, `false → 0`, прогрев → `-1` (не `NaN`) — подробности в «Итог P5».

* Свечные паттерны (21): `Doji(n, pct)`, `Hammer`, `InvertedHammer`, `HangingMan`, `ShootingStar`,
  `BullishEngulfing`, `BearishEngulfing`, `BullishHarami`, `BearishHarami`, `BullishKicker`,
  `BearishKicker`, `BullishMarubozu`, `BearishMarubozu`, `MorningStar`, `EveningStar`, `Piercing`,
  `DarkCloud`, `ThreeWhiteSoldiers`, `ThreeBlackCrows`, `ThreeInsideUp`, `ThreeInsideDown`.
* Тренд/шаг цены (5): `UpTrend([n[, pct]])`, `DownTrend([n[, pct]])`, `RenkoUp(step[, n])`,
  `RenkoDown(step[, n])`, `RenkoX(step[, n])`.
* Пересечения (2) — самое ценное для сигналов, закрывает костыль с `Lag` из руководства:
  `CrossesAbove(x, y)` (`CrossIndicator`), `Converges(x, y, n)` / `Diverges(...)`
  (`ConvergenceDivergenceIndicator`, требует enum-параметр → B4).

Не входят: `BooleanLogic/BooleanNot/BooleanTransform` (логика уже есть как операторы),
`FixedBooleanIndicator` (внешние данные), `ZigZagPivotHigh/Low`, `ElliottInvalidation` (зависят от B5).

### B4 — параметр-перечисление (enum): нужно расширение языка (5) — вне текущего цикла

`PivotPointIndicator(BarSeries, TimeLevel)`, `DeMarkPivotPointIndicator(BarSeries, TimeLevel)`,
`DeMarkReversalIndicator(DeMarkPivotPointIndicator, DeMarkPivotLevel)`,
`StandardReversalIndicator(PivotPointIndicator, PivotLevel)`,
`FibonacciReversalIndicator(PivotPointIndicator, double, FibReversalTyp)`.

Без строковых/keyword-литералов в языке выражений они не выражаются. См. 5.4.

### B5 — структурированные (не-числовые) результаты: отложить (10)

`ZigZagStateIndicator`, `ElliottSwingIndicator`, `ElliottChannelIndicator`, `ElliottRatioIndicator`,
`ElliottPhaseIndicator`, `ElliottScenarioIndicator`, `ElliottTrendBiasIndicator`,
`ElliottWaveCountIndicator(Integer)`, `ElliottConfluenceIndicator`, `ElliottInvalidationIndicator`.
Причина: цепочка «промежуточное значение не-`Num`». Требует дизайн-решения (типизированные подвыражения) —
фаза P7.

Отдельная находка: в реестре были две функции-сироты — `ElliottProjection` и `ElliottInvalidationLevel`:
они зарегистрированы (арность 1), но их единственный аргумент обязан быть `ElliottScenarioIndicator`,
который не-`Num` и в реестр не попадает, поэтому вызвать их из выражения нельзя ни при каких аргументах.
Закрыто в P5: автоскан теперь читает сигнальный тип параметра (`indicatorArgumentOf`) и такие конструкторы не
регистрирует — имена из среза исчезли, вместо `incompatible arguments` выражение получает
`unknown function`.

### B6 — отдельные дешёвые победы и явные «не делаем»

*Дёшево:* `DateTimeIndicator` → `Timestamp()` (epoch-секунды как `Num`), удобно для фильтров по времени;
`TradeCountIndicator` — только вместе с `TradingRecord`, в выражениях не используется → не делаем.
*Избыточно (уже покрыто операторами и varargs-функциями):* `AverageIndicator`/`SumIndicator` (varargs `Avg`/`Add`),
`BinaryOperationIndicator`/`UnaryOperationIndicator`/`NumericIndicator` (арифметика и унарные функции),
`CombineIndicator`, `ConstantIndicator`/`FixedIndicator`/`FixedNumIndicator`/`NumIndicator`
(инъекция внешних данных, не выражения), `ExpressionIndicator` (self-nesting — при желании добавить
`Eval("...")` позже).

### Алиасы (не новые индикаторы, а публичные имена для существующих композиций)

`MACDHist(x[, s, l, sig])` = `Subtract(MACD(x[, s, l]), MACDSignal(x, sig[, s, l]))` — сейчас самой
популярной величины MACD-гистограммы в реестре нет;
`BollingerMiddle(x, n)`; `StochK(n)`, `StochD(K)` (уже есть как `StochasticOscillatorK/D`);
`Chandelier(x, n, k)` — пары long/short.

---

## 5. Что нужно изменить в движке (архитектурные предусловия)

1. **Перегрузка по арности внутри одного имени.** Сейчас `FunctionRegistry.Entry` хранит один
   диапазон `[minArgs, maxArgs]`, а `register` бросает исключение на повторное имя. Без этого нельзя
   одновременно иметь `ATR(14)` и `ATR(TR, 14)`. Вариант A (предпочтительный): ключ `(name, arity)` /
   список вариантов; вариант B: одна функция с разбором `args.get(0).isNumber() / isIndicator()`
   (диспетчер по типу аргумента) — дешевле, но хуже в сообщениях об ошибках.
2. **Канон «вход первым».** Правило регистрации: если у класса есть `(Indicator<Num>, ...)` —
   регистрируется он; `(BarSeries, ...)` — только как дополнительный вариант «без входа».
3. **Регистрировать все поддерживаемые формы, а не одну.** Снимает ограничение «самый простой
   конструктор» и открывает 29 арностей из раздела 3.
4. **Расширение набора видов аргументов.** Уже есть: константа (`number()`, `positiveInt()`), под-индикатор.
   Нужно добавить: (a) имя поля серии/атом на позиции аргумента — уже работает; (b) keyword/enum
   (`PivotPoint(Classic, Daily)`) — новый токен + `ExpressionArgument.keyword()`; (c) `Num`-аргументы
   (уже доступны через `number()`); (d) Bool→Num (B3).
5. **Несколько индикатор-аргументов в автоскане — не делаем.** `supportedSignature` оставляет лимит
   «один `Indicator`»; многовходовые формы (`WilliamsR`, `StochasticOscillatorK`, `ADX`, вся группа A4/A5)
   заводятся ручными `reg(...)` с явным порядком аргументов (решение 2).
6. **Явные серии / мультитаймфрейм — вне текущего цикла** (решение 4). Если понадобится строить индикатор
   по *другой* серии, текущего языка недостаточно: нужен реестр именованных серий
   (`registerSeries("D1", series)`) и атомы вида `Close(Series("D1"))`. Это ломает допущение
   «одна серия на индикатор» во всём дереве и требует отдельного проекта.
7. **Наблюдаемость реестра.** Добавить `ExpressionIndicator.getFunctionSignatures()` — машинный список
   `имя → [(арность, роли аргументов)]`. Сегодня `EXPRESSION_GUIDE.md` ведётся вручную, и именно из-за
   этого разошлись арности (раздел 3). Нужен тест-страж: руководство ≡ вывод `getFunctionSignatures()`.

### Цена ошибки и риски

* Все изменения арностей — **только добавлением** вариантов; старые выражения (`ATR(14)`,
  `SuperTrend()`, `DonchianUpper(20)`) обязаны остаться валидными, иначе это breaking change в 0.22.x.
* Смена входа меняет `getCountOfUnstableBars()` и распространение `NaN` (см. `indicators/AGENTS.md`) —
  каждый новый `(x, n)`-конструктор требует теста на прогрев и look-ahead.
* Ручные обёртки не должны создавать скрытых дубликатов имён: `DonchianUpper`/`DonchianChannelUpper`
  уже существуют как две функции с одной семантикой — при расширении их надо свести к одному телу.

---

## 6. План работ по фазам

| Фаза | Содержание | Объём | Результат |
|---|---|---|---|
| **P0** ✅ | `getFunctionSignatures()` + тест-страж «руководство ≡ реестр» + фиксация текущего среза (этот документ в `docs/archive/` после реализации) | 0.5 дня | реестр перестаёт расходиться с документацией |
| **P1** ✅ | Движок: перегрузка по арности (5.1), приоритет `Indicator`-конструктора (5.2), регистрация всех форм (5.3) | 1–1.5 дня | A1 (8 функций) + 29 скрытых арностей становятся доступны; тесты на совместимость старых выражений |
| **P2** ✅ | Новые `(Indicator<Num>, ...)`-конструкторы: `CCI`, `AccelerationDeceleration`, `RWIHigh`, `RWILow`, `SqueezePro`, `StochasticOscillatorK`, ослабление типа в `ATR` | 1–2 дня | A2 (кроме zigzag) + A3 (5 функций) |
| **P3** | Ручные обёртки multi-input: A4 (36) + A5 (6) — объёмные, каналы, Ichimoku, SuperTrend, Donchian | 2–3 дня | ни один «честно-серийный» индикатор не остаётся без явных входов |
| **P4** | B1 (3) + B2 (6) — ручные `reg`, без изменений движка | 0.5–1 дня | статистика двух рядов, Bollinger %B, JMA, NetMomentum, KiJunV2, Keltner upper/lower |
| **P5** | Bool→Num мост + 28 Boolean-индикаторов (B3), включая `CrossesAbove/CrossesBelow` | 1–2 дня | свечные паттерны и пересечения доступны из выражений |
| **P6** | Keyword/enum-аргументы (5.4) → pivot points и reversal (B4, 5 функций) | отложено | вне цикла (решение 4) |
| **P7** | Типизированные промежуточные значения (5.5): Elliott/ZigZag (10) | отложено | вне цикла (решение 4) |

Порядок P1 → P4 оправдан: они не требуют правок индикаторов и дают максимум покрытия.

### Чеклист готовности (для исполнителя)

* [x] P0.1 `ExpressionIndicator.getFunctionSignatures()` — публичный API: `List<FunctionSignature>`, где
      `FunctionSignature(name, minArgs, maxArgs, parameters)` и `ArgumentKind` (`x`/`n`/`k`/`a`).
* [x] P0.2 Тест-страж `ExpressionFunctionSignatureTest`: golden-снапшот
      `ta4j-core/src/test/resources/expression-function-signatures.txt` (одна строка на форму, регенерация
      `-Dexpression.signatures.update=true`) + компиляция каждой формы на реальной серии + инварианты арностей.
      Раздел 8 `EXPRESSION_GUIDE.md` пересобран из этого среза, поэтому сверяется снапшот, а не строки руководства.
* [x] P1.1 `FunctionRegistry`: `name → Group[Variant(kinds, inputTypes, minArgs, maxArgs, function)]`;
      `register` добавляет перегрузку, отбрасывая полностью перекрытую форму; сообщение об ошибке перечисляет
      все формы, а при неверном типе входа называет требуемый класс.
* [x] P1.2 Автоскан: регистрируются все поддерживаемые конструкторы класса; порядок разрешения — по арности,
      внутри арности узкий `XxxIndicator` раньше `Indicator<Num>`, дальше по типам параметров (без опоры на
      nondeterministic-порядок `Class#getConstructors()`).
* [x] P1.3 Тесты совместимости: все формы из руководства компилируются, старые выражения (`ATR(14)`,
      `SuperTrend()`, `DonchianUpper(20)`, `IchimokuTenkanSen()`) резолвятся в прежние конструкторы, узкая/общая
      пары (`StochasticRSI`) сверены с прямыми вызовами ta4j.
* [x] P2 Новые конструкторы `(Indicator<Num>, ...)` + тесты прогрева (`getCountOfUnstableBars`) и явного входа:
      `CCIIndicator(Indicator<Num>, int)`, `AccelerationDecelerationIndicator(Indicator<Num>)` и
      `(Indicator<Num>, int, int)`, `RWIHighIndicator(Indicator<Num>, int)`, `RWILowIndicator(Indicator<Num>, int)`,
      `SqueezeProIndicator(Indicator<Num>, int)` и `(Indicator<Num>, int, double, double, double, double)`,
      `StochasticOscillatorKIndicator(Indicator<Num>, int)`, `WilliamsRIndicator(Indicator<Num>, int)`
      (четвёрочный конструктор `WilliamsRIndicator` расширен до `Indicator<Num>`-параметров).
      Ослабление типа входа в `ATRIndicator` сознательно НЕ сделано — см. «Итог P2».
* [x] P3 Ручные обёртки A4/A5 (порядок аргументов: входные серии → периоды → множители). `DonchianUpper/Lower`
      повёрнуты к `DonchianChannelUpper/LowerIndicator(x, n)` — дублирования через `MaxValue(x, n)` не появилось.
      Детали и отказы — «Итог P3».
* [x] P4 `Correlation`/`CorrelationCoefficient`, `Covariance`, `PearsonCorrelation`, `BollingerPercentB`,
      `JMA`, `NetMomentum`, `KiJunV2`, `KeltnerUpper`, `KeltnerLower`, алиас `MACDHist` — только ручные `reg`,
      классы индикаторов не менялись. Детали — «Итог P4».
* [x] P5 `BoolAsNumberIndicator` (1/0/-1) + Boolean-индикаторы автосканом и ручными формами; отдельно
      `CrossesAbove/CrossesBelow` и трёхзначная логика языка. Детали — «Итог P5».
* [ ] Финал: обновить `EXPRESSION_GUIDE.md` (раздел 8 — число функций), `INDICATORS.md`, `CHANGELOG.md`
      (секция Unreleased/Added), перенести этот документ в `docs/archive/`, удалить worktree;
      прогнать `scripts/run-full-build-quiet.sh` до GREEN.

### Итог P0 + P1 (выполнено 2026-12-31)

* Срез языка: **268 имён → 268 форм до, 311 форм после** (+43 формы у 33 имён, см. раздел 8 руководства).
* Закрыто из плана: группа A1 (8 функций с готовым `Indicator`-конструктором: `ATR`, `DPO`, `KRI`,
  `AroonUp`, `AroonDown`, `KeltnerChannelMiddle`, `StochasticRsi`, `RecentSwing*`/`TrendLine*`-свинги)
  и все «спрятанные» арности раздела 3; частично A2 — узкие формы теперь сосуществуют с общими.
* Не закрыто (требует правок индикаторов или ручных обёрток): P2–P5.
* Ограничение автоскана сохранено: не более двух `int` и одного индикатор-параметра, поэтому конструкторы
  `KST`, `ConnorsRsi`, `SchaffTrendCycle`, `TrendLine*` с тремя и более `int`/`double` по-прежнему
  не регистрируются (это P3).

### Итог P2 (выполнено 2026-12-31)

* Срез языка: **268 имён → 319 форм** (+8 форм: `CCI(x, n)`, `WilliamsR(x, n)`, `RWIHigh(x, n)`, `RWILow(x, n)`,
  `SqueezePro(x, n)`, `StochasticOscillatorK(x, n)`, `AccelerationDeceleration(x)`, `AccelerationDeceleration(x, n, n)`).
* Группа A3 закрыта полностью (5 функций), A2 — полностью, кроме zigzag-свингов (упираются в `ZigZagStateIndicator`,
  группа B5). `WilliamsR` из A2 сделан convenience-конструктором `(x, n)`; multi-input-форма
  `(high, low, close, n)` — по-прежнему P3.
* Новые конструкторы следуют соглашению `indicators/AGENTS.md`: `BarSeries`-конструктор делегирует в
  `(Indicator<Num>, ...)`, производные значения/прогрев считаются по входной серии
  (`Math.max(barCount, input.getCountOfUnstableBars())` у RWI, вход уже учтён в CCI/AC/K/WR/SqueezePro);
  look-ahead не добавлен — вход читается только в позиции `index`.
* Тесты: в каждом затронутом `*IndicatorTest` — делегирование (`assertIndicatorEquals` старых и новых конструкторов),
  «источник реально используется» (`assertIndicatorNotEquals` + точные опорные значения CCI −20/50), и прямая проверка
  `getCountOfUnstableBars()` на входе с ненулевым прогревом (`RSIIndicator`). В `ExpressionIndicatorTest` —
  эквивалентность новых DSL-форм прямым вызовам ta4j.
* Все новые публичные конструкторы помечены `@since 0.22.3`; соглашение «`BarSeries`-конструктор делегирует в
  `(Indicator<Num>, ...)`-перегрузку, один индикатор-параметр и не более двух `int`» зафиксировано в
  `indicators/AGENTS.md`.
* Serialization: round-trip (`toJson` → `fromJson`) проверен отдельным тестом на каждом затронутом индикаторе
  (`TestUtils.assertJsonRoundTrip`). У `AccelerationDecelerationIndicator` он не проходил и до P2: периоды не были
  полями, поэтому `(..., 2, 3)` восстанавливался с дефолтами 5/34, а после добавления `(Indicator<Num>, ...)`-конструктора
  десериализатор начал брать одноаргументную форму и вкладывать осциллятор сам в себя. Исправлено по конвенции
  `serialization/AGENTS.md`: вход и периоды — поля, производные `awesome`/`sma` помечены `transient`
  (дескриптор стал `{barCountSma1, barCountSma2} + [MedianPrice]`).
* Известный предсуществующий разрыв (вне P2): `SqueezeProIndicator` не восстанавливается из JSON —
  `StandardDeviationIndicator` не имеет пригодного конструктора (`no suitable constructor found`), ошибка
  воспроизводится и на базе. Чинится в отдельной задаче по сериализации.
* **`ATRIndicator` ослаблен не был.** `TRIndicator` можно построить только из `BarSeries`, поэтому `ATR(x, n)` с
  `Indicator<Num>` принял бы произвольную серию и молча считал бы её средним (`ATR(Close, 14)` = `MMA(Close, 14)`) —
  это семантическая ловушка вместо явного входа. Существующая форма `ATR(TR(), n)` даёт нужный канон, а ошибка
  по-прежнему называет требуемый `TRIndicator`. Ослабление также сделала бы `getTRIndicator()` nullable или
  ломающим API. Если понадобится ATR от «своего» TR (другая серия/таймфрейм) — это P6/мультитаймфрейм.

### Итог P3 (выполнено 2026-12-31)

* Срез языка: **268 имён → 364 формы** (+45 форм). Раздел 8 `EXPRESSION_GUIDE.md` перегенерирован из
  golden-файла `ta4j-core/src/test/resources/expression-function-signatures.txt` (364 строки, +45 новых форм,
  все новые формы собираются — `ExpressionFunctionSignatureTest`).
* Группа A4 и A5 закрыта, кроме сознательных отказов (ниже). Объём: 41 новый публичный конструктор
  `(Indicator<Num>, ...)` с `@since 0.22.3` (в том числе `IntraDayMomentumIndexIndicator(open, close, n)`) +
  ручные DSL-формы во втором проходе реестра.
* **Конвенция P3** (зафиксирована здесь и в `CHANGELOG.md`): класс хранит входные серии полями в порядке
  параметров конструктора, всё производное (`HighestValueIndicator`, EMA, `DifferenceIndicator`, …) —
  `transient`; round-trip обязан восстанавливать реальные входы, а не пересобирать их из баров серии.
  Порядок аргументов: **входные серии (H, L, C, V / price, volume) → периоды → вещественный множитель**.
  Этот порядок важнее позиционной совместимости старых дескрипторов: дети сопоставляются с параметрами
  позиционно, поэтому JSON и `toString()` затронутых классов изменились — изменения вынесены в
  `CHANGELOG.md` как Breaking.
* У `DXIndicator`, `ADXIndicator`, `AroonOscillatorIndicator` и `DonchianChannelMiddleIndicator` период больше
  не собственное поле — он несут дети (`+DI`/`-DI`, `AroonUp`/`AroonDown`, `DonchianChannelLower`/
  `DonchianChannelUpper`). Ловушка `ADX(x, n)` обходится без одно-индикаторного конструктора: явный ADX —
  `ADX(+DI, -DI, adxBarCount)`, а из ряда DX — `MMA(DX(...), n)`.
* `ATRIndicator` остался строгим: явный ATR по-прежнему `ATR(TR(), n)`; добавлен `ATRIndicator(high, low, close, n)`,
  который строит `TRIndicator(h, l, c)` сам.
* Сознательные отказы: `SuperTrendIndicator`, `SuperTrendUpperBandIndicator`, `SuperTrendLowerBandIndicator` и
  `ParabolicSarIndicator` читают `Bar`ы напрямую (`getBarSeries().getBar(i)`) и несут состояние от шага к шагу,
  поэтому явный вход требует переписывания ядра — формы не добавлены, ограничения описаны в `EXPRESSION_GUIDE.md`.
* У `IntraDayMomentumIndexIndicator` дескриптор тоже изменился: `OpenPrice`/`ClosePrice` стали полями, а два
  `SMAIndicator` — `transient`, то есть дети дескриптора — ценовые ряды, а не скользящие.
* `CMF` переведён на собственный цикл суммы «CLV × объём» (без `RunningTotalIndicator`), `AccumulationDistribution`
  и `ChaikinMoneyFlow` принимают `(clv, volume)` без кастов; геттеры `AroonOscillatorIndicator` сужены до
  `Indicator<Num>`.
* Реестр: ручные формы добавляются **вторым проходом** — `BuiltinFunctions.registerExplicitInputForms(REGISTRY)`
  после автоскана, иначе `registerIfAbsent` блокирует имя за авто-записью. Формы, которые автоскан даёт сам,
  вручную не регистрируются: `ROCV(x, n)`, `RelativeVolumeStandardDeviation(x, n)`, `ChaikinOscillator(x, n, n)`,
  `PVO(x)`, `PVO(x, n, n)`, `DonchianChannelUpper/Lower(x, n)`, `IchimokuSenkouSpanB(x, n)`,
  `IchimokuChikouSpan(x, n)`.
* Попутно закрыты три дефекта сериализации/чисел, всплывшие на round-trip: `ChopIndicator` бросал
  `NumberFormatException` (`DecimalNum`) на индексах ниже прогрева — теперь `NaN`; `PPOIndicator` (и `PVO`) терял
  периоды при round-trip — периоды стали полями, EMA — `transient`; `AroonUp/AroonDownIndicator` при round-trip
  оборачивали своё окно экстремумов само в себя — `HighestValueIndicator`/`LowestValueIndicator` помечены
  `transient`.
* Тесты: в ~24 затронутых `*IndicatorTest` — общий шаблон (8 баров с различными OHLCV через
  `MockBarSeriesBuilder.barBuilder()`), делегирование `(BarSeries, ...)` → `(Indicator<Num>, ...)`, равенство
  `getCountOfUnstableBars()`, `assertIndicatorNotEquals` на подмене источника (подбирается по инвариантности
  класса: `product(x, 2)` для объёмных осцилляторов, `sum(x, 1)`/`sum(x, 100)` там, где вход входит в отношение),
  и `TestUtils.assertJsonRoundTrip`. Прогон `ta4j-core`: **4664 теста, 0 failures, 0 errors, 0 skipped**; полная
  сборка `scripts/run-full-build-quiet.sh`: **5331 тест, 0 failures, 0 errors, 4 skipped** (4 — headless-GUI и
  benchmark-тесты `ta4j-examples`, пропускаются и на базе).

### Итог P4 (выполнено 2026-12-31)

* Срез языка: **280 имён → 383 формы** (+12 имён, +19 форм). Классы индикаторов не изменялись — всё сделано
  ручными `reg(...)` в `BuiltinFunctions.register`, имена свободны (автоскан эти классы не берёт: два
  `Indicator`-параметра либо `double`/`Number`).
* B1 закрыт: `Covariance(x, y, n)`, `Correlation(x, y, n)` (+ синоним `CorrelationCoefficient` по имени класса),
  `PearsonCorrelation(x, y, n)`.
* B2 закрыт: `JMA(x, n)` (phase 50, power 2) и `JMA(x, n, phase, power)`; `KiJunV2(high, low, n)`;
  `NetMomentum(x, n, pivot)` и `NetMomentum(x, n, pivot, decay)` (`decay` ∈ (0, 1]);
  `BollingerPercentB(x, n[, k])`; `KeltnerUpper/Lower(x, n, k)` и `KeltnerUpper/Lower(x, n, atrN, k)` —
  множитель всегда последний, период ATR по умолчанию равен периоду EMA.
* Алиасы: `MACDHist(x)`, `MACDHist(x, signal)`, `MACDHist(x, signal, short, long)` =
  `Subtract(MACD(...), EMA(MACD(...), signal))`, сигнал по умолчанию 9; аргументы следуют порядку
  `MACDSignal(x, signal, short, long)`, чтобы `MACDHist(x, 3, 5, 10)` совпадал с `MACDSignal(x, 3, 5, 10)`.
  Из того же абзаца плана добавлен `BollingerMiddle(x, n)`; `StochK`/`StochD` не добавлялись (имена-двойники
  `StochasticOscillatorK/D` уже есть), `Chandelier(x, n, k)` — тоже: long и short это разные функции, а
  «дефолтной» стороны у пары нет.
* Константы по умолчанию вынесены в `DEFAULT_BOLLINGER_K`, `DEFAULT_MACD_SIGNAL`, `DEFAULT_JMA_PHASE`,
  `DEFAULT_JMA_POWER`; `multiplier(...)` (полосы Боллинджера) использует ту же константу.
* Домен `decay` нельзя выразить в `ArgumentKind`, поэтому `NetMomentum(x, n, k, k)` добавлен в
  `SPECIFIC_FORMS` теста сигнатур: зонд строит его как `NetMomentum(RSI(Close, 7), 7, 50, 0.9)`.
* Тесты: `Covariance(Close, Close, 5)` сверен с `Variance(Close, 5)` и `Correlation(Close, Close, 5) = 1`
  (то есть реально используются оба входа); каждая новая форма сравнена с прямой сборкой ta4j; `MACDHist` сравнен
  с `Subtract(MACD, MACDSignal)` и с прямой композицией; проверены отказы артностей
  (`MACDHist(Close, 9, 12)`, `KeltnerUpper(Close, 5)`, `Correlation(Close, 5)`).
* Прогон `ta4j-core`: **4672 теста, 0 failures, 0 errors, 0 skipped**; полная сборка:
  **5339 тестов, 0 failures, 0 errors, 4 skipped** (те же headless/benchmark-пропуски `ta4j-examples`).

### Итог P5 (выполнено 2026-12-31)

* Срез языка: **307 имён / 429 форм** (+27 имён, +46 форм к P4).
* Мост: `BoolAsNumberIndicator` (`indicators/helpers`) — `true → 1`, `false → 0`, нестабильный бар или `null` →
  `-1`; `NaN` не возвращается никогда, unstable равен unstable обёрнутого индикатора, обёрнутый индикатор доступен
  через `getBoolIndicator()`, публичные константы `TRUE`/`FALSE`/`UNKNOWN` — единственный источник кодировки
  для всего DSL.
* **Кодировка применена ко всему булеву слою языка** (решение пользователя, breaking): сравнения
  (`>`, `>=`, `<`, `<=`, `=`, `!=` и формы `A<op>B`, включая `A<>B`) дают `-1`, если хотя бы один операнд
  `NaN`; логика трёхзначная по Клини (`And`, `Or`, `Not`, `Xor`, `Nand`, `Nor`) — `And(0, -1) = 0`,
  `And(1, -1) = -1`, `Or(1, -1) = 1`, `Or(0, -1) = -1`, `Not(-1) = -1`. Ровно `-1` теперь читается как
  «неизвестно»; любое другое ненулевое число — как истина, то есть старые выражения на 1/0 не меняются.
  Реализация: `Truth` (`TRUE`/`FALSE`/`UNKNOWN`) + `compare`/`logic`/`foldLogic` вместо `foldTruth`/`truthOf`.
* `Mask(x)` — новая функция классической маски 1/0 (истина → 1, иначе 0): арифметика вида
  `condition * size` на прогреве иначе умножает на `-1`.
* Автоскан вместо 28 ручных `reg`: `isRegistrable` принимает классы с сигнальным типом `Boolean`,
  `toVariant` оборачивает их в `BoolAsNumberIndicator` (`booleanSignal`), и тот же `toVariant` отбраковывает
  индикатор-параметры, чей сигнальный тип не `Num` хелпер `indicatorArgumentOf` читает
  `getGenericParameterTypes`, а для параметра-подкласса — его собственный сигнальный тип). Благодаря этому
  `BooleanLogicIndicator`/`BooleanNotIndicator`/`BooleanTransformIndicator` в реестр не попали (логика уже есть
  операторами), а формы `ElliottProjection`/`ElliottInvalidationLevel` исчезли из среза (см. B5).
* Ручные формы (пороги, которые автоскан не связывает): `Doji(n, k)`, `Hammer/HangingMan/InvertedHammer/ShootingStar`
  (`()` и `(k, k)`), `BullishKicker/BearishKicker/DarkCloud/Piercing([k])`, `MorningStar/EveningStar([k, k])`,
  `ThreeWhiteSoldiers(n, k)`, `ThreeBlackCrows(n, k)`, `BullishMarubozu/BearishMarubozu` (`()` и `(n, k, k, k)`),
  `UpTrend/DownTrend` (`()`, `(n)`, `(n, k)`), `RenkoUp/RenkoDown/RenkoX(x, k[, n])` и
  `CrossesAbove(x, y)`/`CrossesBelow(x, y)`. Свечные паттерны читают `Bar`ы напрямую, поэтому формы с явным
  `x` у них нет — это тот же отказ, что `SuperTrend` и `ParabolicSar` из «Итог P3».
* Направления пересечений: `CrossIndicator(up, low)` истинен, когда `up` уходит ниже `low`, поэтому
  `CrossesAbove(x, y) = CrossIndicator(y, x)` и `CrossesBelow(x, y) = CrossIndicator(x, y)`.
* Отказ: `If(cond, then, else)` не добавлен — в языке нет трёхместного map-индикатора, а `Mask` закрывает
  основной сценарий арифметической маски. Кандидат на будущий цикл вместе с `Converges`/`Diverges` (B4).
* Тесты: `BoolAsNumberIndicatorTest` (9 методов × 2 фабрики чисел) — кодировка, `null`, прогрев, «никогда NaN»,
  unstable, JSON round-trip, делегирование; в `ExpressionIndicatorTest` (+6 методов) — таблица Клини, `Mask`,
  `NaN → -1` через `Unstable`, паттерны против прямых ta4j-классов, Renko и тренды,
  `CrossesAbove/CrossesBelow` против `CrossIndicator`, отказы артностей. Два старых теста (`mixedNotations`,
  `userExampleComputesComparisonOfSmoothedRsi`) переведены на новую семантику: на прогреве сравнение даёт `-1`,
  а не `0`.
* Тест-страж сигнатур: `UNBUILDABLE_FORMS` удалён — после того как скан перестал брать не-`Num`
  индикатор-параметры, каждая зарегистрированная форма компилируется, поэтому проверка «форма собирается»
  стала безусловной.
* Прогон `ta4j-core`: **4702 теста, 0 failures, 0 errors, 0 skipped**; полная сборка:
  **5369 тестов, 0 failures, 0 errors, 4 skipped** (те же headless/benchmark-пропуски `ta4j-examples`).

---

## 7. Принятые решения (2026-12-31)

1. **Совместимость — только добавление.** Канон «входной ряд первым» вводится как *дополнительная*
   арность: `ATR(14)` и `ATR(TR, 14)` действуют одновременно, `SuperTrend()`, `DonchianUpper(20)`,
   `IchimokuTenkanSen()` остаются валидными. Следствие: пункт 5.1 (перегрузка по арности в
   `FunctionRegistry`) — обязательное предусловие всего плана, без него P1–P3 невозможны.
   Все фазы обязаны иметь тесты на неизменность старых выражений.
2. **Multi-input вводится ручными обёртками.** `ADX`, `DX`, `±DI`, `AroonOscillator`, `MFI`, `VWAP`,
   `OBV`, `Chaikin*`, `NVI/PVI/PVO`, `ROCV`, `TimeSegmentedVolume`, `III`, Donchian, Ichimoku,
   `SuperTrend` + полосы, `ChandelierExit`, `Chop`, `MassIndex`, `ParabolicSar`,
   `IntraDayMomentumIndex` получают явные входы через `reg(...)` в `BuiltinFunctions` (A4 + A5,
   ~41 имя). Лимит автоскана «один индикатор-аргумент» (5.5) **не** снимается: многовходовые формы —
   только явные ручные обёртки, чтобы порядок аргументов оставался читаемым и документированным.
   Уточнение по факту P3: `SuperTrend` (+ полосы) и `ParabolicSar` явных входов не получили — эти три класса
   читают `Bar`ы напрямую и несут состояние от шага к шагу.
3. **Из расширений языка в этом цикле — только мост `Bool → Num`** (B3, фаза P5: свечные паттерны,
   `UpTrend/DownTrend`, `Renko*`, `CrossesAbove/CrossesBelow`).
4. **Вне объёма этого цикла:** keyword/enum-аргументы → pivot points и reversal (B4, 5 функций),
   именованные серии/мультитаймфрейм (5.6), типизированные промежуточные значения Elliott/ZigZag
   (B5, там же функции-сироты `ElliottProjection`/`ElliottInvalidationLevel`). Вернуться отдельными
   задачами.

### Что это меняет в объёме работ

* Реализуемый контур: P0 → P1 → P2 → P3 → P4 → P5 (оценка 7–9 дней).
* Пункт 5.5 (несколько индикатор-аргументов в автоскане) — не делаем, заменяется ручными обёртками.
* Фазы P6 (enum-аргументы) и P7 (типизированные значения) помечены «отложено» и в этот цикл не входят.
* После P5: явный вход есть у всех `Indicator<Num>`-функций, где он осмысленен; скрытых арностей не
  осталось; доступны Boolean-индикаторы и статистика двух рядов. Осознанный остаток: B4, B5.

---

## Приложение A. Как воспроизвести срез

Инвентаризация собрана из двух источников, оба — без изменения продукта:

1. `ExpressionIndicator.getFunctionNames()` (268 имён) + зондирование арностей через публичный
   `ExpressionIndicator.validate("NAME(1, 1, ...)", Map.of())` для k = 0..5.
   Замечание: `validate` проверяет только структуру/арность/имена, поэтому частичные арности
   (`MACD` 1 или 3, `SuperTrend` 0 или 2) видны как непрерывный диапазон — фактические ограничения
   возникают на компиляции.
2. Рефлексия по `ta4j-core/target/classes/org/ta4j/core/indicators/**`: для каждого класса — все публичные
   конструкторы, выбранный движком конструктор, производное имя, причина исключения
   (`NOT_NUM:<type>`, `ABSTRACT`, `NO_SUPPORTED_CTOR`, отсутствие регистрации).

Классификация «ряд явный/неявный» для built-in функций — по телам `reg(functions, ...)` в
`ExpressionIndicator.BuiltinFunctions`; для авто-функций — по ролям выбранного конструктора
(`S` = `BarSeries` → ряд неявный, `I` = `Indicator` → явный).
