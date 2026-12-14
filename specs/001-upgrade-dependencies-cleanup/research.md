# Research: Upgrade Dependencies, Java & Cleanup

**Feature**: 001-upgrade-dependencies-cleanup
**Date**: 2026-12-13 (version snapshot; re-verify "latest stable" at
implementation start per spec FR-001)
**Spec**: [spec.md](spec.md) (incl. 2026-12-13 clarifications)

All Technical Context unknowns are resolved below. Version numbers are
the latest stable releases found on Maven Central / upstream release
pages as of 2026-12-13; implementation tasks re-run the inventory
check before pinning.

## R-01 Java window build mechanics (21 minimum / 25 primary)

- **Decision**: Build with JDK 25 as primary, compile with
  `<release>21</release>` (maven-compiler-plugin 3.16.0) so emitted
  bytecode targets Java 21. CI (temurin) runs the full build on both
  JDK 21 and JDK 25, blocking on either. Local environment already
  provides both JDKs (21.0.x at `/usr/lib/jvm/java-21-openjdk-amd64`
  and 25.0.5.1 at `/usr/lib/jvm/java-25-openjdk-amd64`).
- **Rationale**: Satisfies both clarifications at once — latest LTS
  (25) is the development/primary JDK, while Java 21 remains a real,
  CI-verified runtime floor. `<release>` (not source/target) also
  rejects accidental use of post-21 APIs at compile time on both JDKs.
- **Alternatives considered**: `<release>25</release>` — rejected:
  silently drops the confirmed Java 21 support. Multi-release JAR —
  rejected: unjustified complexity (Constitution Principle V);
  supported-window code is plain Java 21 API level.

## R-02 Sole runtime dependency: FST

- **Decision**: Two-step compatibility spike at implementation start.
  Step 1: try latest FST `de.ruedigermoeller:fst:3.0.4-jdk17`
  (2022-10-31, latest on Central) on JDK 21 and 25 with the existing
  suite unchanged. Step 2 (only on verified failure, per spec
  clarification Q2): replace FST with JDK built-in serialization
  (`ObjectOutputStream`/`ObjectInputStream`) at the six existing
  segment read/write call sites (2 per segmented class), preserving
  public behavior; the constrained-heap tests (FR-006) are the
  acceptance proof for the size/performance delta. Step 3
  (2026-12-14 clarification, only if JDK serialization fails the
  constrained-heap gate): try Apache Fury first, then Kryo, each
  preserving public behavior and proven by the same gate; spike
  pass requires suite green on JDK 21+25 with no unexplained
  warnings or module-access failures.
- **Rationale**: FST 2.56 (current) targets Java 8; FST 3.x requires
  the removed `jdk.incubator.foreign` module on its documented path
  and upstream reports record/newer-JDK friction, while its core
  object-stream classes may still load since the incubator use is
  confined to off-heap struct features Oasis does not use. Only a
  spike on 21+25 settles it. Per 2026-12-14 clarification, if JDK
  serialization fails the constrained-heap gate, Apache Fury is
  tried first and Kryo second (each as a spike on 21+25 with the
  same gate). JDK serialization is the zero-new-
  dependency fallback (Constitution: minimal runtime dependencies),
  already used alongside FST elsewhere in tests.
- **Alternatives considered**: Kryo 5.6.2 (`com.esotericsoftware:kryo`)
  — maintained but adds a runtime dependency and registration/
  instantiation semantics to prove; per 2026-12-14 clarification
  Kryo is the second fallback (after Apache Fury) if JDK
  serialization fails the constrained-heap gate. Apache Fury is
  tried first in that case. Keeping FST 2.56 — rejected by
  spec/constitution (latest-version + vulnerability bars).
- **Implementation outcome (2026-12-14)**: The FST 3.0.4-jdk17 spike
  failed on JDK 25 with `InaccessibleObjectException` (97/270 tests
  error), so FST was removed and JDK serialization was adopted at the
  six segment call sites. The suite passes on JDK 21 and 25 and under
  the constrained-heap gate, so the Fury/Kryo fallbacks were not
  needed.

## R-03 Test framework: JUnit 4 → JUnit 6

- **Decision**: `org.junit.jupiter:junit-jupiter:6.1.3` (latest stable,
  2026-08-07) test-scoped, plus aligned
  `org.junit.platform:junit-platform-suite:6.1.3` and
  `org.junit.platform:junit-platform-launcher:6.1.3` test-scoped.
  Mechanical migration only: `org.junit.Test` →
  `org.junit.jupiter.api.Test`; static `org.junit.Assert.*` →
  `org.junit.jupiter.api.Assertions.*` (message-parameter-last
  variants reviewed); 48 × `@Test(expected = …)` →
  `assertThrows(...)` around only the throwing call; JUnit 4
  `@RunWith(Suite.class)` suite → Jupiter `@Suite` class
  (`junit-platform-suite`); `@AfterClass` → `@AfterAll`. Test intent
  preserved (FR-006); implementation added coverage tests beyond the
  270-test baseline, so passing is measured by the Surefire
  "Tests run" count per JDK (643 total; 0 failures, 0 skipped).
- **Rationale**: JUnit 6.1.3 is the current GA line; 5.14.x remains
  published but is no longer "latest". Jupiter/JUnit 6 supports the
  Java 21 floor. The suite class needs the platform-suite artifact,
  which the aggregate `junit-jupiter` dependency does not include.
- **Alternatives considered**: Staying on JUnit 5.14.x — rejected as
  not latest. Keeping JUnit 4 via Vintage — rejected: Vintage is a
  deprecated bridge in JUnit 6 and the point of the change is latest.

## R-04 `finalize()` on Java 21/25

- **Decision**: Retain the three `protected finalize()` overrides and
  their three explicit `finalize()` cleanup calls unchanged in
  behavior; fix only deprecation-for-removal compiler warnings by
  narrowing suppression to those sites with written justification.
- **Rationale**: Finalization is deprecated for removal (JEP 421)
  but remains operational by default on JDK 21 and 25. The overrides
  are protected API that subclasses may invoke/rely on — renaming or
  removing them violates FR-004/FR-011, and an explicit cleanup
  invocation (not just JVM finalization) is part of destroy paths.
  A `Cleaner`-based rewrite is not strictly required to run on
  21/25 (FR-005) and cannot be tested deterministically for the
  abandonment path at 100% branch coverage.
- **Alternatives considered**: Migrate to `java.lang.Cleaner` —
  rejected for this feature (API/behavior risk, untestable
  reachability paths); recorded as a separate follow-up. Removing
  overrides — rejected (breaking protected API, leaks on abandon).

## R-05 Style gate: Checkstyle latest + ngeor rules

- **Decision**: `maven-checkstyle-plugin:3.6.0` bound to `validate`
  (goal `check`, including test sources — replacing the current
  Travis-profile-only binding), with plugin dependency overrides:
  `com.puppycrawl.tools:checkstyle:14.5.0` (latest, 2026-11-29) and
  `com.github.ngeor:checkstyle-rules:7.0.2` (latest on Central,
  2025-11-15; its config already uses the post-8.24 module layout,
  e.g. `LineLength` under `Checker`). If the 7.0.2 config fails to
  load on Checkstyle 14, vendor it to `config/checkstyle/checkstyle.xml`
  and migrate only renamed/moved modules and properties, preserving
  rule intent and severity; `config/checkstyle/suppressions.xml`
  (optional per the config) carries justified narrow suppressions
  (starting with R-04 finalize sites if the loaded rules flag them).
- **Rationale**: Keeps the constitution's single-source-of-truth rule
  (configured rules in the build) while reaching latest tooling.
  Try-then-vendor avoids needless duplication if upstream config loads.
- **Alternatives considered**: Sun/Google built-in configs — rejected:
  silently changes the project's style standard. Keeping Checkstyle
  8.29 — rejected (not latest; Java 21/25 grammar unsupported).

## R-06 Coverage gate: JaCoCo lifecycle + enforced check

- **Decision**: `jacoco-maven-plugin:0.8.16` (officially supports
  Java 27 class files; covers 21/25 bytecode) with default lifecycle
  executions (`prepare-agent` at `validate`, `report` at `test`) on
  every build — replacing the `env.TRAVIS`-activated profile and the
  documented manual `-Pjacoco` invocation. Add a `check` execution
  enforcing bundle LINE and BRANCH covered-ratio of 1.0 (with only
  narrow, justified exclusions if the baseline measurement proves
  any unavoidable).
- **Rationale**: JaCoCo ≥0.8.14 is required for Java 25 class files;
  0.8.16 is latest stable. A lifecycle `check` turns Constitution
  Principle III from a report reviewers must read into a build gate.
  Implementation first measures the baseline report, then closes
  gaps test-first before the `check` execution can pass.
- **Alternatives considered**: Report-only (current posture) —
  rejected: unenforced, and Travis-coupled. Codecov/Coveralls upload
  — rejected: dead Travis-era reporting; coverage evidence is the
  local/CI report artifact + gate.

## R-07 Maven + lifecycle plugin pins

- **Decision**: Add the Maven Wrapper pinned to Maven 3.10.2 (latest
  stable, 2026-11-22) generated via one-off
  `org.apache.maven.wrapper:maven-wrapper-plugin:3.3.4` (not retained
  as a lifecycle plugin). Pin lifecycle plugins in `pluginManagement`
  at latest stable: compiler 3.16.0, surefire 3.7.0, jar 3.5.1,
  resources 3.5.0, clean 3.5.0, install 3.1.4, deploy 3.1.4,
  source 3.4.0, javadoc 3.12.0, gpg 3.2.8. CI and quickstart invoke
  `./mvnw`.
- **Rationale**: The pom currently inherits decade-old super-POM
  defaults (e.g. compiler 3.1-era) that vary by local Maven install;
  "latest dependencies" must include these declared-by-inheritance
  pins, and the wrapper makes the build reproducible everywhere.
- **Alternatives considered**: Continue with runner/local Maven —
  rejected: unpinned, non-reproducible "latest". Maven 3.9.16 —
  rejected: superseded by stable 3.10.x.

## R-08 Component disposition inventory (current → target)

- **Decision**: Apply this table; implementation re-verifies each
  "latest stable" at start (FR-001) and records final dispositions
  in the PR (data-model.md Dependency Inventory). If re-verification
  finds a newer stable than this snapshot, update every affected
  pin consistently (pom, tasks, R-08) before proceeding — the
  snapshot never wins over a verified newer stable.
- **Rationale**: Single auditable mapping from the current pom/CI to
  final state, including removals.
- **Alternatives considered**: n/a (inventory, not a choice).

| Component | Current | Target / disposition | License | Max known severity | Verified at |
|---|---|---|
| `de.ruedigermoeller:fst` (runtime) | 2.56 | Spike 3.0.4-jdk17; on verified failure remove, JDK serialization, then Apache Fury first / Kryo second if JDK fails constrained-heap gate (R-02, 2026-12-14) | Apache-2.0 | none | 2026-12-14 |
| `junit:junit` (test) | 4.13.1 | `org.junit.jupiter:junit-jupiter` 6.1.3 + platform-suite/launcher 6.1.3, test scope (R-03) | Eclipse Public License v2.0 | none | 2026-12-14 |
| maven-compiler-plugin | super-POM default | 3.16.0, `<release>21</release>` | Apache-2.0 | none | 2026-12-14 |
| maven-surefire-plugin | super-POM default | 3.7.0 | Apache-2.0 | none | 2026-12-14 |
| maven-jar/resources/clean/install/deploy | super-POM defaults | 3.5.1 / 3.5.0 / 3.5.0 / 3.1.4 / 3.1.4 (pluginManagement) | Apache-2.0 | none | 2026-12-14 |
| maven-checkstyle-plugin + deps | 3.0.0 / checkstyle 8.29 / ngeor 1.1.0 | 3.6.0 / checkstyle 14.5.0 / ngeor 7.0.2, vendor fallback (R-05) | Apache-2.0 (plugin); LGPL-2.1-or-later (checkstyle library) | none | 2026-12-14 |
| jacoco-maven-plugin | 0.8.1 (Travis profile) | 0.8.16 default lifecycle + 100% check (R-06) | EPL-2.0 | none | 2026-12-14 |
| maven-javadoc-plugin | 3.0.0 (release profile) | 3.12.0 | Apache-2.0 | none | 2026-12-14 |
| maven-source-plugin | 3.0.1 (release profile) | 3.4.0 | Apache-2.0 | none | 2026-12-14 |
| maven-gpg-plugin | 1.6 (release profile) | 3.2.8 | Apache-2.0 | none | 2026-12-14 |
| nexus-staging-maven-plugin | 1.6.8, dead OSSRH endpoint | **Removed** → `org.sonatype.central:central-publishing-maven-plugin:0.12.0` (extensions, `publishingServerId=central`, auto-publish per Central Portal namespace config) | Eclipse Public License (removed); Apache-2.0 (replacement) | none | 2026-12-14 |
| coveralls-maven-plugin + `travis` profile | 4.3.0 | **Removed** with `.travis.yml` (R-10) | MIT (removed) | none | 2026-12-14 |
| Maven itself | unpinned local/runner | Wrapper 3.10.2 (R-07) | Apache-2.0 | none | 2026-12-14 |
| `org.owasp:dependency-check-maven` | — | 13.1.0, new `security-audit` profile only (R-09) | Apache-2.0 | none | 2026-12-14 |
| GitHub Actions | checkout@v2, setup-java@v1 (JDK 8) | checkout@v6, setup-java@v5, temurin matrix [21, 25] (R-10) | MIT (both actions) | none | 2026-12-14 |
License, max-known-severity, and verified-at fields completed 2026-12-14 (T063): licenses verified against each component POM (local Maven repository parent-POM chain); severity from the 2026-12-14 `security-audit` run (`target/dependency-check-report.html`: 0 vulnerabilities found, 0 suppressed; `failBuildOnCVSS=7` gate green), hence `none` for every row.


## R-09 Vulnerability gate tooling

- **Decision**: `org.owasp:dependency-check-maven:13.1.0` in a
  dedicated `security-audit` profile (goal `check` at `verify`,
  `failBuildOnCVSS=7` — high+critical block, matching spec Q4),
  HTML+JSON reports to `target/`, empty-with-comments
  `dependency-check-suppressions.xml` wired via `suppressionFiles`,
  NVD API key taken from environment (`NVD_API_KEY` →
  `nvd.api.key`; CI secret). Run locally/CI before merge and for
  releases; it is not part of the default `mvn -B package` build.
  Per 2026-12-14 clarification, a missing NVD key blocks merge
  (key from CI secret or local env) unless a dated exception with
  tracked follow-up is recorded; the audit is never silently
  skipped.
- **Rationale**: 13.1.0 was the latest stable at implementation-start
  re-verification (2026-12-14), Java 11+,
  Maven-native, and threshold-expressible. A profile keeps the main
  build fast/free of NVD-key requirements while making the scan a
  named, runnable merge gate with evidence artifacts.
- **Alternatives considered**: Default-lifecycle binding — rejected:
  slows every build, fails keyless local builds on NVD rate limits.
  Dependabot alerts alone — rejected as sole evidence: findings live
  outside the build and Dependabot's fix PRs don't prove the merged
  tree is clean. (Dependabot config may be added opportunistically;
  it is not the gate.)

## R-10 CI: Travis removal + GitHub Actions matrix

- **Decision**: Delete `.travis.yml`, the pom `travis` profile, the
  `env.TRAVIS` activation of the old jacoco profile, and the
  coveralls plugin; rewrite `.github/workflows/maven.yml` as the sole
  CI: `actions/checkout@v6`, `actions/setup-java@v5`
  (distribution temurin, `cache: maven`), matrix `java: [21, 25]`,
  `./mvnw -B package` plus the JaCoCo gate (default lifecycle) and
  the `security-audit` profile step (with NVD secret when present).
  Trigger: push/PR to the default branch.
- **Rationale**: setup-java's own guidance points production
  workflows at `@v5` (v6 was still pre-production on upstream main
  branch guidance), checkout `@v6` is the current stable major;
  setup-java@v5 also supplies the Maven dependency caching the old
  workflow lacked. Matrix [21, 25] implements clarification Q5.
- **Alternatives considered**: setup-java `@v6` — re-verify at
  implementation start; adopt if upstream marks it production-stable.
  Keeping a coverage-upload step (Coveralls/Codecov action) —
  rejected: Travis-era dependency (FR-008), gate is in-build (R-06).

## R-11 Source cleanup inventory definition

- **Decision**: Cleanup targets, searched across `src/main` and
  `src/test`: (a) NetBeans template comment blocks ("To change this
  license header…", "To change this template file…", empty
  `@author` javadoc scaffolds) — present in 10 of 14 files;
  (b) commented-out `@Ignore` lines (2); (c) comment misspellings
  inventoried during implementation ("teh", "execpt", and any found
  by review pass). Replace template headers with nothing (project is
  MIT-licensed in `LICENSE`; no per-file header convention exists in
  the remaining files). No identifier renames — including the public
  misspellings `SimpleSegmentParitioner` (package-private) and
  `OJBECT_COUNT_IN_MEMORY` (public constant), which stay exactly as-is.
- **Rationale**: Matches FR-009–FR-011: text-only, behavior/API
  untouched; test suite identical before/after proves it.
- **Alternatives considered**: Adding a uniform license header to
  every file — rejected: invents a convention the project never had
  and adds churn; `LICENSE` at root is authoritative.
