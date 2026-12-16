# Tasks: Low-Latency Serialization for Oasis Collections

**Input**: Design documents from `/specs/003-low-latency-serialization/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Included by mandate — the project constitution (Principle II, Test-First) requires failing tests written and observed RED before any production change. Every story phase therefore starts with test tasks.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Single project**: `src/main/java/`, `src/test/java/` at repository root (Maven layout per plan.md)

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Baseline, dependency, and JDK 25 test-runtime configuration

- [x] T001 Run baseline `mvn -B package` on the unmodified tree and record the green baseline (test count, 100% JaCoCo, zero Checkstyle) before any change — DONE 2026-12-14: BUILD SUCCESS, 643 tests green
- [x] T002 Add `org.apache.fory:fory-core:1.7.8` dependency (compile scope, version-pinned; sole runtime dependency) to pom.xml
- [x] T003 Configure Surefire JVM argument `--add-opens java.base/java.lang.invoke=ALL-UNNAMED` (JDK 25 Fory support; harmless on JDK 21) in pom.xml

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Internal segment codec with ForyV1 framing that every user story builds on

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

### Tests for Foundational (Constitution Principle II — write FIRST, confirm RED)

- [x] T004 [P] Write failing unit tests for SegmentSerializer ForyV1 framing (payload round-trip, `OASF` magic/version header, unknown-version error) in src/test/java/io/github/aokush/oasis/segmented/SegmentSerializerTest.java

### Implementation for Foundational

- [x] T005 Implement package-private SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentSerializer.java (single shared ThreadSafeFory: native mode, registration not required per data-model.md SegmentSerializer.ForyInstance; ForyV1 framing per data-model.md SerializedRepresentation.Layout and data-model.md PersistedCollectionSegment.Format; internal-only per data-model.md SerializedRepresentation.Exposure; space bound per data-model.md SerializedRepresentation.Space; write/read operations per data-model.md SegmentSerializer.WriteOperation and data-model.md SegmentSerializer.ReadOperation) — after T004 RED

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - Predictable Low-Latency Performance at Scale (Priority: P1) 🎯 MVP

**Goal**: Disk-overflow segment IO uses Fory instead of Java Serialization, keeping collection operations fast and predictable at scale with identical public behavior

**Independent Test**: Create collections exceeding memory thresholds (forcing overflow), verify exact content/order/null preservation across empty, boundary, and multi-segment cases, and measure same-machine throughput/latency vs Java Serialization (SC-001/SC-002)

### Tests for User Story 1 ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [x] T006 [P] [US1] Write failing Fory-backed overflow round-trip tests (empty, nulls, segment boundaries, multi-megabyte; element surface incl. nested/polymorphic/records per data-model.md CollectionElement.SupportedSurface) in src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java
- [x] T007 [P] [US1] Write failing Fory-backed overflow round-trip tests for maps (same cases as T006) in src/test/java/io/github/aokush/oasis/SegmentedOasisMapImplTest.java
- [x] T008 [P] [US1] Write failing Fory-backed overflow round-trip tests for hash maps (same cases as T006) in src/test/java/io/github/aokush/oasis/SegmentedHashOasisMapTest.java

### Implementation for User Story 1

- [x] T009 [P] [US1] Switch SegmentedOasisList segment IO and container embedding to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisList.java (element bound unchanged per data-model.md CollectionElement.TypeBound; value round-trip per data-model.md CollectionElement.RoundTripGuarantee; segment naming per data-model.md PersistedCollectionSegment.Identity; payload per data-model.md PersistedCollectionSegment.Payload; dirty/cache semantics unchanged per data-model.md PersistedCollectionSegment.DirtyCachedState; embedding per data-model.md SegmentSerializer.ContainerEmbedding) — after T005, RED from T006
- [x] T010 [P] [US1] Switch SegmentedOasisMap segment IO and container embedding to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisMap.java (same fields as T009: data-model.md PersistedCollectionSegment.Format, data-model.md PersistedCollectionSegment.Payload) — after T005, RED from T007
- [x] T011 [P] [US1] Switch SegmentedHashOasisMap segment IO and container embedding to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedHashOasisMap.java (same fields as T009: data-model.md PersistedCollectionSegment.Format, data-model.md PersistedCollectionSegment.Payload) — after T005, RED from T008

**Checkpoint**: At this point, User Story 1 should be fully functional and testable independently (new-format stores only; legacy migration arrives in US2)

---

## Phase 4: User Story 2 - Seamless Upgrade Without Breaking Changes (Priority: P2)

**Goal**: Data stored by previous versions (Java Serialization) stays readable and migrates automatically to ForyV1 on first access, with zero data loss and no consumer action

**Independent Test**: Create legacy-format stores (empty, boundary, large, corrupted/truncated), open with the new build, access once per collection, and verify identical contents plus ForyV1-framed segment files; corrupted legacy data fails cleanly with its file intact

### Tests for User Story 2 ⚠️

> **NOTE: Write these tests FIRST, ensure they FAIL before implementation**

- [x] T012 [P] [US2] Write failing legacy-migration tests for lists (legacy fixtures migrate on first access; corrupt/truncated legacy errors and retains file, per data-model.md LegacyStoredData.Failure; after forced migration failure assert exact store contents — legacy file intact and zero temporary files remain, per FR-008) in src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java
- [x] T013 [P] [US2] Write failing legacy-migration tests for maps (same cases as T012) in src/test/java/io/github/aokush/oasis/SegmentedOasisMapImplTest.java
- [x] T014 [P] [US2] Write failing legacy-migration tests for hash maps (same cases as T012) in src/test/java/io/github/aokush/oasis/SegmentedHashOasisMapTest.java

### Implementation for User Story 2

- [x] T015 [US2] Extend SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentSerializer.java with legacy detection/decode and migrate-on-read rewrite via temp file + atomic move (legacy readability per data-model.md LegacyStoredData.Readability; source contents per data-model.md LegacyStoredData.Contents; atomic replacement per data-model.md LegacyStoredData.Replacement; failure retention per data-model.md LegacyStoredData.Failure; no-partial-validity per data-model.md PersistedCollectionSegment.Validity; lifecycle per data-model.md MigrationLifecycle; failed-migration cleanup leaves zero temporary files per FR-008) — after T005, RED from T012–T014
- [x] T016 [P] [US2] Add legacy container-stream read path (migrate segment files on first access) in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisList.java — after T015, RED from T012
- [x] T017 [P] [US2] Add legacy container-stream read path in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisMap.java — after T015, RED from T013
- [x] T018 [P] [US2] Add legacy container-stream read path in src/main/java/io/github/aokush/oasis/segmented/SegmentedHashOasisMap.java — after T015, RED from T014

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: Documentation, full gates, audits, and end-to-end validation

- [x] T019 [P] Update README.md with JDK 25 `--add-opens` downstream note and the internal format-change/automatic-migration note required by the plan Constitution Check
- [x] T020 Run `mvn -B package` on JDK 21 and JDK 25; confirm full suite green, 100% line/branch coverage, zero Checkstyle violations
- [x] T021 [P] Run `mvn -B -Psecurity-audit dependency-check:check` and confirm zero known critical/high vulnerabilities (or record dated exception with follow-up) — BUILD SUCCESS 2026-12-14, zero critical/high
- [x] T022 Close any coverage gaps in src/test/java/io/github/aokush/oasis/segmented/SegmentedOasisListCoverageTest.java and src/test/java/io/github/aokush/oasis/segmented/SegmentedMapsCoverageTest.java revealed by T020 — no gaps: JaCoCo checks met as-is on both JDKs
- [x] T023 Execute all quickstart.md scenarios (full build, round-trips, migration, comparative SC-001/SC-002/SC-007 evidence per data-model.md SerializedRepresentation.Space) and record measurements for the PR — done 2026-12-14; see benchmark-results.md (production-path 16–65×, p99 −96.4%, space 0.65–0.68×)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2 → P3)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - May integrate with US1 but should be independently testable; its container tasks (T016–T018) touch classes wired in US1, so sequential P1 → P2 is recommended

### Within Each User Story

- Tests (if included) MUST be written and FAIL before implementation
- Models before services
- Services before endpoints
- Core implementation before integration
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, all user stories can start in parallel (if team capacity allows)
- All tests for a user story marked [P] can run in parallel
- Models within a story marked [P] can run in parallel
- Different user stories can be worked on in parallel by different team members

---

## Parallel Example: User Story 1

```bash
# Launch all tests for User Story 1 together:
Task: "Write failing Fory-backed overflow round-trip tests in src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java"
Task: "Write failing Fory-backed overflow round-trip tests in src/test/java/io/github/aokush/oasis/SegmentedOasisMapImplTest.java"
Task: "Write failing Fory-backed overflow round-trip tests in src/test/java/io/github/aokush/oasis/SegmentedHashOasisMapTest.java"

# Launch all wiring tasks together (after T005 + RED):
Task: "Switch SegmentedOasisList segment IO to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisList.java"
Task: "Switch SegmentedOasisMap segment IO to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedOasisMap.java"
Task: "Switch SegmentedHashOasisMap segment IO to SegmentSerializer in src/main/java/io/github/aokush/oasis/segmented/SegmentedHashOasisMap.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1
   - Developer B: User Story 2
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
- Constitution gates throughout: failing test observed first (Principle II), `mvn -B package` green, 100% JaCoCo coverage, zero Checkstyle violations, public API unchanged

---

## Phase 6: Convergence

- [x] T024 Add large-scale legacy-migration verification (multi-segment legacy fixtures, ≥100k elements) asserting zero-loss contents and ForyV1 reframing in src/test/java/io/github/aokush/oasis/segmented/SegmentSerializerTest.java and src/test/java/io/github/aokush/oasis/SegmentedOasisListTest.java per SC-003 (partial) — done 2026-12-14, 2/2 GREEN
- [x] T025 Record the internal format change, automatic migration, and downgrade limitation in the release notes at publish time per plan Constitution Check I / contracts/segment-format.md §3 (partial) — done 2026-12-14: statements staged in CHANGELOG.md (Unreleased); carry into release notes at publish
