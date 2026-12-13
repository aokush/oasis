<!--
Sync Impact Report
Version change: unversioned template scaffold -> 1.0.0
Bump rationale: Initial ratification. The prior file was an unfilled
  template with no version, principles, or governance rules in force,
  so this is the first adopted constitution rather than a MAJOR,
  MINOR, or PATCH amendment to an existing one.
Modified principles (template placeholder -> adopted title):
  - PRINCIPLE_1_NAME -> I. Library-First & Public API Stability
  - PRINCIPLE_2_NAME -> II. Test-First (NON-NEGOTIABLE)
  - PRINCIPLE_3_NAME -> III. Complete Coverage (NON-NEGOTIABLE)
  - PRINCIPLE_4_NAME -> IV. Code Quality, Formatting & Style
    (NON-NEGOTIABLE)
  - PRINCIPLE_5_NAME -> V. Correctness, Resource Safety & Simplicity
    at Scale
Added sections:
  - Open-Source Stewardship, Compatibility & Dependencies
  - Development Workflow & Quality Gates
Removed sections: none; template examples and placeholders were
  replaced with project-specific content.
Follow-up TODOs: none. No placeholder tokens are deferred.
  RATIFICATION_DATE is recorded as the initial adoption date.
This report is temporary review material and MUST be removed before
  the constitution file is committed.
-->

# Oasis Constitution

## Core Principles

### I. Library-First & Public API Stability

Oasis is an open-source library consumed by other projects, so every
public type is a published contract and MUST be treated as such:

- Public types and members under `io.github.aokush.oasis` and its
  subpackages — including `OasisCollection`, `OasisList`, `OasisMap`,
  and the segmented implementations — MUST honor the contracts of the
  `java.util` interfaces they implement exactly, including iterator,
  equality, null, bounds, and exception behavior.
- Backward compatibility MUST be preserved within a major version.
  Breaking API, behavioral, serialization, or Java-baseline changes
  MUST NOT ship without a major version bump, release notes, and
  migration guidance (see Governance and Stewardship below).
- Every new public type or member MUST have a clear purpose, Javadoc,
  and tests proving it is usable independently of downstream projects.
  Organizational-only or speculative public API MUST NOT be added.
- The Java 8 source and target baseline declared in `pom.xml` MUST be
  maintained until a major version change explicitly raises it.

Rationale: Downstream projects compile against and embed Oasis; a
silent contract change breaks consumers who cannot inspect or fix it.

### II. Test-First (NON-NEGOTIABLE)

All production behavior MUST be written test-first using a strict
red-green-refactor cycle:

- A failing test MUST be written first and observed to fail for the
  intended reason before production code is written or changed.
- Bug fixes MUST start with a test that reproduces the reported
  defect; the defect is not considered understood until that test
  fails against the unfixed code.
- Tests MUST cover normal, edge, boundary, and failure paths,
  including empty and null inputs, overflow from memory to disk
  segments, iteration, compaction, file cleanup, and exception cases.
- Tests MUST live under `src/test`, follow the existing JUnit 4 suite
  structure (`AllTestsSuite`), be deterministic, and clean up every
  file and directory they create.
- Refactoring MUST NOT proceed on red tests. A change that deletes,
  disables, or weakens a test to pass MUST be rejected in review.

### III. Complete Coverage (NON-NEGOTIABLE)

Test coverage MUST be complete, measured, and enforced:

- 100% line and 100% branch coverage of `src/main` MUST be maintained
  for every merge and release, as measured by JaCoCo (for example,
  `mvn -P jacoco test jacoco:report`, per `pom.xml`).
- No change MAY be merged if it lowers coverage below 100%. Adding
  production code without fully covering tests is a rejection reason.
- Coverage exclusions MUST be the narrowest possible, MUST be
  documented with a technical justification in the build
  configuration, and MUST be reviewed like production code.
  Exclusions MUST NOT be used to evade testing behavior.
- A coverage report MUST accompany any pull request that adds or
  materially changes production code, so reviewers can verify the
  gate instead of trusting an assertion.

Rationale: Oasis handles large, disk-backed data where untested paths
lose or corrupt user data silently; only complete coverage proves
every segment, iterator, and cleanup path was exercised.

### IV. Code Quality, Formatting & Style (NON-NEGOTIABLE)

Code quality, formatting, and style MUST be uniform and machine-checked:

- The project's configured Checkstyle rules (`pom.xml`, including
  `com/github/ngeor/checkstyle.xml`) MUST pass with zero violations
  over main and test sources before merge or release. The configured
  rules in `pom.xml` are the single source of truth for style;
  changing them is a reviewed change, never a per-file override.
- Formatting, naming, imports, and layout MUST be consistent across
  the codebase. Manual formatting that contradicts the configured
  rules MUST NOT be committed.
- Every public type and member MUST have accurate Javadoc describing
  contract, threading, resource ownership, and thrown exceptions.
  Stale or misleading comments MUST be corrected in the same change.
- Dead code, unused imports or dependencies, debug output, and
  suppressed warnings without a documented justification MUST NOT be
  merged. Compiler and tooling warnings MUST be treated as defects.
- New code MUST be readable by a downstream maintainer with no
  private context: small methods, clear names, and no unexplained
  cleverness.

### V. Correctness, Resource Safety & Simplicity at Scale

Oasis exists to store huge numbers of items without running out of
memory, so correctness under overflow and disciplined resource use
are core behavior, not implementation details:

- Memory-to-disk overflow, segment partitioning, compaction, and
  cleanup MUST be correct for sizes crossing segment boundaries;
  boundary tests at, below, and above each segment threshold are
  mandatory (see Principle II).
- Every file, stream, and segment directory MUST be closed and
  removed on all paths — success, exception, and abandonment — with
  no leaked handles or orphaned store directories. Files MUST be
  closed before removal is attempted.
- Failures MUST surface as documented exceptions; errors MUST NOT be
  swallowed, and partially written segments MUST NOT be presented
  as valid data.
- Thread-safety MUST be documented per class and MUST NOT be claimed
  unless proven by dedicated tests. Classes documented as
  not thread-safe MUST behave predictably under their documented use.
- Simplicity is mandatory: the smallest design that satisfies the
  contract MUST be chosen. Added complexity, abstraction, or
  dependencies MUST be justified in the pull request against a
  concrete, tested need.

## Open-Source Stewardship, Compatibility & Dependencies

Oasis is MIT-licensed (see `LICENSE`) and published as
`io.github.aokush:oasis`; stewardship rules that follow from that are:

- The MIT license, and the license, developer, SCM, and URL metadata
  in `pom.xml`, MUST remain accurate for every release.
- Versioning MUST follow Semantic Versioning: MAJOR for breaking API,
  behavioral, serialization, or Java-baseline changes; MINOR for
  backward-compatible additions; PATCH for fixes and clarifications
  that do not break compatibility. Releases MUST attach sources and
  Javadoc using the project's `release` profile and MUST NOT publish
  an artifact that fails any quality gate.
- Deprecations MUST be announced at least one MINOR release before
  removal, MUST be marked in Javadoc, and MUST include migration
  guidance. Silent removals MUST NOT occur.
- Runtime dependencies MUST be minimal, version-pinned, license-
  compatible, and justified in the pull request. Test-only
  dependencies MUST use test scope. A new runtime dependency is a
  MAJOR-level review decision because it becomes every consumer's
  transitive dependency.
- Disk-backed storage MUST stay within the configured store location,
  MUST NOT write outside it implicitly, and MUST NOT log stored
  element contents. Public documentation (`README.md` and Javadoc)
  MUST state purpose, limits, and thread-safety honestly and MUST be
  updated in the same change as any behavior it describes.

## Development Workflow & Quality Gates

No change is mergeable or releasable until every applicable gate
passes; gates are verified by tooling output, not by assertion:

- Test gate: the new or fixing test was observed failing first
  (Principle II), and the full suite passes with `mvn -B package`.
- Coverage gate: JaCoCo reports 100% line and branch coverage for
  `src/main`, with any exclusion justified as required by
  Principle III.
- Style gate: the configured Checkstyle check passes with zero
  violations over main and test sources (Principle IV), and the
  build produces no unexplained warnings.
- Documentation gate: Javadoc compiles cleanly, and user-facing
  documentation is updated whenever public behavior changes.
- Review gate: every pull request MUST include an explicit
  constitution-compliance statement covering API compatibility,
  coverage, and style. Reviewers MUST reject non-compliant changes;
  approving a waiver requires a written, dated justification and a
  tracked follow-up, and MUST NOT consist of deleting or disabling
  a gate.
- CI MUST run the same build on pushes and pull requests to the
  default branch (`.github/workflows/maven.yml`, JDK 8). A red CI
  build MUST block merging; "passes locally" is not an exception.
- Defects reported by downstream users MUST be reproduced as a
  failing test before a fix is attempted (Principle II).

## Governance

- This constitution supersedes all other project practices and
  documents. Runtime guidance (for example `AGENTS.md`) MUST NOT
  contradict it; where conflict exists, this constitution prevails
  until amended through the procedure below.
- Amendments MUST be proposed by pull request stating the rationale,
  the principles or sections affected, and the migration impact.
  Amendments are approved by the project maintainer(s) recorded in
  `pom.xml`. The proposer MUST include a Sync Impact Report and MUST
  remove it before the amended constitution is committed.
- Constitution versioning follows Semantic Versioning: MAJOR —
  backward-incompatible governance changes, including removal or
  redefinition of a principle; MINOR — a new principle or section, or
  materially expanded guidance; PATCH — clarifications, wording, or
  typo fixes with no semantic change. The version line, this
  section's rules, and the Sync Impact Report MUST agree before merge.
- Compliance is enforced at review and release time: every pull
  request and release MUST be audited against the Core Principles
  and the quality gates above, and maintainers MUST periodically
  re-verify that build configuration (Checkstyle, JaCoCo, CI) still
  enforces this constitution. Tooling weakened without a
  corresponding amendment is a governance violation.
- Exceptions MUST be temporary, written, dated, and tracked with a
  follow-up; they MUST NOT waive Principle II, III, or IV silently.
  Repeated exceptions MUST trigger a formal amendment discussion
  instead of renewed waivers.
- All dates in this document use ISO format (YYYY-MM-DD).
  `LAST_AMENDED_DATE` MUST be updated on every amendment.

**Version**: 1.0.0 | **Ratified**: 2026-12-13 | **Last Amended**: 2026-12-13
