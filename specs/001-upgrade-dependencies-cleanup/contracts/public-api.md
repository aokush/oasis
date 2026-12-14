# Contract: Public Java API (preserved)

FR-004/FR-011 freeze this surface. Any diff here other than the Java
baseline is a spec violation, caught by the unchanged test suite and
review. (Spellings below are contractual, including the typos.)

## Public types

| Type | Kind | Contract |
|---|---|---|
| `io.github.aokush.oasis.OasisCollection` | marker interface | Root supertype of the Oasis collection contracts |
| `io.github.aokush.oasis.OasisList<E extends Serializable>` | interface | Extends `java.util.List<E>`, `OasisCollection`; `iterator()`/`listIterator()` as in `List` |
| `io.github.aokush.oasis.OasisMap<K extends Serializable, V extends Serializable>` | interface | Extends `java.util.Map<K,V>`, `OasisCollection` |
| `io.github.aokush.oasis.segmented.SegmentedOasisCollection` | interface | Extends `OasisCollection`; constants `OJBECT_COUNT_IN_MEMORY` (200000, spelling contractual), `SEGMENT_SIZE` (50000), `BASE_DIRECTORY_NAME`, `PROCESS_ID`, `BASE_STORE_NAME`; methods `enableCache()`, `disableCache()`, `isCacheEnabled()`, `compact()`, `compactFast()`, `instanceStore()`, `persistedSegmentCount()`, `destroy()` |
| `io.github.aokush.oasis.segmented.SegmentedOasisList<E extends Serializable>` | class | Disk-overflow `OasisList`; not thread-safe (documented) |
| `io.github.aokush.oasis.segmented.SegmentedOasisMap<K,V extends Serializable>` | class | Disk-overflow `OasisMap` (insertion-ordered flavor) |
| `io.github.aokush.oasis.segmented.SegmentedHashOasisMap<K,V extends Serializable>` | class | Disk-overflow `OasisMap` (hash flavor) |
| `io.github.aokush.oasis.segmented.SegmentParitioner` | interface | `String getSegmentHash(Object item)` (spelling contractual) |
| `io.github.aokush.oasis.util.Utilities` | class | Existing static helpers, unchanged |

Package-private types (`SegmentContext`, `SimpleSegmentParitioner`)
are not part of the consumer contract but likewise keep their names
(FR-011: text-only cleanup, no renames).

## Behavioral invariants (test-pinned)

- `java.util.List`/`Map` semantics incl. bounds/null/exception
  behavior, iterator and list-iterator fail-fast conventions of the
  JDK contracts as currently implemented and tested.
- Overflow: items beyond the in-memory threshold spill to segment
  files under `instanceStore()`; reads, iteration, compaction
  (`compact`/`compactFast`), and `destroy()` cleanup behave as
  before on Java 21 and 25 (643-test suite preserving the 270-test
  baseline, FR-006).
- Thread-safety: none promised beyond current documentation; no new
  promises may be introduced by this feature.
- `protected finalize()` overrides on the three segmented classes
  remain (protected API for subclasses; R-04) with unchanged
  cleanup behavior.

## What this feature may change (complete list)

- Minimum supported Java: 8 → 21 (primary build JDK 25) — shipped
  as major-version release 2.0.0 (current 2.0.0-SNAPSHOT) with
  migration notes (FR-013). Internal segment wire format may change
  only via the R-02 serializer path (FST spike → JDK serialization
  → Apache Fury → Kryo); per-process stores only.
- Nothing else in the table above.
