# Data Model: Low-Latency Serialization

Design view of the spec's key entities for `003-low-latency-serialization`. No public
types change; this model describes internal segment storage, its formats, and the
migration lifecycle. (`contracts/segment-format.md` is the normative framing contract.)

## Entities

### Collection Element (existing, contract unchanged)

| Attribute | Rule |
|-----------|------|
| Type bound | `E extends Serializable` (public API, FR-002/FR-004/FR-006) |
| Round-trip guarantee | Value, ordering within its segment, null positions, and equality preserved; reference identity across a disk round-trip is not promised (as today) |
| Supported surface | Nulls, empty strings/collections, nested collections, polymorphic subtypes, shared/circular references, records, `Externalizable`/custom-`writeObject` types (Fory native mode) |

### Persisted Collection Segment (existing, format changes)

| Attribute | Rule |
|-----------|------|
| Identity | Store-relative file name `segment-<id>` under the collection's store path (naming unchanged) |
| Payload | The segment's element data object (list data for `SegmentedOasisList`; map data for the map implementations) — same object shape as today |
| Format | `LegacyJavaSer` (pre-upgrade files: raw Java-serialized payload, no header) or `ForyV1` (magic + version header + Fory bytes) |
| Dirty/cached state | `SegmentContext` semantics unchanged: dirty payloads are written on overflow/eviction; cached segments may skip file IO exactly as today |
| Validity | Readable iff framing is intact and fully decodable; truncated/corrupt data is an error, never partial validity (FR-007) |

### Serialized Representation (segment file framing)

| Attribute | Rule |
|-----------|------|
| Layout | `[magic][formatVersion][Fory payload bytes]` for `ForyV1`; legacy files have no header |
| Exposure | Internal only; never returned through public API (clarification Q1) |
| Space | ForyV1 files must be no larger than equivalent legacy files (SC-007) |

### Legacy Stored Data (migration source)

| Attribute | Rule |
|-----------|------|
| Contents | Java-serialized segment payloads (segment files) and Java-serialized container streams (whole-collection `writeObject` snapshots) written by previous versions |
| Readability | Decodable by the legacy path exactly once per segment (FR-005) |
| Replacement | After successful decode, rewritten as `ForyV1` via temp file + atomic move; original replaced only on full success |
| Failure | Original legacy file retained untouched; error surfaced; no partially converted data visible (FR-007) |

### SegmentSerializer (new internal component, package-private)

| Operation | Contract |
|-----------|----------|
| `writeSegment(payload, path)` | Bytes framed as `ForyV1`; written via temp file + atomic move (no torn segment files); all streams closed on every path (FR-008) |
| `readSegment(path)` | Header match → Fory decode. No match → legacy decode, migrate-rewrite, return payload. Decode failure → documented error, file untouched |
| Container embedding | `writeObject` embeds payloads as length-prefixed Fory bytes behind a format marker; `readObject` accepts marker (new) or legacy stream objects (migration) |
| Fory instance | Single shared `ThreadSafeFory` (native mode, registration not required, compatible default); created once, never per operation |

## Lifecycle & State Transitions (per segment)

```text
LEGACY (JavaSer file)
  │  first access: decode legacy → payload in memory
  ▼
MIGRATING ── write temp ForyV1 ──fail──▶ LEGACY retained + error surfaced (FR-007)
  │ success (atomic move)
  ▼
FORY_V1 ── read (Fory decode) ──▶ payload; no rewrite
  ▲
  │ (new segments are born here: overflow writes ForyV1 directly)
NEW ── writeSegment ──▶ FORY_V1
```

Rules:

- Migration is per-segment on first access after upgrade (clarification Q2); never a
  whole-store upfront rewrite, never permanent dual-format.
- A segment transitions `LEGACY → FORY_V1` at most once; already-`FORY_V1` segments are
  never rewritten on read.
- Failure at any step leaves the on-disk bytes either fully legacy or fully `FORY_V1` —
  never a torn mix (temp-file + atomic move; FR-007/FR-008).
- One-way: `FORY_V1` segments are not readable by pre-upgrade builds (see plan
  Constitution Check obligation — release notes must state this).

## Relationships

- `Collection 1 ─── * PersistedCollectionSegment` (ordered by segment id; iteration order
  across segments is the collection's public contract, FR-002).
- `PersistedCollectionSegment 1 ─── 1 SerializedRepresentation` (its on-disk bytes).
- `LegacyStoredData 1 ─── 1 PersistedCollectionSegment` (a pre-upgrade segment until migrated).
- `SegmentSerializer * ─── 1 ThreadSafeFory` (shared singleton; many segment operations,
  one serializer instance).
- `CollectionElement * ─── * PersistedCollectionSegment` (elements live inside segment payloads).
