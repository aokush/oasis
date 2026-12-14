# Feature Specification: Upgrade Dependencies, Java & Cleanup

**Feature Branch**: `fix/dependencies-upgrade`

**Created**: 2026-12-13

**Status**: Draft

**Input**: User description: "remove travis.yml, upgrade all dependencies to
the their latest versions, upgrade java to the latest version, cleanup
garbage/template text from source files"

## Clarifications

### Session 2026-12-13

- Q: Which Java version should the project require after this upgrade? → A: Latest LTS (Java 25)
- Q: If the project's sole runtime dependency (the serializer used for disk overflow) has no version that runs correctly on Java 25, what should happen to it? → A: Replace it, preserving behavior (only if verification on Java 25 proves it incompatible)
- Q: How should this upgrade prove the library's core promise — storing huge numbers of items without running out of memory — did not regress on Java 25? → A: Constrained-heap tests must pass (existing large-entry/overflow tests under a constrained heap on Java 25)
- Q: What known-vulnerability bar must the final upgraded dependency set meet before this change can merge? → A: Blocking zero critical/high (zero known critical/high vulnerabilities, or a documented dated exception with tracked follow-up)
- Q: Which Java versions should CI verify for this upgrade? → A: Java 21 and 25 both blocking (Java 25 is the primary build version; Java 21 remains a supported, CI-verified runtime)

### Session 2026-12-14

- Q: When the NVD API key needed for vulnerability scanning is unavailable locally or in CI, should merging be blocked until a key is provided or a dated exception is recorded? → A: Block merge: audit must run with the key (CI secret / local env); missing key fails the gate unless a dated exception with tracked follow-up is recorded
- Q: How should the number of passing pre-existing tests be measured to prove none were lost in the upgrade? → A: Surefire "Tests run" count on each JDK (21 and 25), with 0 failures and 0 skipped, matching the pre-change Surefire count
- Q: Which exact major version number should this release carry for the breaking Java baseline change? → A: Use current (2.0.0-SNAPSHOT in pom.xml, released as 2.0.0)
- Q: If the built-in JDK serializer fails the constrained-heap test after FST is proven incompatible, should the project adopt Kryo as the replacement serializer? → A: Try Apache Fury first, then Kryo
- Q: How should license compatibility be proven for each added or replacement dependency? → A: Add a License field to the Dependency Inventory record for every component, verified when the inventory is built
- Q: Should the separate constitution amendment be merged before this feature can merge, even though feature implementation may proceed in parallel? → A: Separate constitution amendment PR merged before the feature merges; feature implementation proceeds in parallel
- Q: Should the downstream-behavior success criterion describe the test suite as intent-preserved and count-matched rather than unchanged? → A: Reword SC-006 to intent-preserved migrated suite, Surefire count matching the pre-change count
- Q: Should the overlapping requirement pairs keep their separate identifiers with clarified scopes, instead of being merged into single requirements? → A: Keep all FR identifiers; add a one-line scope delineation to each pair distinguishing its distinct obligation
- Q: Should the segment store's preserved invariants become formal named fields in the data model so tasks can cite them verifiably? → A: Formalize the invariants as named fields on the Segment Store entity in the data model
- Q: Should a compiler warning count as explained only when it is listed and classified as a compatibility fix or a justified suppression site in the recorded evidence? → A: Explained = listed in recorded evidence and classified as a compatibility fix or a justified suppression site; all other warnings fail

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Build and run on the latest Java with latest dependencies (Priority: P1)

As a maintainer and downstream consumer, I can build Oasis with the
latest supported Java version and with every dependency at its latest
version, while the library's public behavior remains unchanged.

**Why this priority**: This is the core of the request and the
foundation for everything else. The project currently targets Java 8
with long-outdated dependency and tooling versions; until the build
runs on a current Java baseline, no other cleanup can be verified.

**Independent Test**: From a clean checkout, build the project and run
the full existing test suite on the target Java version. Success means
the build passes, all pre-existing tests pass, and public behavior is
unchanged apart from the raised Java baseline.

**Acceptance Scenarios**:

1. **Given** a clean checkout, **When** the project is built on the
   target Java version, **Then** compilation succeeds with no errors
   and no unexplained warnings.
2. **Given** the existing test suite, **When** it runs on the target
   Java version with upgraded dependencies, **Then** every pre-existing
   test passes; no test is deleted, skipped, or weakened to get there.
3. **Given** a downstream consumer of the public list/map/collection
   API, **When** they exercise overflow-to-disk, iteration, and
   compaction behavior, **Then** results match the pre-upgrade
   behavior exactly.

---

### User Story 2 - Remove Travis CI and keep one working CI pipeline (Priority: P2)

As a maintainer, I no longer have a Travis CI configuration in the
repository, and the single remaining CI pipeline builds and tests the
project on both supported Java versions (21 and 25).

**Why this priority**: The `.travis.yml` configuration is dead weight
that misleads contributors about how the project is verified, and CI
must run on the new Java baseline or the upgrade (Story 1) cannot be
trusted.

**Independent Test**: Verify `.travis.yml` is absent and no active
configuration references Travis; verify the remaining CI pipeline runs
the build and tests on the target Java version for pushes and pull
requests.

**Acceptance Scenarios**:

1. **Given** the repository after this change, **When** a user looks
   for Travis configuration, **Then** `.travis.yml` is gone and
   nothing in the active build or CI configuration depends on Travis.
2. **Given** a push or pull request, **When** CI runs, **Then** it
   builds and tests on both Java 21 and Java 25 and reports the same
   result as local builds on those versions.

---

### User Story 3 - Remove garbage and template text from source files (Priority: P3)

As a maintainer or reader of the source, I find no IDE-generated
template text, stale placeholder comments, or comment typos, and the
code reads as deliberately written project code.

**Why this priority**: Template leftovers erode trust in an
open-source library other projects depend on, but they are cosmetic
next to a working modern build, so they come last and must never
change behavior.

**Independent Test**: Search all source files (main and test) for
known template phrases and inventory comment defects; success means
zero matches, with the full test suite still passing unchanged.

**Acceptance Scenarios**:

1. **Given** any source file, **When** it is searched for IDE template
   text (for example "To change this license header" or "choose
   Tools | Templates"), **Then** no matches are found.
2. **Given** the cleaned sources, **When** the test suite runs,
   **Then** results are identical to before the cleanup, proving no
   behavior changed.

---

### Edge Cases

- A dependency's latest release is incompatible with the target Java
  version, or the dependency has been abandoned with no newer release:
  the upgrade must not silently stay on an old version — the component
  is upgraded, replaced, or removed with a documented justification.
  For the sole runtime dependency (disk-overflow serializer), verified
  incompatibility means replacement preserving behavior (FR-002),
  not a kept-outdated-version exception.
- A major test-framework upgrade changes APIs or lifecycle semantics:
  tests migrate mechanically, preserving intent, count, and coverage;
  a test that cannot be migrated must be reported, not dropped.
- Newer style/coverage tooling flags pre-existing code or measures
  coverage differently: violations are fixed in scope; the gates
  (zero style violations, 100% coverage) are not weakened to pass.
- The serialization/overflow behavior of the disk-backed segments
  under the new Java version (including stricter module access)
  breaks: within-run write/read round-trips must still pass, since
  segment stores are temporary working storage cleaned up afterwards.
- Raising the Java baseline drops support for consumers still on the
  old Java version: this is a breaking change at the release level
  and must be communicated as such, per the project constitution.
- Cleanup temptations: a misspelled public identifier (for example a
  class name) must not be renamed during cleanup, because source
  cleanup must not break the public API.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Every declared component — runtime dependencies,
  test dependencies, build plugins/tooling, and CI action versions —
  MUST be inventoried with its current version, its latest stable
  version available at implementation start, its license, and a
  disposition (upgraded, removed, replaced, or justified exception).
- **FR-002**: Every component in the inventory MUST end at its latest
  stable version, except where removal, replacement, or a documented,
  dated exception with a tracked follow-up is recorded for a component
  that is abandoned or incompatible with the target Java version.
  Exception: for the sole runtime dependency (the disk-overflow
  serializer), verified incompatibility with the target Java version
  MUST result in replacement by a maintained alternative preserving
  public behavior, not in a kept-outdated-version exception. If
  built-in JDK serialization fails the constrained-heap gate, try
  Apache Fury first, then Kryo, each preserving public behavior
  and proven by the constrained-heap tests. The
  final dependency set MUST have zero known critical or high
  vulnerabilities at merge; any unavoidable finding requires a
  documented, dated exception with a tracked follow-up. If the
  NVD API key is unavailable locally or in CI, merging is blocked
  until a key is provided (CI secret or local environment) or such
  a dated exception is recorded; the audit MUST NOT be silently
  skipped.
- **FR-003**: The Java baseline MUST be raised from Java 8 to the
  latest Long-Term Support (LTS) Java version available at
  implementation start (Java 25 LTS as of this specification) as the
  primary build version, with Java 21 LTS retained as the minimum
  supported runtime version. Code MUST remain Java 21-compatible,
  and the supported window (Java 21 minimum, Java 25 primary) MUST
  be reflected consistently in the build configuration, CI
  configuration, and user-facing documentation.
- **FR-004**: The public API and documented behavior MUST be preserved
  exactly, except for the raised Java baseline: no public type,
  member, or documented contract is added, removed, renamed, or
  changed in meaning by this work.
- **FR-005**: Compatibility fixes MUST be limited to what the new
  Java version, upgraded dependencies, or upgraded tooling strictly
  require; each such fix MUST be identified as a compatibility fix
  rather than a behavior change. A compiler warning counts as
  explained only when listed in recorded evidence and classified
  as a compatibility fix or a justified suppression site; all
  other warnings fail acceptance (User Story 1, scenario 1).
- **FR-006**: The full pre-existing test suite MUST pass on both
  supported Java versions (21 and 25). Tests may be migrated only where a framework upgrade
  requires it, preserving test intent and count; no test may be
  deleted, skipped, or weakened. Passing is measured by the
  Surefire "Tests run" count on each supported JDK, with
  0 failures and 0 skipped, matching the pre-change Surefire
  count. The existing large-entry and
  overflow tests MUST also pass under a constrained heap on the
  target Java version, proving the no-out-of-memory promise did
  not regress; no separate benchmark harness is required.
- **FR-007**: The project's quality gates MUST hold on the new
  toolchain: 100% line and branch coverage of main sources, zero
  style violations over main and test sources, and clean generated
  API documentation. Gates MUST NOT be weakened or disabled to achieve
  a green build; pre-existing violations surfaced by newer tooling
  MUST be fixed.
- **FR-008**: `.travis.yml` MUST be removed, and no active build or CI
  configuration MAY reference or depend on Travis-specific settings,
  environments, or reporting steps. The remaining CI pipeline MUST be
  the sole CI configuration and MUST build and test on both Java 21
  and Java 25 for pushes and pull requests, with failures on either
  version blocking merging.
- **FR-009**: All IDE-generated template text (for example license
  header/template-file instructions from an editor scaffold) MUST be
  removed from every source file in main and test sources, and stale
  template placeholder text MUST NOT remain anywhere in the source
  tree.
- **FR-010**: Known garbage in source comments — including repeated
  misspellings and stale or inaccurate comments inventoried during
  planning — MUST be corrected or removed, while comments that carry
  real contract, threading, or resource-ownership information MUST
  be kept and kept accurate. (Scope: non-template comment defects;
  IDE template text itself is FR-009.)
- **FR-011**: Source cleanup MUST NOT change behavior or public API:
  no logic refactors beyond FR-005 compatibility fixes, and no
  renames of public types or members, however misspelled. (Scope:
  cleanup-phase constraint only; general API preservation is
  FR-004.)
- **FR-012**: Dependency changes MUST keep runtime dependencies
  minimal and license-compatible, keep test-only dependencies out of
  the runtime scope, and justify any removal, replacement, or
  addition in the change description; replacing a runtime dependency
  requires the same scrutiny as adding one. License compatibility
  MUST be evidenced by a License field in the Dependency Inventory
  record for every component, verified when the inventory is built.
- **FR-013**: Because the Java baseline change is breaking for
  consumers on older Java versions, the change MUST be designated a
  major-version release per the project constitution, using the
  current version (2.0.0-SNAPSHOT in `pom.xml`, released as 2.0.0),
  and release notes and user-facing documentation MUST state the
  supported window (Java 21 minimum, Java 25 primary) and any
  migration impact.
- **FR-014**: User-facing statements about supported Java versions —
  in documentation and generated API docs — MUST match the supported
  window after this change; no stale "Java 8" support claims may
  remain in active documentation. (Scope: documentation/Javadoc
  statements only; the build/CI baseline itself is FR-003.)

### Key Entities *(include if feature involves data)*

- **Dependency Inventory**: One record per declared component with
  current version, latest stable version at implementation start,
  license, and final disposition (upgraded / removed / replaced /
  justified exception). This is the evidence that "all dependencies"
  is done.
- **Java Baseline**: The supported Java window — Java 21 minimum
  supported runtime, Java 25 primary build version — reflected
  identically in build configuration, CI, and documentation.
- **CI Configuration**: The sole active pipeline definition that
  builds and tests on the Java Baseline for pushes and pull requests;
  no second CI service configuration remains.
- **Segment Store** (existing, unchanged lifecycle): named fields —
  Within-run round-trip preservation (write/read results identical
  within a run, FR-004), Wire format (internal, serializer-owned;
  may change only via the R-02 serializer path, never cross-version
  compatible), Cleanup on all paths (files closed before removal on
  success, exception, and abandonment). Formalized 2026-12-14 so
  implementing tasks can cite them verifiably.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A clean build succeeds with zero errors on both
  supported Java versions (21 and 25), and 100% of pre-existing
  tests pass on both (measured by the Surefire "Tests run" count
  per JDK with 0 failures and 0 skipped, matching the pre-change
  Surefire count; migrated only for framework API changes; zero
  tests deleted, skipped, or weakened), including large-entry/
  overflow tests passing under a constrained heap.
- **SC-002**: The dependency inventory covers 100% of declared
  components, and zero components remain on a superseded version
  without a documented exception (upgraded, removed, or replaced);
  the final set has zero known critical or high vulnerabilities
  without a documented, dated exception.
- **SC-003**: `.travis.yml` is absent, active configuration contains
  zero Travis references, and CI runs green on both Java 21 and
  Java 25 for both pushes and pull requests.
- **SC-004**: A search of all source files finds zero IDE template
  phrases, and the inventoried comment defects are fully corrected,
  with test results identical to before cleanup.
- **SC-005**: Coverage remains at 100% line and branch for main
  sources and style violations remain at zero on the upgraded
  toolchain, measured by the project's own gates.
- **SC-006**: Downstream-visible behavior is unchanged apart from the
  Java baseline: existing overflow, iteration, and compaction
  scenarios produce identical results, verified by the
  intent-preserved migrated test suite (Surefire count matching
  the pre-change count, per FR-006).
- **SC-007**: Every user-facing statement of supported Java versions
  agrees with the supported window (Java 21 minimum, Java 25
  primary), and the release is designated and announced as a major
  (breaking-baseline) release.

## Assumptions

- "Latest Java version" means the latest Long-Term Support (LTS)
  release available when implementation starts — confirmed as
  Java 25 LTS as the primary build version (2026-12-13 clarification)
  — not a short-lived non-LTS feature release. Java 21 LTS remains
  the minimum supported runtime and is verified by blocking CI
  alongside Java 25 (2026-12-13 clarification); all downstream
  criteria reference this supported window.
- "Latest versions" means the latest stable (non-snapshot,
  non-preview) release of each component available at implementation
  start, pinned concretely in the dependency inventory; "latest" is
  evaluated once, at the start, not continuously during the work.
- "All dependencies" includes runtime and test libraries, build
  plugins/tooling declared in the build, and CI action versions.
  Account/service-side settings outside the repository (for example
  any Travis service configuration) are out of scope; only
  repository files are changed.
- Upgrades are in place wherever possible. Replacement or removal is
  in scope only when a component is abandoned or cannot run on the
  target Java version, and must preserve behavior and public API.
  For the sole runtime dependency, confirmed incompatibility with
  Java 25 triggers replacement preserving behavior (2026-12-13
  clarification), rather than a justified-exception retention.
- Cleanup is text-only: comments and template leftovers. Public
  identifier renames (even correcting misspellings) are out of scope
  because they would break consumers, and unrelated refactoring or
  new features are out of scope.
- Segment stores on disk are temporary working storage that is
  cleaned up during a run; compatibility of on-disk segment data
  written by the old version with the new version is not promised.
  Within-run writing and reading behavior must be preserved.
- Publishing an actual release artifact is out of scope; making the
  project release-ready and designating the major-version change,
  with release notes, is in scope.
- The constitution's quality gates remain fully in force throughout:
  this work is a major Java-baseline change under those rules, not a
  reason to relax test-first, 100% coverage, or zero-violation style
  requirements. Any inability to meet a gate triggers the
  constitution's documented-exception process, not silent weakening.
  The separate constitution amendment updating the stale "JUnit 4
  suite" and "CI (JDK 8)" wordings MUST merge before this feature
  merges; feature implementation may proceed in parallel.
