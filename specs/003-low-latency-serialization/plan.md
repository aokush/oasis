# Implementation Plan: Low-Latency Serialization for Oasis Collections

**Branch**: `003-low-latency-serialization` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-low-latency-serialization/spec.md`

**Note**: This template is filled in by the `/speckit.plan` command; its definition describes the execution workflow.

## Summary

Replace Java Serialization for on-disk collection segments with Apache Fory 1.7.8 (native mode),
speeding up the memory-to-disk overflow path that dominates latency at scale. The change is
internal only: public `java.util` contracts and the `Serializable` element bound are unchanged,
legacy segment data is migrated automatically on first access after upgrade, and no public
serialization API is added. See `research.md` for the Fory configuration decisions and
alternatives considered.

## Technical Context

**Language/Version**: Java 21 (`<release>21</release>` in `pom.xml`); CI verifies JDK 21 and JDK 25

**Primary Dependencies**: `org.apache.fory:fory-core:1.7.8` (new sole runtime dependency, Apache-2.0, version-pinned; decision per 2026-12-14 clarification + plan input "Replace Java Serialization with Apache Fory 1.7.8")

**Storage**: Local disk segment files under each collection's configured store path (file naming and locations unchanged); in-memory segments remain in heap/cache as today

**Testing**: JUnit Jupiter 6.1.3 + JUnit Platform Suite (Surefire 3.7.0); JaCoCo 100% line/branch gate; Checkstyle zero-violation gate (`mvn -B package`)

**Target Platform**: JVM library for JDK 21+ (primary build JDK 25); on JDK 25, Fory works without extra flags but tests should pass `--add-opens java.base/java.lang.invoke=ALL-UNNAMED` to avoid the Unsafe fallback (see research.md)

**Project Type**: Library (single Maven module, `io.github.aokush:oasis`)

**Performance Goals**: Relative to Java Serialization on the same machine with representative elements (small objects, strings, numbers) over kilobyte-to-megabyte collections: ≥5x serialize/deserialize throughput; ≥75% lower p99 latency for disk-overflow operations (spec SC-001/SC-002)

**Constraints**: No public API or documented-behavior change within the major version; automatic one-time migration of legacy segments on first access; serializer instances reused thread-safely (never created per operation); all files/streams closed on every path; quality gates (100% coverage, zero Checkstyle violations, clean Javadoc) unweakened

**Scale/Scope**: Three segmented implementations (`SegmentedOasisList`, `SegmentedOasisMap`, `SegmentedHashOasisMap`) plus their container `writeObject`/`readObject` hooks; segment files from empty/single-element through multi-megabyte, many-segment collections

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design (see note below).*

| Principle | Verdict | Evidence / Obligations |
|-----------|---------|------------------------|
| I. Library-First & Public API Stability | PASS | Public interfaces, `java.util` contracts, and the `Serializable` bound are unchanged (FR-002/FR-006). Version-classification ruling recorded in spec.md (2026-12-14 clarification): same major version; release notes MUST state the format change, the automatic migration, and the downgrade limitation (migrated segments cannot be read by older builds). |
| II. Test-First (NON-NEGOTIABLE) | PASS | Implementation phase must write failing tests first (segment round-trips, legacy migration, corruption, boundaries) and observe red before production changes. |
| III. Complete Coverage | PASS | JaCoCo 100% line/branch gate remains; codec, migration, and legacy-format branches must be fully tested. |
| IV. Code Quality & Style | PASS | Checkstyle zero violations over main+test; Javadoc updated for any touched public behavior; no new public API. |
| V. Correctness, Resource Safety & Simplicity | PASS | Try-with-resources preserved on segment IO; no partially migrated data presented as valid (FR-007); smallest design — one shared internal codec, no new public surface. |
| Stewardship (dependencies) | PASS* | Fory 1.7.8 justified by clarified spec + research; Apache-2.0 verified license-compatible; version-pinned. *Obligation: `security-audit` OWASP profile must show zero critical/high at merge, else dated exception with follow-up. |

**Post-design re-check**: Gates re-evaluated after Phase 1 artifacts (`data-model.md`,
`contracts/segment-format.md`, `quickstart.md`) — verdicts unchanged; the version-classification
ruling from spec.md (2026-12-14 clarification) is reflected above; the remaining PASS*
obligation (vulnerability audit) carries into tasks/PR.

## Project Structure

### Documentation (this feature)

```text
specs/003-low-latency-serialization/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output (/speckit.plan command)
├── data-model.md        # Phase 1 output (/speckit.plan command)
├── quickstart.md        # Phase 1 output (/speckit.plan command)
├── contracts/
│   └── segment-format.md # Phase 1 output (/speckit.plan command)
└── tasks.md             # Phase 2 output (/speckit.tasks command - NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
pom.xml                                   # add fory-core 1.7.8 (runtime, pinned); JDK25 test --add-opens
src/main/java/io/github/aokush/oasis/
├── OasisCollection.java                  # unchanged
├── OasisList.java                        # unchanged
├── OasisMap.java                         # unchanged
└── segmented/
    ├── SegmentContext.java               # payload holder (unchanged role)
    ├── SegmentSerializer.java            # NEW internal codec: Fory read/write + legacy detect/migrate
    ├── SegmentedOasisList.java           # segment IO + container hooks switch to codec
    ├── SegmentedOasisMap.java            # same switch
    └── SegmentedHashOasisMap.java        # same switch
src/test/java/io/github/aokush/oasis/     # existing JUnit Jupiter suites (extended, test-first)
```

**Structure Decision**: Single Maven project. All serialization changes are confined to the
`segmented` package plus `pom.xml`; a new package-private `SegmentSerializer` owns Fory
configuration, segment-file framing, legacy detection, and migration rewrite so the three
segmented classes share one tested path. Public packages are untouched.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| One-way format migration (migrated segments unreadable by older builds) | Spec FR-005 + clarification Q2 require transparent automatic migration with zero data loss | Permanent dual-format support rejected: lasting dual-codec complexity for a temporary working store, against Principle V simplicity |

No other constitution violations. The new runtime dependency is a justified stewardship
decision per the clarified spec (not a violation); thesis recorded in `research.md`.
