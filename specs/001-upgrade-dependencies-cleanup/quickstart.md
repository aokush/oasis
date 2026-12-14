# Quickstart Validation: Upgrade Dependencies, Java & Cleanup

Runnable checks proving the feature works end to end. See
contracts/build-contract.md for the target agreement and
contracts/public-api.md for the frozen API surface. Run from a clean
checkout on each JDK where noted; all commands use the wrapper.

## Prerequisites

- JDK 21 and JDK 25 (temurin or any OpenJDK build) installed.
- No system Maven required (wrapper provides Maven 3.10.2).
- Optional, for the audit check only: an NVD API key in `NVD_API_KEY`.

## 1. Baseline reproduction (before implementation changes)

With the pre-change tree, attempt the target build on JDK 25 and
record the failures (old super-POM plugins / FST 2.56 / JUnit 4);
these failures are the test-first evidence for the upgrade.

```bash
JAVA_HOME=<jdk25> ./mvnw -B package   # expect failure on the old tree
```

## 2. Build + full tests on both supported JDKs (SC-001, FR-006)

```bash
JAVA_HOME=<jdk21> ./mvnw -B clean package
JAVA_HOME=<jdk25> ./mvnw -B clean package
```

Expected: BUILD SUCCESS on both; Surefire reports 643 tests on each
JDK (the 270-test pre-change baseline preserved, plus coverage
additions), 0 failures, 0 skipped; Checkstyle runs during
`validate` with zero violations.

## 3. Coverage gate (SC-005, FR-007)

Covered by the default lifecycle above (JaCoCo agent → report →
check). Standalone verification:

```bash
JAVA_HOME=<jdk25> ./mvnw -B verify jacoco:report
# open target/site/jacoco/index.html
```

Expected: line and branch coverage 100% for `src/main` on both JDKs;
a drop below 100% fails the build at the JaCoCo `check` execution.

## 4. Constrained-heap no-OOM proof (SC-001, FR-006)

```bash
JAVA_HOME=<jdk25> ./mvnw -B test -DargLine="-Xmx64m" -Djacoco.skip=true
```

JaCoCo is skipped here because an explicit `argLine` replaces the
JaCoCo agent's `argLine`; the coverage gate is verified separately
in step 3.

Expected: large-entry/overflow tests pass under a 64 MB heap,
proving disk overflow (and the R-02 serializer outcome) still works
without loading the dataset into memory. If JDK serialization
fails this gate, try Apache Fury first, then Kryo (2026-12-14),
and re-run this check for the adopted serializer.

## 5. Vulnerability audit (SC-002, FR-002)

```bash
NVD_API_KEY=<key> ./mvnw -Psecurity-audit verify
```

Expected: scan completes, `target/dependency-check-report.html`
shows zero findings with CVSS ≥ 7.0 (or each such finding has a
dated exception + follow-up recorded in the Dependency Inventory);
build fails otherwise. A missing `NVD_API_KEY` blocks merge unless
a dated exception is recorded — the audit is never silently
skipped.

## 6. Travis removal + CI parity (SC-003, FR-008)

```bash
test ! -f .travis.yml
grep -ri travis pom.xml .github/   # expect: no matches
```

Expected: no Travis file/references; GitHub Actions matrix
[21, 25] green on push/PR with the same `./mvnw -B package` result.

## 7. Template-text cleanup (SC-004, FR-009–FR-011)

```bash
grep -rn "To change this license header\|choose Tools | Templates" src/
grep -rn "teh \|execpt" src/main/java src/test/java
```

Expected: zero matches in both searches; test results identical to
step 2 (cleanup changed no behavior — contracts/public-api.md).

## 8. API surface freeze (FR-004)

```bash
JAVA_HOME=<jdk25> ./mvnw -B package -DskipTests=false
javap -classpath target/classes io.github.aokush.oasis.segmented.SegmentedOasisCollection
```

Expected: public types/methods/constants as listed in
contracts/public-api.md, including contractual spellings
(`OJBECT_COUNT_IN_MEMORY`, `SegmentParitioner`).

## 9. Release notes draft — 2.0.0 (for PR description, T054/T065)

Oasis 2.0.0 is a major release. The Java baseline break: support for
Java versions older than 21 is dropped; the supported window is
Java 21–25 (bytecode `<release>21</release>`, built/tested on Temurin
21 and 25). Users on Java < 21 must upgrade their JDK before adopting
2.0.0; no source changes are required for Java 21+ users (public API
unchanged, contracts/public-api.md).

Highlights: Maven Wrapper 3.10.2; all build/test plugins pinned to
current stable versions; FST runtime dependency removed in favor of
JDK built-in serialization (no runtime dependencies; per-process
stores only); JUnit 6 (Jupiter); Checkstyle and JaCoCo 100%
line/branch gates enforced in the default build; OWASP
dependency-check `security-audit` profile (fail on CVSS >= 7);
Travis CI removed, GitHub Actions matrix [21, 25]; publishing via
Central Portal (`central-publishing-maven-plugin`) replaces the dead
OSSRH/nexus-staging endpoint. `-SNAPSHOT` is dropped from `pom.xml`
at the 2.0.0 release cut.

## 10. Constitution-compliance statement draft (for PR, T059/T066)

- API compatibility: public API frozen per contracts/public-api.md;
  only major-version-breaking change is the Java baseline (21–25),
  shipped as 2.0.0 with migration guidance in README and §9 above.
- Coverage: JaCoCo bundle LINE+BRANCH minimum 1.0 bound to `test`;
  643 tests per JDK, 0 failures/skipped (2026-12-14 JDK 25
  `-Psecurity-audit verify` run; JDK 21 package run green).
- Style: Checkstyle 0 violations over main+test sources; Javadoc
  clean; remaining javac unchecked warnings eliminated (T029/T060,
  JDK 21+25 `-Xlint:unchecked` zero on touched files).
- Vulnerability/license: `security-audit` run 2026-12-14 —
  `target/dependency-check-report.html`, 0 found / 0 suppressed,
  zero CVSS >= 7.0; per-component licenses recorded in research.md
  R-08 (T063). Attach `target/site/jacoco/index.html` and
  `target/dependency-check-report.html` to the PR.
- Tests never deleted, skipped, or weakened; gates not lowered.

## 11. Historical baseline evidence pack (T001/T006/T018/T019/T045/T067)

Reconstructed 2026-12-14 from the pre-change tree (`origin/master`
b63901b) in a detached worktree, since the baselines predate the
upgrade commits:

- T001 (JDK 25, system `mvn`, no wrapper): `mvn -B package` ->
  BUILD FAILURE, 270 tests run, **97 errors** (56 map + 41 list),
  root cause `InaccessibleObjectException` from FST 2.56 on JDK 25
  (`module java.base does not "opens java.lang"`).
- T006 (`javap` snapshot): public/protected signatures of the 9
  public types in contracts/public-api.md captured pre-change and
  re-captured post-change on JDK 25: **identical** (sha256 of the
  signature listing `87f757aa...c3b2` both sides).
- T018: `@Test(expected=…)` inventory pre-change = **48 sites**
  (SegmentedOasisListTest 11 + SegmentedOasisMapTest 37), all
  migrated to `assertThrows` in T026.
- T019 (JaCoCo baseline): pre-change tree cannot run on JDK 25
  (T001), so measured era-appropriately — JDK 8, original `jacoco`
  profile, 270 tests green: **59% instruction** (3,026 missed of
  7,509), **48% branch** (457 missed of 894). The 100% gate was
  enabled only after coverage suites closed this gap.
- T045 (template inventory): NetBeans template blocks in 10 files —
  main: OasisCollection, OasisList, OasisMap, SegmentContext,
  SegmentedOasisCollection, SegmentedOasisMap, Utilities; test:
  AllTestsSuite, SegmentedOasisListTest, SegmentedOasisMapTest —
  plus 2 commented-out `// @Ignore` lines (one per test class).
  All removed; final greps zero (§7).
- T023/T024 (conditional Fury/Kryo spikes): **not triggered** — JDK
  serialization passes the constrained-heap gate (T035): the full suite
  green under `-Xmx64m` on JDK 25 (2026-12-14 rerun).
