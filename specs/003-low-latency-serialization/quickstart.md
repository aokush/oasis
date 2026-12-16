# Quickstart: Validating Low-Latency Serialization

Runnable validation scenarios for `003-low-latency-serialization`. Implementation details
belong in `tasks.md`/source; this guide only lists commands and expected outcomes.
Framing rules: `contracts/segment-format.md`. Entities/lifecycle: `data-model.md`.

## Prerequisites

- JDK 21 (minimum) — and JDK 25 if available for the second CI matrix leg.
- Maven (project wrapper state as-is; build with system `mvn`).
- Clean checkout on branch `003-low-latency-serialization`.

## Scenario 1 — Full build and quality gates (SC-004, SC-005)

```bash
mvn -B package
```

Expected: BUILD SUCCESS; full JUnit suite green with zero failures/skips; JaCoCo reports
100% line and branch coverage; Checkstyle zero violations; Javadoc clean. Repeat with the
other JDK (`JAVA_HOME` pointing at JDK 25) — same result (Surefire `--add-opens` for
`java.lang.invoke` is configured in `pom.xml` by the implementation).

## Scenario 2 — Segment round-trip at scale (SC-001, SC-007; US1)

Run the existing segmented-collection suites (they already force memory-to-disk overflow,
boundary sizes, nulls, and iteration/compaction):

```bash
mvn -B test
```

Expected: all pre-existing tests pass unmodified; collections crossing segment thresholds
(including empty and null-containing cases) round-trip exactly; on-disk segment files use
the `ForyV1` framing (leading `OASF` magic, see contract §2) and occupy no more space
than legacy files for equivalent data.

## Scenario 3 — Legacy migration on first access (SC-003; US2)

1. With a pre-change build (or legacy fixtures/tests), create a store containing
   Java-serialized segments: empty, boundary-size, and multi-segment collections.
2. Open the same store path with the new build and access each collection once.
3. Re-open and verify contents, ordering, and null positions are identical; inspect the
   segment files — each accessed segment is now ForyV1-framed.

Expected: zero element loss/corruption; escaping one access per collection migrates it;
unaccessed legacy segments remain untouched until first access; a deliberately corrupted
or truncated legacy segment fails with a documented error and leaves its file intact.

## Scenario 4 — Comparative performance evidence (SC-001, SC-002)

On one machine, with representative elements (small objects, strings, numbers) and
kilobyte-to-megabyte collections, compare old (Java Serialization) vs new (Fory) segment
write/read and overflow-operation latencies. The measurement protocol is fixed in the
spec (Assumptions): representative mix = 50% small POJOs (a few String/long/int
fields), 30% Strings, 20% boxed numbers; sizes = 10,000, 100,000, and 1,000,000
elements; per size, 3 warmup runs + 5 measured runs with medians reported; old and
new measured back-to-back on the same machine/JDK. Record: elements processed per
second (new ≥ 5x old) and p99 overflow latency (new ≥ 75% lower). Attach the numbers
to the PR alongside the constitution-compliance statement; do not assert wall-clock
ratios in JUnit.

## Scenario 5 — Dependency & vulnerability audit (stewardship obligation)

```bash
mvn -B -Psecurity-audit dependency-check:check
```

Expected (with `NVD_API_KEY` available): zero known critical/high vulnerabilities in the
final dependency set including `org.apache.fory:fory-core:1.7.8`, or a dated exception
with tracked follow-up recorded in the PR. Confirm `pom.xml` pins Fory 1.7.8 in compile
scope (the sole runtime dependency) with an Apache-2.0 license.
