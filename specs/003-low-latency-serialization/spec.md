# Feature Specification: Low-Latency Serialization for Oasis Collections

**Feature Branch**: `[003-low-latency-serialization]`

**Created**: 2026-12-14

**Status**: Draft

**Input**: User description: "Java Serialization too slow for low latency use"

## Clarifications

### Session 2026-12-14

- Q: Should the faster serialization apply only inside Oasis when spilling collections to disk, or should Oasis also let applications directly convert a whole collection to and from bytes for sending over a network or sharing through a cache? → A: Internal disk storage only; public interface unchanged, no new public serialization API.
- Q: After upgrading Oasis, when should data saved by the old version be converted to the new faster format — automatically the first time each collection is used, only when the application explicitly asks, or never (just keep reading the old format alongside the new one)? → A: Automatic migration on first use after upgrade; no explicit consumer action required.
- Q: How should we judge whether the new serialization is fast enough — only by how much faster it is than Java Serialization on typical collections, or also against a fixed maximum response-time budget for operations that spill to disk? → A: Relative improvement only on a defined typical workload (same machine, representative elements); no absolute time budget.
- Q: May the faster serialization rely on a new external library that every Oasis user would automatically pull in, or must it be built only from tools already provided with Java itself? → A: New runtime dependency allowed if version-pinned, license-compatible, and justified.
- Q: Should this internal storage-format change ship as a major-version release, or stay in the current major version with release notes explaining the automatic migration? → A: Stay in current major version; record non-breaking rationale and publish release notes (format change, automatic migration, downgrade limitation).
- Q: How precisely should the performance comparison be defined — a fixed test recipe (exact element mix, collection sizes, warmup, and repetitions) recorded in the spec, or a general same-machine comparison whose details the implementer chooses? → A: Fixed recipe in spec (defined mix/sizes/warmup/repetitions, PR evidence).
- Q: Must the shared serializer be proven safe under concurrent use by tests, or is it enough to document that collections keep their existing thread-safety behavior? → A: Concurrency is not a goal at present — the current implementation is not thread-safe, so no concurrent-use proving test is required.
- Q: Must cleanup after a failed migration — specifically, no leftover temporary files in the store — be explicitly tested, or is careful implementation plus code review enough? → A: Explicitly tested — migration-failure tests assert exact store contents (legacy intact, zero temp leftovers).
- Q: When exactly should stored data written by the old version be converted to the new format — the first time each collection is used after upgrade, or the first time each individual stored segment of that collection is read? → A: Per-segment first access (FR-005 reworded accordingly).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Predictable Low-Latency Performance at Scale (Priority: P1)

As a developer building a latency-sensitive application (such as a trading system, real-time analytics platform, or high-frequency data processor) using Oasis collections, I need collection operations to remain fast and predictable even when datasets grow large and spill from memory to disk, so that my application meets strict latency requirements without unexpected performance degradation.

**Why this priority**: P1 — Low-latency applications cannot tolerate unpredictable pauses or slowdowns. When Java Serialization is used for disk overflow, large collections incur significant serialization overhead that violates latency budgets and causes cascading failures in time-critical systems. This is the core problem stated in the feature request.

**Independent Test**: Can be fully tested by creating collections that exceed memory thresholds, forcing disk overflow, and measuring operation latencies (insert, lookup, iteration) across varying dataset sizes. Success means latencies remain within predictable bounds and substantially faster than with Java Serialization, with no data loss or corruption.

**Acceptance Scenarios**:

1. **Given** a collection containing elements that exceed the in-memory threshold, **When** new elements are added causing overflow to disk, **Then** the operation completes within predictable latency bounds without prolonged pauses attributable to serialization.
2. **Given** a large collection stored across multiple disk segments, **When** elements are retrieved or iterated, **Then** access latency remains consistent and substantially lower than with Java Serialization.
3. **Given** a collection at various sizes (small, boundary, multi-megabyte), **When** performing bulk operations, **Then** throughput scales linearly without serialization bottlenecks dominating execution time.

---

### User Story 2 - Seamless Upgrade Without Breaking Changes (Priority: P2)

As a downstream developer with existing applications using Oasis collections, I need the serialization performance improvement to be transparent, so that upgrading does not require code changes, data migration headaches, or behavioral differences in my application.

**Why this priority**: P2 — Compatibility ensures existing low-latency applications can adopt the performance improvements without disruption. While performance is the goal, breaking changes would undermine adoption and trust.

**Independent Test**: Can be fully tested by running existing applications and test suites unchanged against the new version, verifying that public behavior, iteration order, equality semantics, and exception handling remain identical.

**Acceptance Scenarios**:

1. **Given** an application using public Oasis collection interfaces, **When** rebuilt against the new version, **Then** it compiles without modification and behaves identically.
2. **Given** data stored by a previous Oasis version, **When** the collection is first accessed after upgrading, **Then** it is automatically migrated to the new format without data loss.
3. **Given** the project's existing automated test suite, **When** run against the new version, **Then** all tests pass without modification.

---

### Edge Cases

- What happens with empty collections, collections containing null elements, and collections crossing the in-memory to disk boundary during high-throughput operations?
- How does the system handle very large collections spanning many segments under sustained load, including values at segment-size thresholds?
- What happens when serialized data is truncated, corrupted, or written by an incompatible version?
- How are failures during serialization or deserialization surfaced, and is partially written data ever presented as valid?
- What performance characteristics apply to collections with deeply nested or complex Serializable element types?
- Concurrent access is out of scope: as today, the collections are not thread-safe unless a class documents otherwise, concurrent segment IO correctness is not guaranteed, and this feature adds no new thread-safety guarantees (2026-12-14 clarification).
- What happens when disk space is exhausted during overflow serialization?

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST serialize and deserialize disk segment data using a high-performance mechanism that substantially outperforms Java Serialization in both throughput and latency consistency.
- **FR-002**: System MUST preserve the exact public interface contracts of Oasis collections, including iteration order behavior, equality semantics, null handling, bounds checking, and exception behavior as documented for `java.util` compatibility.
- **FR-003**: System MUST provide low-latency operation for collections of all sizes, including those exceeding memory thresholds and spilling to disk segments, without serialization-induced latency spikes or unpredictable pauses.
- **FR-004**: System MUST handle all element types permitted by the current public API (elements extending `Serializable`) correctly, preserving data integrity through serialization round-trips.
- **FR-005**: System MUST automatically migrate existing stored data to the new format the first time each stored segment is accessed after upgrade, with zero data loss or corruption.
- **FR-006**: System MUST NOT introduce breaking changes to the public API or its documented behavior within the same major version.
- **FR-007**: System MUST surface serialization, deserialization, and migration failures as clear, documented errors and MUST NOT present partially serialized or partially deserialized data as valid.
- **FR-008**: System MUST clean up every file and resource it creates or opens on all paths — success, failure, and abandonment — leaving no orphaned store data, including zero temporary migration files after failed migrations, as verified by tests asserting exact store contents following forced failures.
- **FR-009**: System MUST keep all persisted data within the configured store location and MUST NOT write outside it implicitly.
- **FR-010**: System MUST maintain the project's quality gates: 100% line and branch coverage of production code, zero style violations, and clean generated documentation.

### Key Entities *(include if feature involves data)*

- **Collection Element**: An object stored in an Oasis collection. Currently constrained to `Serializable` types. Must survive serialization round-trips with identity of value (though not necessarily identity of reference) preserved.
- **Persisted Collection Segment**: A portion of a collection stored on disk, representing elements overflowed from memory. Has a position in the collection, element data, and a serialization format. Serialization of segments is on the critical path for low-latency operations at scale.
- **Serialized Representation**: The internal byte representation of a collection segment produced for disk storage. Must be efficiently produced and consumed to meet latency requirements, and must round-trip losslessly; it is not exposed through any public API.
- **Legacy Stored Data**: Data saved by a previous version using Java Serialization. Must remain readable until migrated, then replaced by new-format data with identical content.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Serialization and deserialization operations (including disk segment write/read) are at least 5 times faster than Java Serialization for typical collections ranging from kilobytes to multi-megabyte datasets, measured in elements processed per second on the same machine as the Java Serialization baseline using representative elements (small objects, strings, and numbers) under the fixed measurement protocol defined in Assumptions.
- **SC-002**: Collection operations that trigger disk overflow (insert, update, iteration over spilled data) exhibit predictable latency with p99 latencies at least 75% lower than with Java Serialization under the same representative workload on the same machine under the fixed protocol in Assumptions.
- **SC-003**: 100% of collections created with the previous serialization mechanism can be read and migrated to the new format with zero element loss or corruption, verified across empty, boundary-size, and large cases.
- **SC-004**: 100% of the existing automated test suite passes without modification after the change.
- **SC-005**: The project's full build and quality gates pass with no new violations, and test coverage of production code remains at 100% line and branch.
- **SC-006**: Downstream consumers experience zero required code changes to continue using the public collection interfaces after upgrading within the same major version.
- **SC-007**: Stored data occupies no more disk space than the previous mechanism for equivalent collections (parity or better in space efficiency).

## Assumptions

- The feature is delivered within the same major version: the internal storage-format change is classified as non-breaking because no public API or documented behavior changes and migration is automatic. Release notes MUST state the format change, the automatic migration, and that migrated segments cannot be read by older builds (2026-12-14 clarification).
- Consumers rely on the public interfaces and documented behavior, not on the internal serialized-data format.
- Low-latency applications are a primary target use case; performance characteristics (throughput, latency consistency) are therefore first-class requirements, not secondary optimizations.
- Existing stored data is valuable and must be migratable in place; discarding it on upgrade is not acceptable.
- Migration is automatic and one-time: legacy segments are rewritten in the new format on first access after upgrade. It is not a permanent dual-format mode and requires no explicit consumer action (2026-12-14 clarification).
- The element type constraint (`Serializable`) remains part of the public API contract for this feature; relaxing it to arbitrary types would be a breaking API change requiring a major version bump.
- The supported runtime baseline (Java 21 minimum, Java 25 primary) and the project's existing quality gates (tests, coverage, style, documentation) remain in force after the change.
- A new runtime dependency is acceptable for this feature provided it is open-source, license-compatible with this MIT-licensed project, version-pinned, and justified per constitution stewardship rules (2026-12-14 clarification).
- Thread-safety characteristics of collections remain as documented; this feature does not introduce new concurrency guarantees or requirements. Concurrent access is not a goal at present (the current implementation is not thread-safe), so no concurrent-use proving test is required for the shared serializer (2026-12-14 clarification).
- Exposing collection-to-bytes conversion as a public API (for network transmission, caching, or snapshot/restore) is out of scope for this feature; the faster serialization is internal to disk segment storage only (2026-12-14 clarification).
- Performance acceptance is relative to Java Serialization measured on the same machine using representative elements (small objects, strings, and numbers) over kilobyte-to-megabyte collections; no absolute latency budget applies (2026-12-14 clarification).
- Fixed measurement protocol (2026-12-14 clarification): representative mix = 50% small POJOs (a few String/long/int fields), 30% Strings, 20% boxed numbers; sizes = 10,000, 100,000, and 1,000,000 elements; per size, 3 warmup runs + 5 measured runs with medians reported; old and new measured back-to-back on the same machine/JDK; evidence recorded in the PR, never as JUnit wall-clock assertions.
