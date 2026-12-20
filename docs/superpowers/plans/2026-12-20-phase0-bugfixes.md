# Phase 0 Bugfixes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix the three bugs in issue #11 in the main calculator (`ConditionCalculation`, `WRCRRule`).

**Architecture:** Minimal, local fixes. The danger-range loop records the values it actually iterated (like every other section already does with `ronList`) and prints from that list. Rule tables are verified against the averaging property they encode.

**Tech Stack:** Java 21, JUnit 5 (jupiter 5.13), Maven.

**Spec:** GitHub issue #11 (https://github.com/zhengye1/ConditionCalculator/issues/11); roadmap in #12.

## Global Constraints

- Branch: `feature/live-commentary` (from `master`). Do not touch `FormulaConditionCalculation` — the formula-battle copy of the danger bug is fixed separately on `feature/formula-battle`.
- Output strings stay Simplified Chinese, same wording as today (`会丢晋级资格`, `以上`, `以下`, `对X放铳\t`).
- Commit messages: `fix: <简体中文>` + `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Build/test command (Maven is not on PATH; JDK 8 is the default `JAVA_HOME`):
  ```bash
  JAVA_HOME="C:\Program Files\Java\jdk-21" "/c/Program Files/JetBrains/IntelliJ IDEA 2025.3.1.1/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" -q test
  ```
  Single class: append `-Dtest=<ClassName>`.

## Review Focus

1. Danger range when the **winner is the dealer** (`dealerRonArr`, 11600 skipped) — must be aligned too. Test in Task 1 (`南点北`).
2. Danger range with **kiriage off** (nothing skipped) must not regress. Test in Task 1.
3. **Isolated single danger value** in the middle of the list prints just the value. Test in Task 1 (`printDealInDangerRange` direct).
4. **Danger range reaching the last entry** (4倍役满) prints `X以上`, never `…以下`. Covered by the Task 1 scenario assertions.
5. **Other rules' tie patterns** (WRC) — the averaging test in Task 2 runs over WRC too so a copy-paste error there is caught.

---

### Task 1: Align danger range with the iterated values

**Files:**
- Modify: `src/main/java/ConditionCalculation.java` (`calcDangerByOthersDealIn` ~L250-300, `printDealInDangerRange` ~L666-689)
- Test: `src/test/java/DangerRangeTest.java` (create)

**Interfaces:**
- Produces: `static void printDealInDangerRange(StringBuilder results, List<Integer> ronList, int start, int end, boolean isDealer, String loserName, String winnerName)` — package-private (was `private`, took `int[]`).

Shared fixture (WRC-R, dealer index 3, `myIdx` 0, goal 1, kyotaku 0, honba 0):
```java
Double[] starting = {135.4, 88.0, 102.3, 30.0};
Integer[] score   = {34800, 22100, 33600, 29500};
String[] names    = {"东", "南", "西", "北"};
```

- [ ] **Step 1: Write the failing tests**

```java
@Test void dangerRangeAlignedWithKiriage() {
    String out = ConditionCalculation.calcDangerByOthersDealIn(starting, score, 0, 0, 0, 1, new WRCRRule(), names, true, 3);
    assertTrue(out.contains("南点西\t16000以上会丢晋级资格\n"), out);
    assertTrue(out.contains("南点北\t2倍役满以上会丢晋级资格\n"), out);
    assertFalse(out.contains("南点西\t12000"), out);
}
@Test void dangerRangeAlignedWithoutKiriage() {
    String out = ConditionCalculation.calcDangerByOthersDealIn(starting, score, 0, 0, 0, 1, new WRCRRule(), names, false, 3);
    assertTrue(out.contains("南点西\t16000以上会丢晋级资格\n"), out);
    assertTrue(out.contains("南点北\t2倍役满以上会丢晋级资格\n"), out);
}
@Test void printDangerRangeFormats() {
    List<Integer> list = List.of(1000, 2000, 3000, 4000);
    assertEquals("A点B\t2000会丢晋级资格\n",          print(list, 1, 1)); // isolated middle value
    assertEquals("A点B\t3000以上会丢晋级资格\n",      print(list, 2, 3)); // reaches last
    assertEquals("A点B\t2000以下会丢晋级资格\n",      print(list, 0, 1)); // from first
    assertEquals("A点B\t2000以上3000以下会丢晋级资格\n", print(list, 1, 2));
}
// helper: print(list, s, e) -> new StringBuilder, call printDealInDangerRange(sb, list, s, e, false, "A", "B"), return sb.toString()
```

- [ ] **Step 2: Run to verify they fail**

Run: build command with `-Dtest=DangerRangeTest`. Expected: compile error (`printDealInDangerRange` private / takes `int[]`), and after making it visible, the scenario asserts FAIL showing `南点西	12000以上3倍役满以下…`.

- [ ] **Step 3: Implement**

In `calcDangerByOthersDealIn`, build a `List<Integer> ronList` alongside `loseDanger` (add each `ron` that is not skipped) and pass `ronList` to `printDealInDangerRange`. Change `printDealInDangerRange` to take `List<Integer>` and produce exactly the four formats in the test: `start == end` and not last → value only; `end == last` → `start以上`; `start == 0` → `end以下`; otherwise `start以上end以下`.

- [ ] **Step 4: Run full suite** — build command. Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/ConditionCalculation.java src/test/java/DangerRangeTest.java
git commit -m "fix: 危险区间点数错位一格及单点显示 (#11)"
```

---

### Task 2: Fix WRC-R `"2020"` uma

**Files:**
- Modify: `src/main/java/WRCRRule.java:11`
- Test: `src/test/java/UmaTableTest.java` (create)

- [ ] **Step 1: Write the failing test**

`umaTablesAreSplitAverages` — for `new WRCRule()` and `new WRCRRule()`, for every key of `rule.patterns`: take the base uma `rule.getUma("1111")`, walk the pattern digits (count of players at ranks 1..4), and for each tie group of size k starting at rank r assert every one of those k entries equals the mean of base[r-1 .. r-1+k-1] (delta 1e-9). Also assert directly:
```java
assertArrayEquals(new double[]{20, 20, -20, -20}, new WRCRRule().getUma("2020"), 1e-9);
```

- [ ] **Step 2: Run** `-Dtest=UmaTableTest`. Expected: FAIL on WRCRRule `2020` (`10.0` vs `20.0`); WRC passes.

- [ ] **Step 3: Implement** — `WRCRRule` `"2020"` → `{20, 20, -20, -20}`.

- [ ] **Step 4: Run full suite.** Expected: all PASS.

- [ ] **Step 5: Commit** — `git commit -m "fix: WRC-R 2020 马点平分错误 (#11)"`

---

### Task 3: Deal-in yakuman label uses the winner's dealer status

**Files:**
- Modify: `src/main/java/ConditionCalculation.java` (call sites of `printDealinRange` ~L155 and ~L161)
- Test: `src/test/java/DealInLabelTest.java` (create)

- [ ] **Step 1: Write the failing test**

```java
@Test void dealInToDealerShowsYakumanName() {
    Double[] starting = {80.0, 0.0, 0.0, 0.0};
    Integer[] score = {25000, 25000, 25000, 25000};
    String out = ConditionCalculation.calculateCondition(starting, score, 0, 0, 0, 3, new WRCRRule(),
            new String[]{"东", "南", "西", "北"}, false, 3);
    assertTrue(out.contains("对北放铳\t役满以下\n"), out);
    assertFalse(out.contains("对北放铳\t48000"), out);
}
```

- [ ] **Step 2: Run** `-Dtest=DealInLabelTest`. Expected: FAIL, output contains `对北放铳	48000以下`.

- [ ] **Step 3: Implement** — pass `dealToDealer` instead of `isDealer` to both `printDealinRange` calls in the 放铳 section.

- [ ] **Step 4: Run full suite.** Expected: all PASS.

- [ ] **Step 5: Commit** — `git commit -m "fix: 放铳条件役满名称按和牌方是否亲家显示 (#11)"`
