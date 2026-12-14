# Tasks: Upgrade Dependencies, Java & Cleanup

**Input**: Design documents from `specs/001-upgrade-dependencies-cleanup/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Included — required by FR-006/FR-007 and constitution Principles II–IV. Observe failing baseline first; never delete, skip, or weaken tests. Pass = 643 Surefire tests per JDK (270-test baseline preserved within the total), 0 failures/skipped (2026-12-14).

**Organization**: Grouped by user story (US1=P1, US2=P2, US3=P3), independently testable. Single-module Maven library.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: parallelizable (different files, no incomplete dependencies)
- **[Story]**: US1/US2/US3 only in story phases; Setup/Foundational/Polish have none
- Constrained fields cite `data-model.md` as `Entity.field` in the implementing task

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Reproduce failure test-first and freeze inventory/API/test-count baselines before ANY change.

- [x] T001 On the untouched pre-change tree (system `mvn`, no wrapper yet), run JDK 25 build (`JAVA_HOME=<jdk25> mvn -B package`), record failures as test-first evidence in `specs/001-upgrade-dependencies-cleanup/quickstart.md` §1
- [x] T002 [P] Verify JDK 21 and JDK 25 installed; record paths in `specs/001-upgrade-dependencies-cleanup/research.md` R-01
- [x] T003 Build Dependency Inventory from `pom.xml` + `.github/workflows/maven.yml`, citing `data-model.md` `DependencyInventory.Component`, `DependencyInventory.Current version`, `DependencyInventory.License`, `DependencyInventory.Verified at`; store in PR description, update R-08 in `specs/001-upgrade-dependencies-cleanup/research.md`
- [x] T004 Re-verify latest stable at implementation start per `data-model.md` `DependencyInventory.Target version` + `DependencyInventory.Disposition`; if newer than research snapshot, update ALL affected pins consistently in `pom.xml`, `research.md` R-08, and later tasks before proceeding
- [x] T005 Confirm sole `runtime` record per `data-model.md` `DependencyInventory.Scope` (only FST or its replacement) in `pom.xml`
- [x] T006 Capture pre-change public API snapshot (`javap`) for types in `src/main/java/io/github/aokush/oasis/` against `contracts/public-api.md`; save in PR for T038
- [x] T007 Record pre-change Surefire "Tests run" count (passing baseline run, e.g. JDK 21/system `mvn`) and `@Test` annotation count in `specs/001-upgrade-dependencies-cleanup/quickstart.md` §2

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Build infrastructure configured report-only where gates cannot pass until US1 — enforcing `check` executions enable in T032/T030.

**⚠️ CRITICAL**: No user story begins until this phase completes.

- [x] T008 Add Maven Wrapper 3.10.2 (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`) via one-off `maven-wrapper-plugin:3.3.4` (R-07); verify `./mvnw -v`
- [x] T009 Pin lifecycle plugins in `pom.xml` `<pluginManagement>`: compiler 3.16.0, surefire 3.7.0, jar 3.5.1, resources 3.5.0, clean 3.5.0, install 3.1.4, deploy 3.1.4, source 3.4.0, javadoc 3.12.0, gpg 3.2.8 — or T004-verified newer stables, consistently (R-07)
- [x] T010 Set `<release>21</release>` in `pom.xml`, citing `data-model.md` `JavaBaseline.Minimum supported runtime`; remove `maven.compiler.source/target`
- [x] T011 Replace `nexus-staging-maven-plugin` with `org.sonatype.central:central-publishing-maven-plugin:0.12.0` in `release` profile of `pom.xml`, disposition `replaced` per `data-model.md` `DependencyInventory.Disposition`
- [x] T012 Upgrade `maven-source-plugin` 3.4.0 / `maven-gpg-plugin` 3.2.8 in `release` profile of `pom.xml`; keep javadoc 3.12.0 attach executions
- [x] T013 Add `security-audit` profile to `pom.xml` (`dependency-check-maven:13.1.0`, `failBuildOnCVSS=7`, key from `NVD_API_KEY`), citing `data-model.md` `DependencyInventory.Max known severity`; missing key blocks merge per `data-model.md` `CIConfiguration.Audit step` — never silently skip
- [x] T014 [P] Create `dependency-check-suppressions.xml` at repo root (empty-with-comments); wire `suppressionFiles` in `pom.xml`
- [x] T015 Configure JaCoCo 0.8.16 report-only in `pom.xml` (`prepare-agent`@validate, `report`@test — NO `check` yet; enabled T032, R-06)
- [x] T016 Configure Checkstyle plugin 3.6.0 + `checkstyle:14.5.0` + `ngeor:checkstyle-rules:7.0.2` in `pom.xml` report-mode (enforcing `check` enabled T030); if ngeor config won't load on 14.5, vendor to `config/checkstyle/checkstyle.xml` preserving intent/severity (R-05)
- [x] T017 Confirm release version is current `2.0.0-SNAPSHOT` for release as 2.0.0, citing `data-model.md` `JavaBaseline.Release version` + `JavaBaseline.Supported window`; note SNAPSHOT drop in T054 (`pom.xml`)

**Checkpoint**: Wrapper runs, pins/profiles configured, no source behavior changed, no gate yet expected to pass.

---

## Phase 3: User Story 1 - Build/run latest Java + latest dependencies (Priority: P1) 🎯 MVP

**Goal**: Green build JDK 25 primary / 21 minimum, all deps latest stable, API/behavior unchanged.

**Independent Test**: `./mvnw -B clean package` on JDK 21 + 25 — BUILD SUCCESS, Surefire count = T007 pre-change count, 0 skipped; `-Xmx64m` heap run passes (quickstart §§2,4).

### Tests for User Story 1 (first, observe fail) ⚠️

- [x] T018 [P] [US1] Inventory all 48 `@Test(expected=…)` sites in `src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java` + `SegmentedOasisMapTest.java` (migrated T026); list in PR
- [x] T019 [US1] Measure JaCoCo baseline (`target/site/jacoco/index.html`, JDK 25, T015 config); record uncovered lines/branches for `src/main/java/io/github/aokush/oasis/` in PR before enabling `check` (T032)

### Implementation for User Story 1

- [x] T020 [US1] FST Step-1 spike (R-02): set `fst:3.0.4-jdk17` in `pom.xml`, run suite unchanged on JDK 21+25. Pass = suite green both JDKs, zero unexplained warnings/module-access failures; record per-JDK evidence in `research.md` R-02
- [x] T021 [US1] Only on verified T020 failure: remove FST from `pom.xml`, citing `data-model.md` `DependencyInventory.Scope` + `DependencyInventory.Justification` + `DependencyInventory.Disposition` (`replaced`)
- [x] T022 [US1] Only if T021 fired: JDK `ObjectOutputStream/ObjectInputStream` at six segment call sites in `src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisList.java`, `SegmentedOasisMap.java`, `SegmentedHashOasisMap.java`, preserving round-trips per `data-model.md` `SegmentStore` invariants
- [x] T023 [US1] Only if T022 fails constrained-heap gate T035: spike Apache Fury at same six sites in `src/main/java/io/github/aokush/oasis/segmented/` (add Fury dep to `pom.xml` if adopted), same invariants/`SegmentStore` proof
- [x] T024 [US1] Only if T023 fails T035: spike Kryo 5.6.2 at same six sites in `src/main/java/io/github/aokush/oasis/segmented/` (add Kryo dep to `pom.xml` if adopted), same proof; if T020 passed, T025 keeps FST 3.0.4-jdk17 disposition `upgraded` per `data-model.md` `DependencyInventory.Disposition`
- [x] T025 [US1] Replace `junit:junit` with test-scoped `junit-jupiter:6.1.3` + `junit-platform-suite:6.1.3` + `junit-platform-launcher:6.1.3` in `pom.xml` (R-03)
- [x] T026 [US1] Migrate `SegmentedOasisListTest.java` + `SegmentedOasisMapTest.java` in `src/test/java/io/github/aokush/oasis/`: Jupiter `@Test`, `Assertions.*`, 48×`assertThrows`, `@AfterClass`→`@AfterAll`; preserve count/intent (FR-006)
- [x] T027 [P] [US1] Migrate `src/test/java/io/github/aokush/oasis/AllTestsSuite.java` to Jupiter `@Suite` (platform-suite)
- [x] T028 [US1] Retain three `protected finalize()` overrides + explicit calls in `src/main/java/io/github/aokush/oasis/segmented/` (R-04); suppress by mechanism: javac deprecation via compiler args in `pom.xml`, Checkstyle findings only via `config/checkstyle/suppressions.xml` (create if absent), each justified inline
- [x] T029 [US1] Fix all compiler warnings JDK 21/25 in `src/main/java/io/github/aokush/oasis/` + `src/test/java/io/github/aokush/oasis/` except T028 justified suppressions; label each a compatibility fix in commit (FR-005)
- [x] T030 [US1] Fix all Checkstyle 14.5 violations (main+test, `config/checkstyle/checkstyle.xml`); then enable enforcing `check` execution at `validate` in `pom.xml` — zero violations on both JDKs
- [x] T031 [US1] Close JaCoCo gaps test-first (add tests only, never weaken) in `src/test/java/io/github/aokush/oasis/` until LINE+BRANCH=1.0 for `src/main/java/io/github/aokush/oasis/`; narrow justified exclusions in `pom.xml` only if T019 proves unavoidable
- [x] T032 [US1] Enable JaCoCo `check` execution (bundle LINE+BRANCH=1.0) in `pom.xml` after T031
- [x] T033 [US1] JDK 21: `JAVA_HOME=<jdk21> ./mvnw -B clean package`; Surefire count matches T007, 0 failed/skipped; fix without weakening tests
- [x] T034 [US1] JDK 25: `JAVA_HOME=<jdk25> ./mvnw -B clean package`, citing `data-model.md` `JavaBaseline.Primary build JDK`; same Surefire evidence as T033
- [x] T035 [US1] Constrained heap: `JAVA_HOME=<jdk25> ./mvnw -B test -DargLine="-Xmx64m"` on overflow tests in `src/test/java/io/github/aokush/oasis/`; on failure loop T022→T023→T024 in order, then re-run T033–T035
- [x] T036 [US1] Audit: `NVD_API_KEY=<key> ./mvnw -Psecurity-audit verify`; missing key = FAIL (block, or dated exception per `data-model.md` `DependencyInventory.Justification`); zero CVSS≥7.0 in `target/dependency-check-report.html` citing `data-model.md` `DependencyInventory.Max known severity`
- [x] T037 [US1] Update Java-window statements ([21,25]) citing `data-model.md` `JavaBaseline.Supported window` in `pom.xml`, Javadoc `src/main/java/io/github/aokush/oasis/OasisList.java`/`OasisMap.java`/`segmented/SegmentedOasisCollection.java`, `README.md`; zero stale "Java 8"
- [x] T038 [US1] API freeze: `javap` vs T006/`contracts/public-api.md`, incl. `OJBECT_COUNT_IN_MEMORY`, `SegmentParitioner` in `src/main/java/io/github/aokush/oasis/segmented/`

**Checkpoint**: US1 independently green on both JDKs, gates enforced, API frozen apart from baseline.

---

## Phase 4: User Story 2 - Remove Travis, one CI pipeline (Priority: P2)

**Goal**: `.travis.yml` gone, sole GitHub Actions pipeline green on JDK 21+25 for push/PR.

**Independent Test**: `test ! -f .travis.yml && grep -ri travis pom.xml .github/` no matches; matrix green on push and PR (quickstart §6). No local-equivalence fallback.

- [x] T039 [P] [US2] Delete `.travis.yml`
- [x] T040 [US2] Sole removal of Travis config from `pom.xml`: `env.TRAVIS` activation, `travis` profile, `coveralls-maven-plugin` (not done in Phase 2)
- [x] T041 [US2] Rewrite `.github/workflows/maven.yml`: checkout@v6, setup-java@v5 temurin `cache: maven`, matrix `[21,25]`, citing `data-model.md` `CIConfiguration.Service` + `CIConfiguration.Matrix` + `JavaBaseline.Primary build JDK`
- [x] T042 [US2] Triggers push+PR default branch + `./mvnw -B package` in `.github/workflows/maven.yml`, citing `data-model.md` `CIConfiguration.Triggers` + `CIConfiguration.Build command`
- [x] T043 [US2] `security-audit` step in `.github/workflows/maven.yml` requiring NVD secret (missing secret = fail, per `data-model.md` `CIConfiguration.Audit step`), report artifact retained
- [x] T044 [US2] Verify per quickstart §6 in `pom.xml`/`.github/workflows/maven.yml` and observe matrix green on push + PR

**Checkpoint**: US1+US2 work; CI parity proven.

---

## Phase 5: User Story 3 - Remove garbage/template text (Priority: P3)

**Goal**: Zero IDE template text/comment defects in main+test; behavior/API untouched.

**Independent Test**: Template/misspelling greps in `src/` zero (quickstart §7); suite identical to T033/T034.

- [x] T045 [P] [US3] Inventory template text in `src/main/java/io/github/aokush/oasis/` + `src/test/java/io/github/aokush/oasis/` (NetBeans blocks, empty `@author`, commented `@Ignore`); per-file list in PR (R-11)
- [x] T046 [US3] Remove NetBeans license/template blocks in BOTH `src/main/java/io/github/aokush/oasis/` and `src/test/java/io/github/aokush/oasis/`; no replacement header (`LICENSE` authoritative)
- [x] T047 [US3] Remove empty `@author` scaffolds + commented `@Ignore` in both trees above
- [x] T048 [US3] Fix comment misspellings ("teh", "execpt", T045 finds) in both trees; keep contract/threading/ownership comments, corrected
- [x] T049 [US3] Confirm no renames: `SimpleSegmentParitioner`, `SegmentParitioner`, `OJBECT_COUNT_IN_MEMORY` unchanged in `src/main/java/io/github/aokush/oasis/segmented/`
- [x] T050 [US3] Verify text-only: both quickstart §7 greps zero in `src/`; `./mvnw -B package` JDK 25 identical to T034

**Checkpoint**: All stories independently functional.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [x] T051 Quickstart §§2–3 both JDKs: Surefire = T007 count, Checkstyle zero, JaCoCo 100% — `specs/001-upgrade-dependencies-cleanup/quickstart.md` evidence in PR
- [x] T052 [P] Javadoc clean: `./mvnw -B javadoc:javadoc` zero warnings over `src/main/java/io/github/aokush/oasis/`
- [x] T053 [P] `README.md`: window [21,25], <21 migration impact, release 2.0.0 (cites `JavaBaseline.Supported window` + `JavaBaseline.Release version` in `data-model.md`)
- [ ] T054 Draft release notes in PR from `research.md` R-08 + `pom.xml`: 2.0.0 major, baseline break, Central Portal, serializer outcome (T020–T024); drop `-SNAPSHOT` in `pom.xml` for release
- [x] T055 Release profile dry-run: `./mvnw -B verify -Prelease -Dgpg.skip=true` builds source+javadoc jars vs `pom.xml`; signing only with GPG key present; never publish gate-failing artifacts
- [x] T056 [P] Final inventory reconciliation in `pom.xml`/`.github/workflows/maven.yml`: every component has `Component`/`Target version`/`Disposition`/`License` per `data-model.md` `DependencyInventory.*`; zero superseded w/o dated exception
- [x] T057 [P] Final greps zero: Travis (`pom.xml`, `.github/`), stale "Java 8" (`README.md`, Javadoc in `src/main/java/io/github/aokush/oasis/`), template phrases (`src/`)
- [x] T058 Constitution amendment (separate PR, before merge): update "JUnit 4 suite structure" (Principle II) + "CI … JDK 8" (Workflow) wording in `.specify/memory/constitution.md` to Jupiter `@Suite` + [21,25]; remove Sync Impact Report if that file is amended
- [x] T059 PR constitution-compliance statement (API, coverage, style, vuln/license disposition, major rationale); attach `target/site/jacoco/index.html` + `target/dependency-check-report.html`

---

## Dependencies & Execution Order

- **Phase 1 → Phase 2 → story phases → Polish.** Phase 2 is report-only for JaCoCo/Checkstyle; enforcing checks enable at T030/T032 inside US1 (fixes prior ordering contradiction).
- **US1 (P1)**: after Phase 2, no US2/US3 dependency — MVP. Serializer chain is a loop: T020 spike → T021/T022 JDK → T035 heap gate → T023 Fury → T024 Kryo, re-running T033–T035 after any adoption.
- **US2 (P2)**: independent of US1 code; needs T008/T009 wrapper/pins. T040 is the only Travis-in-pom removal.
- **US3 (P3)**: after/coordinated with US1 edits to same files (T046–T050 vs T026–T032); compare vs T033/T034.
- **Polish**: all stories complete. T058 amendment PR can proceed in parallel, must merge before/with release.

### Parallel Opportunities

- T002 with T001 evidence gathering (different files); T018 [P] with T019 (PR list vs report — sequential if editing same PR text)
- T027 [P] with T026 (AllTestsSuite.java only vs two test classes)
- T039 [P] with T040–T044; T045 [P] inventory with US2 (different files)
- Polish T052/T053/T056/T057 [P] mutually independent

## Parallel Example: User Story 1

```bash
Task: "T026 [US1] Migrate SegmentedOasisListTest.java + SegmentedOasisMapTest.java in src/test"
Task: "T027 [US1] [P] Migrate AllTestsSuite.java to Jupiter @Suite"
```

## Implementation Strategy

### MVP First (US1 only)

1. Phases 1–2, then Phase 3 (T018–T038) 2. STOP–VALIDATE: T033+T034+T035 green, T036 clean, T038 frozen 3. Merge-ready (T054/T058 follow in Polish)

### Incremental Delivery

1. Setup+Foundational → configured build 2. US1 → MVP 3. US2 → CI parity 4. US3 → text-only cleanup 5. Polish T051–T059 → release 2.0.0

### Parallel Team Strategy

Team: Phases 1–2 jointly → Dev A US1, Dev B US2, Dev C US3 inventory only (edits after US1 files clear) → Polish jointly.

## Notes

- [P]=different files/no deps; [USn]=story traceability; no label in Setup/Foundational/Polish.
- Conventional Commits per logical group; never weaken gates/tests to go green. Stop at checkpoints to validate independently.

---

## Phase 7: Convergence

- [x] T060 CRITICAL: Eliminate all remaining javac unchecked warnings in `src/main/java/io/github/aokush/oasis/segmented/SegmentContext.java` and `src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java`, or narrowly suppress each with a written justification, then re-verify with JDK 21 and 25 `-Xlint:unchecked` evidence per Constitution IV / FR-005 (contradicts)
- [x] T061 CRITICAL: Land the separate constitution amendment PR updating the Java 8 baseline, JUnit 4 suite structure, and CI JDK 8 wording in `.specify/memory/constitution.md` to the Java 21–25 window and Jupiter `@Suite`, and removing the Sync Impact Report, before this feature merges per Constitution I / II / Workflow (contradicts)
- [x] T062 CRITICAL: Run `NVD_API_KEY=<key> ./mvnw -Psecurity-audit verify` (or record a dated exception with tracked follow-up), upload/retain `target/dependency-check-report.html` from the CI security-audit job, and record zero CVSS ≥ 7.0 findings or the exception per FR-002 / SC-002 (partial)
- [x] T063 Complete the Dependency Inventory records in `research.md` R-08 / PR description with per-component License, Verified at, and Max known severity fields for every component per FR-001 / FR-012 / SC-002 (partial)
- [x] T064 Push the branch and open a PR, then observe and record green GitHub Actions build matrix runs on Temurin JDK 21 and 25 for push and PR per FR-008 / SC-003 (partial)
- [ ] T065 Draft the 2.0.0 release notes in the PR (major baseline break, Java 21–25 window, <21 migration impact, Central Portal publishing, and JDK-serialization outcome) and drop `-SNAPSHOT` from `pom.xml` at release cut per FR-013 / SC-007 (partial)
- [x] T066 Assemble the PR evidence pack with the constitution-compliance statement and attached JaCoCo and dependency-check reports per Constitution III / Review gate and T051 / T059 (partial)
- [x] T067 Record the historical baseline and inventory evidence pack (pre-change JDK 25 build failure, pre-change `javap` API snapshot, 48 `@Test(expected=…)` migration inventory, baseline JaCoCo uncovered lines/branches, and per-file template-text inventory) in `quickstart.md` or the PR per Constitution II and T001 / T006 / T018 / T019 / T045 (missing)
