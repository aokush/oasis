# Implementation Plan: Upgrade Dependencies, Java & Cleanup

**Branch**: `001-upgrade-dependencies-cleanup` | **Date**: 2026-12-13 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-upgrade-dependencies-cleanup/spec.md`

## Summary

Raise Oasis from Java 8 + 2017–2020-era dependencies to a supported
window (Java 21 minimum runtime, Java 25 primary LTS build JDK) with
every declared component at its latest stable version (snapshot in
research.md R-08), remove Travis CI in favor of a dual-JDK GitHub
Actions matrix, and strip IDE template/garbage text from sources —
without changing public API or behavior (contracts/public-api.md)
and without weakening the constitution's test-first, 100% coverage,
and zero-violation style gates. The one conditional fork is the sole
runtime dependency: spike FST 3.0.4-jdk17 on JDK 21/25 first; only on
verified failure replace it with JDK built-in serialization
(research.md R-02, spec clarification Q2), and if JDK serialization
fails the constrained-heap gate, try Apache Fury first, then Kryo
(2026-12-14 clarification).

## Technical Context

**Language/Version**: Java — primary build JDK 25 LTS (temurin),
bytecode `<release>21</release>`; supported runtime window
Java 21–25 (research.md R-01)

**Primary Dependencies**: Maven 3.10.2 via wrapper (R-07);
`org.junit.jupiter:junit-jupiter:6.1.3` + platform-suite/launcher
6.1.3 (test, R-03); runtime serializer `de.ruedigermoeller:fst`
3.0.4-jdk17 spike with JDK-serialization fallback, then Apache
Fury first / Kryo second if JDK fails constrained-heap (R-02,
2026-12-14);
`org.owasp:dependency-check-maven:13.1.0` build-only audit profile
(R-09); `org.sonatype.central:central-publishing-maven-plugin:0.12.0`
release-only, replacing dead nexus-staging (R-08)

**Storage**: Disk-backed segment stores under
`${java.io.tmpdir}/oasis-collection/<pid>/` (existing behavior,
temporary per-process storage; data-model.md)

**Testing**: JUnit Jupiter 6.1.3 via maven-surefire-plugin 3.7.0;
270-test pre-existing baseline preserved through migration (48
`@Test(expected=…)` → `assertThrows`, suite → `@Suite`) and
additional coverage tests; final Surefire total is 641 tests per JDK
with 0 failures/skipped (2026-12-14); JaCoCo
0.8.16 100% line+branch `check`; Checkstyle 14.5.0 via plugin 3.6.0
with ngeor rules 7.0.2 (R-03/R-05/R-06)

**Target Platform**: Library consumers on JVMs 21–25; CI on GitHub
Actions temurin [21, 25]; Maven Central publication via Central
Portal (release profile)

**Project Type**: Single-module Maven library (Java), published as
`io.github.aokush:oasis`

**Performance Goals**: No benchmark harness (spec clarification Q3);
acceptance proof is the existing large-entry/overflow tests passing
under a constrained heap (`-Xmx64m`) on JDK 21 and 25 (quickstart §4)

**Constraints**: Public API/behavior frozen except Java baseline
(major release, FR-013); constitution gates at full strength —
test-first, 100% line+branch coverage, zero style violations,
zero known CVSS ≥ 7.0 findings without dated exception (clarification
Q4; missing NVD key blocks merge — 2026-12-14); release version is
current 2.0.0-SNAPSHOT released as 2.0.0 (2026-12-14); text-only
cleanup, no identifier renames (FR-011)

**Scale/Scope**: 14 main + 3 test source files (~9,900 LOC);
1 pom (all lifecycle plugins pinned explicitly), 1 CI workflow,
`.travis.yml` removal; no new modules

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

Pre-design evaluation against constitution v1.0.0 (`AGENTS.md` gate
passed: 16 rules loaded, sha256 `9bc8968d…efa2c`):

| Principle | Verdict | Basis |
|---|---|---|
| I. Library-First & Public API Stability | PASS (major release) | API frozen (contracts/public-api.md); Java 8→21 baseline raise is breaking ⇒ designated major release with notes per FR-013, which Principle I expressly permits |
| II. Test-First (NON-NEGOTIABLE) | PASS | Quickstart §1 reproduces failure on old tree first; suite migrated without deleting/skipping/weakening (FR-006) |
| III. Complete Coverage (NON-NEGOTIABLE) | PASS | JaCoCo 0.8.16 default-lifecycle report + enforced 100% line/branch `check` (R-06); baseline measured before the check can pass |
| IV. Code Quality, Formatting & Style (NON-NEGOTIABLE) | PASS with one narrow justified suppression | Latest Checkstyle zero violations (R-05); sole planned suppression covers retained `finalize()` compatibility sites (R-04, Complexity Tracking) |
| V. Correctness, Resource Safety & Simplicity | PASS | Segment lifecycle/fina­lize behavior preserved; constrained-heap proof (Q3); simplest serializer fallback (JDK built-in) preferred over adding Kryo |
| Stewardship / Workflow / Governance | PASS | Minimal pinned deps; SemVer major designation; dual-JDK CI parity; dated-exception path for any unavoidable vuln/coverage item |

No unjustified gate violations. Phase 0 research proceeded.

### Post-design re-evaluation (after Phase 1)

Re-checked against research.md decisions, data-model.md, and both
contracts (including 2026-12-14 clarifications): all Principle
verdicts above stand unchanged. The R-02 serializer fallback, if
triggered, stays inside contracts/public-api.md (internal wire
format only; segment stores are per-process) and is still gated by
the constrained-heap tests and 100% coverage — no new gate
exposure. Fallback order if JDK serialization fails that gate:
Apache Fury first, then Kryo (2026-12-14). Note (post-analyze
2026-12-14): constitution Principle II's "JUnit 4 suite structure"
and Workflow's "CI … (JDK 8)" are literal wording this major
change supersedes — intent (suite structure under `src/test`, CI
parity blocking merge) is preserved by `@Suite` migration and the
[21,25] matrix, but a separate explicit constitution amendment
updating those two wordings is required before merge; it must not
be done silently inside this feature. The R-05 vendored-config
fallback, if triggered, preserves rule intent/severity, so
Principle IV's "configured rules are the single source of truth"
holds (the vendored file becomes that configured source). No
design element requires a constitution amendment.

## Project Structure

### Documentation (this feature)

```text
specs/001-upgrade-dependencies-cleanup/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/           # Phase 1 output (/speckit.plan command)
│   ├── public-api.md
│   └── build-contract.md
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
pom.xml                              # all pins, profiles (release/security-audit), no travis
.mvn/wrapper/ + mvnw                 # Maven 3.10.2 wrapper (added, R-07)
.github/workflows/maven.yml          # sole CI, temurin matrix [21, 25]
config/checkstyle/                   # ONLY if R-05 vendor fallback triggers
├── checkstyle.xml
└── suppressions.xml                 # narrow, justified suppressions (e.g. finalize sites)
dependency-check-suppressions.xml    # audit profile suppressions (R-09)
src/
├── main/java/io/github/aokush/oasis/
│   ├── OasisCollection.java / OasisList.java / OasisMap.java
│   ├── segmented/                   # list/map/hashmap + SegmentParitioner
│   └── util/Utilities.java
└── test/java/io/github/aokush/oasis/
    ├── AllTestsSuite.java           # → Jupiter @Suite
    ├── SegmentedOasisListTest.java  # 150 tests, migrated
    └── SegmentedOasisMapTest.java   # 120 tests, migrated
LEGACY REMOVED: .travis.yml
```

**Structure Decision**: Single-module Maven library layout as today —
no new modules or directory restructuring. New files are limited to
the Maven wrapper, the CI workflow rewrite, and two suppression
files; `config/checkstyle/` appears only on the R-05 fallback path.

## Complexity Tracking

> Fill ONLY if Constitution Check has violations that must be justified

| Violation | Why Needed | Simpler Alternative Rejected Because |
|---|---|---|
| Narrow Checkstyle/compiler suppression for retained `protected finalize()` overrides + explicit cleanup calls (R-04) | Overrides are protected API; removal/rename breaks subclasses (FR-004) and explicit destroy-path cleanup must stay synchronous | Cleaner migration changes abandonment semantics, is not required to run on 21/25 (FR-005), and its reachability paths cannot meet the 100% branch gate deterministically |
| Possible vendored `config/checkstyle/checkstyle.xml` (R-05 fallback, only if ngeor 7.0.2 config will not load on Checkstyle 14.5) | Latest Checkstyle is mandated; an unloadable upstream config leaves no style gate at all | Built-in Sun/Google configs silently change the project's style standard; staying on Checkstyle 8 violates "latest" and cannot parse modern Java |
