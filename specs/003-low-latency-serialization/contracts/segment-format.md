# Contract: Segment Storage Format & Public API Preservation

Normative contract for `003-low-latency-serialization`. Two halves: (1) the public API
contract, which must not change; (2) the internal on-disk segment format, which changes
from Java Serialization to Fory with automatic migration.

## 1. Public API contract (unchanged)

- `OasisCollection`, `OasisList<E extends Serializable>`, `OasisMap<K extends Serializable, V extends Serializable>`
  and their segmented implementations keep identical signatures, documented behavior,
  iteration/equality/null/bounds/exception semantics (`java.util` contracts).
- No public type, method, or constructor is added, removed, or renamed. In particular, no
  public collection-to-bytes serialization API is introduced (clarification Q1).
- The `Serializable` element bound remains part of the contract.
- Thread-safety characteristics per class remain as documented.
- The existing test suite passes without modification (SC-004/SC-006).

## 2. Segment file format

Applies to the per-segment files written under each collection's store path
(`segment-<id>` names unchanged, FR-009).

### ForyV1 (current format)

```text
offset 0..3   magic: ASCII "OASF" (4F 41 53 46)
offset 4      format version: 0x01
offset 5..    payload: Fory-serialized segment payload object, to end of file
```

- Payload object is the same logical data as today (the segment's list/map data object);
  only its encoding changes.
- Java serialization streams begin with `AC ED 00 05`, never `OASF`, so format detection
  is unambiguous: leading `OASF` ⇒ Fory path; otherwise ⇒ legacy path (§3).
- Unknown future version byte ⇒ documented error (do not attempt decode).

### Legacy JavaSer (pre-upgrade files)

- Raw `ObjectOutputStream` payload with no header, exactly as written by previous versions.
- Readable by the new version for migration only (§3); never written by the new version.

## 3. Migration contract (first-access, one-time)

On reading a legacy segment:

1. Fully decode the legacy payload.
2. Rewrite it as ForyV1 via a temporary file in the same directory, then atomically move
   it over the legacy file. The legacy bytes remain intact until the move succeeds.
3. Return the decoded payload; subsequent reads take the Fory path.

Failure at any step leaves the original legacy file untouched, surfaces a documented
error, and never exposes partially converted data as valid (FR-007). Migration is
per-segment on first access after upgrade; there is no explicit migration API and no
permanent dual-format mode (clarification Q2). `FORY_V1` segments are not readable by
pre-upgrade builds — release notes must state this (see plan Constitution Check).

## 4. Container stream contract (`writeObject`/`readObject`)

Whole-collection Java serialization of the segmented classes remains supported (the
classes are `Serializable`), with segment payloads embedded efficiently:

- New streams write a format marker followed, per segment, by length-prefixed Fory bytes
  (scalars/tracker via stream primitives as today).
- Reading a new stream decodes Fory payloads and rewrites segment files in ForyV1.
- Reading a legacy stream (segment payloads as stream objects) follows §3 semantics:
  decode, migrate segment files on first access, preserve all contents exactly.

## 5. Error contract

| Condition | Behavior |
|-----------|----------|
| Truncated/corrupt segment bytes | Documented `IOException` (wrapped cause); no partial payload returned |
| Unknown format version | Documented `IOException`; file untouched |
| Migration write failure (e.g., disk full, read-only store) | Documented error; legacy file retained; nothing partially converted |
| Missing segment file | Existing behavior preserved (logged/empty per current code paths) |

All streams/files are closed on success, failure, and abandonment; no temporary
migration files remain after success or failure (FR-008).

## 6. Serializer contract (internal)

- Single shared `ThreadSafeFory`: native mode, class registration not required,
  compatible mode default. Created once per JVM by the package-private codec; never
  created per operation, never exposed publicly.
- Codec operations are safe for concurrent use; collection-level thread-safety remains
  whatever each class documents.
- Segment bytes are trusted local data only (own store path); this codec must not be used
  to decode externally supplied payloads.
