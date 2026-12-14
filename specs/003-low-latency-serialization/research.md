# Research: Low-Latency Serialization (Apache Fory 1.7.8)

Phase 0 output for `specs/003-low-latency-serialization`. Each topic records the decision,
rationale, and alternatives considered. Sources: Apache Fory 1.7 Java docs
(fory.apache.org/docs/object-serialization/java), Maven Central listing for
`org.apache.fory:fory-core:1.7.8`, and the Oasis codebase (`pom.xml`, segmented classes).

## 1. Serializer library and version

- **Decision**: Adopt `org.apache.fory:fory-core:1.7.8` as the sole runtime dependency
  (compile scope, version-pinned in `pom.xml`).
- **Rationale**: The feature input mandates Fory 1.7.8; the clarification session approved a
  new runtime dependency when justified, license-compatible, and version-pinned. Version
  1.7.8 is published on Maven Central (Nov 2026) and its docs state fory-core supports
  Java 8+, covering Oasis's Java 21 baseline, including Java records (17+). License is
  Apache-2.0 (ASF), compatible with this MIT project. Maven Central/repo listings show no
  known vulnerabilities for 1.7.8; the OWASP `security-audit` profile remains the merge gate.
- **Alternatives considered**: JDK-only hand-rolled codec (rejected by clarification Q4 —
  high risk of missing the 5x/75% targets across arbitrary types); Kryo (capable, but the
  plan input selects Fory); keeping Java Serialization (the defect being fixed).

## 2. Serialization mode: native vs xlang

- **Decision**: Native mode (`.withXlang(false)`).
- **Rationale**: Oasis is Java-only and internal-only (clarification Q1); payloads never
  leave the JVM/store. Fory docs explicitly recommend native mode when replacing JDK
  serialization and note it supports JDK custom-serialization semantics, `Externalizable`,
  and a broader JVM object surface — exactly the arbitrary-`Serializable` element contract
  (FR-004). Xlang mode exists for cross-language payloads, which are out of scope.
- **Alternatives considered**: Xlang mode (rejected — no cross-language requirement;
  narrower Java object surface, no benefit here).

## 3. Class registration

- **Decision**: Disable required class registration (`.requireClassRegistration(false)`).
- **Rationale**: Segment elements are arbitrary consumer `Serializable` types (FR-004);
  they cannot be pre-registered. With registration not required, Fory falls back to
  class-name metadata and serializes any supported type — a modest size/speed cost,
  acceptable against the JVM-fallback behavior of Java Serialization. Registration is
  documented as optional overhead reduction, not a correctness requirement.
- **Alternatives considered**: Registration-required + registering JDK/collection types
  only (rejected — user element types would fail at runtime). Per-type registration APIs
  (rejected — speculative public surface; elements are unknown at build time).

## 4. Compatible (schema-evolution) mode

- **Decision**: Leave compatible mode at its default (enabled).
- **Rationale**: Element types are consumer-owned and evolve across application versions
  while a store directory may be reopened; compatible mode tolerates field addition/
  removal. The modest overhead vs `.withCompatible(false)` is accepted; the performance
  targets (SC-001/SC-002) are expected to hold with the JIT native codec, and compatibility
  is the safer default for correctness (FR-004). Cross-format (Java-Ser → Fory) migration
  is handled by the legacy reader, not by Fory schema evolution.
- **Alternatives considered**: Compatible off (smaller/faster, but brittle under element
  evolution; revisit only if measurements miss SC targets).

## 5. Instance lifecycle and thread safety

- **Decision**: One shared `ThreadSafeFory` singleton built via
  `Fory.builder()...buildThreadSafeFory()`, owned by the internal segment codec.
- **Rationale**: Fory docs warn that creation is not cheap and instances must be reused,
  never built per operation; single-thread `Fory` instances are not safe for concurrent
  use. `buildThreadSafeFory()` is the documented default choice (pooled instances,
  virtual-thread friendly). Oasis's documented per-class thread-safety characteristics are
  unchanged (spec assumption); the codec merely makes its own sharing safe.
- **Alternatives considered**: Per-call `Fory` construction (rejected — cost destroys the
  latency goal); `ThreadLocal<Fory>` (viable, but docs prefer the pooled
  `ThreadSafeFory` as default; pool avoids pinning instances to long-lived threads).

## 6. Segment framing and legacy migration

- **Decision**: Segment files get a small header (magic bytes + format version) followed
  by Fory bytes of the payload object (same payload object as today: the segment's
  `List`/map data). On read: matching header → Fory decode; absent/foreign header →
  legacy Java-deserialization, then rewrite as Fory via temp-file + atomic move before
  returning the payload. Container `writeObject`/`readObject` embed segment payloads as
  length-prefixed Fory bytes behind a format marker, with a legacy-stream read path.
- **Rationale**: Header framing makes format detection deterministic (no try/catch blind
  probing) and versionable for future formats. Temp-file + atomic replace guarantees a
  failed/interrupted migration never destroys legacy data (FR-005/FR-007, Principle V:
  never present partial data as valid; original retained on failure). Migration happens
  on first access per segment (clarification Q2) — automatic, invisible, one-time.
- **Alternatives considered**: Probe-by-attempt (catch Fory failure, retry Java-Ser —
  rejected: ambiguous errors, wasted work, obscure corruption handling); migrate-all-at-open
  (rejected — stalls first use on whole-store rewrite; Q2 chose per-segment first access);
  dual-format forever (rejected by Q2 — permanent complexity).

## 7. JDK 25 runtime note

- **Decision**: Add `--add-opens java.base/java.lang.invoke=ALL-UNNAMED` to the Surefire
  test JVM arguments; document the same flag for downstream JDK 25 users.
- **Rationale**: Fory 1.7 docs recommend opening `java.lang.invoke` on JDK 25+ to avoid
  the Unsafe fallback (required if Unsafe access is denied). Oasis CI runs JDK 21 and 25;
  the flag is harmless where unneeded and keeps JIT code generation on the supported path.
  JDK 21 needs no flags. This is a build-config/docs change, not a public API change.
- **Alternatives considered**: Rely on Unsafe fallback (rejected — deprecated path,
  breaks under `--sun-misc-unsafe-memory-access=deny`).

## 8. Performance verification approach

- **Decision**: Verify SC-001/SC-002 by same-machine comparative measurement over the
  representative workload (small objects/strings/numbers, KB–MB collections), recorded as
  PR evidence; correctness enforced by the existing-plus-new JUnit suites (test-first).
- **Rationale**: Fory's JIT-generated codecs and compact encoding target exactly the JDK
  Serialization overhead (reflection + stream metadata) being removed, making 5x
  throughput and 75% lower p99 plausible; but library CI must not gate on wall-clock
  ratios (flaky). Relative, same-machine measurement matches clarification Q3; numbers
  belong in the PR description/constitution-compliance statement.
- **Alternatives considered**: JUnit assertions on elapsed time (rejected — nondeterministic
  gates); absolute latency budgets (rejected by Q3 — hardware-dependent).

## 9. Security posture

- **Decision**: Treat segment files as trusted local data; codec stays internal and
  package-private; no public deserialization entry point is added.
- **Rationale**: Clarification Q1 scoped serialization to Oasis's own store path (FR-009:
  data stays within the configured location). Fory's security guidance targets decoding
  externally supplied payloads — a surface this feature explicitly does not create.
  Registration-off is therefore acceptable here; it must never be reused for untrusted input.
- **Alternatives considered**: Treat store files as untrusted / require registration
  (rejected — incompatible with arbitrary element types and with the internal-only scope).

## 10. Elements coverage (correctness surface)

- **Decision**: Rely on Fory native mode for nulls, empty collections, nested collections,
  polymorphism, shared/circular references, and JDK-semantics types (records,
  `Externalizable`, custom `writeObject` elements); cover each with round-trip tests.
- **Rationale**: FR-004 requires every currently-permitted `Serializable` element type to
  keep working; native mode is documented to preserve object-graph semantics (shared and
  circular references, polymorphism). Edge cases from the spec (nulls, boundaries,
  corruption, disk exhaustion) map to explicit tests in the tasks phase.
- **Alternatives considered**: Restricting element types to a Fory-friendly subset
  (rejected — breaking public contract, FR-006).
