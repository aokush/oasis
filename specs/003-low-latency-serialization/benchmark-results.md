# Benchmark Evidence (SC-001, SC-002, SC-007)

Comparative segment write/read measurements for `003-low-latency-serialization`,
taken per the fixed protocol in `spec.md` Assumptions (mix = 50% small POJOs /
30% Strings / 20% boxed numbers; sizes 10k/100k/1M; 3 warmup + 5 measured runs,
medians; old and new back-to-back, same machine/JDK). Recorded for the PR;
never asserted in JUnit (per protocol).

Environment: Linux 7.0.0-48-generic x86_64, 8 cores, `/tmp` on tmpfs,
OpenJDK 21.0.13.1, heap `-Xmx2g`. Harness: throwaway `SegmentBench` (same
package as the codec, run against `target/classes` + `fory-core` 1.7.8);
each measured iteration writes a fresh segment file and reads it back
(production flush semantics — cleanup outside the timed region).

Two baselines are reported deliberately:

1. **Production path** — old: `ObjectOutputStream(new FileOutputStream(...))`
   streamed to the segment file (exactly the pre-change `writeSegment`/
   `getSegmentFromStore` plumbing) vs new: `SegmentSerializer.writeSegment`/
   `readSegment`. This is the before/after users experienced (SC-001 wording:
   "including disk segment write/read").
2. **Codec-intrinsic** — in-memory bytes both sides (`ByteArrayOutputStream`
   vs `SegmentSerializer.serializePayload`), plumbing equalized.

## Production-path round-trip (serialize + write + read + deserialize), median of 5

| Size | Old (Java Ser) | New (Fory) | Speedup |
|------|---------------|------------|---------|
| 10,000 | 73.0 ms (137,046 el/s) | 4.0 ms (2,530,458 el/s) | **18.5×** |
| 100,000 | 701.7 ms (142,518 el/s) | 11.5 ms (8,660,231 el/s) | **60.8×** |
| 1,000,000 | 7,331 ms (136,401 el/s) | 112 ms (8,937,388 el/s) | **65.5×** |

Second consecutive run: 16.4× / 44.4× / 58.7×. All sizes ≥ 5× (SC-001 ✓).

## Codec-intrinsic round-trip (in-memory), median of 5

| Size | Old (Java Ser) | New (Fory) | Speedup |
|------|---------------|------------|---------|
| 10,000 | 15.1 ms | 1.8 ms | 8.2× (run 2: 4.8× — ms-scale noise) |
| 100,000 | 62.8 ms | 9.9 ms | 6.3× (run 2: 7.5×) |
| 1,000,000 | 1,096 ms | 92 ms | 12.0× (run 2: 10.6×) |

≥5× at 100k/1M in every run; 10k straddles the threshold run-to-run
(4.8×–8.2×) because ~2 ms operations are noise-dominated. Supporting
microbench (1M payload, serialize-only): `ObjectOutputStream`→
`FileOutputStream` 2.77–2.81 s vs →`ByteArrayOutputStream` 0.70–0.76 s vs
→`BufferedOutputStream` 0.61–0.83 s; raw 22k×1KB writes to tmpfs = 0.037 s.
The legacy production plumbing itself accounts for ~3.7× of the
production-path gap; the codec accounts for the rest.

## Overflow latency p99 (SC-002)

200 individual fresh-file round-trips per impl at 10,000 elements
(10 warmup iterations excluded):

| | p50 | p99 |
|--|-----|-----|
| Old | 65.8 ms | 84.1 ms |
| New | 1.6 ms | 3.0 ms |

p99 reduction **96.4%** in both runs (requirement ≥75% ✓).

## Space (SC-007)

| Size | Java Ser bytes | Fory bytes | Ratio |
|------|---------------|------------|-------|
| 10,000 | 212,376 | 138,022 | 0.650 |
| 100,000 | 2,201,376 | 1,466,963 | 0.666 |
| 1,000,000 | 22,811,376 | 15,476,363 | 0.678 |

New ≤ old at every size (SC-007 ✓).

## Notes

- Round-trip equality of every payload was asserted in-harness before timing.
- The new-code fast path writes brand-new segment files directly and keeps
  temp-file + atomic-move for replacements/migration (contract §3); measured
  here on the flush (new-file) path.
- Figures will vary by machine/filesystem; ratios at 100k+ are stable across
  runs, while 10k codec-only medians are noise-sensitive (see table).
