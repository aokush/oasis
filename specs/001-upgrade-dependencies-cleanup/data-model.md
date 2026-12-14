# Data Model: Upgrade Dependencies, Java & Cleanup

This feature changes no library domain objects, schemas, or persisted
formats. The model below covers the feature's own tracking entities
(spec Key Entities) plus the one existing lifecycle that the
compatibility decisions touch.

## Dependency Inventory

One record per declared component; the evidence artifact for
FR-001/FR-002 and SC-002.

| Field | Type / allowed values | Rules |
|---|---|---|
| Component | Maven `groupId:artifactId`, build plugin, Maven itself, or CI action | Unique per record; every declared component appears exactly once |
| Scope | `runtime` \| `test` \| `build` \| `ci` | `runtime` for shipped transitive deps; only FST (or its replacement) may occupy it |
| Current version | version string at feature start | From pre-change pom/CI |
| Target version | latest stable at implementation start, or `n/a (removed)` | Re-verified at implementation start (snapshot in research.md R-08) |
| Disposition | `upgraded` \| `removed` \| `replaced` \| `justified-exception` | `replaced` for nexus-staging → central-publishing and (conditionally) FST → JDK serialization; `justified-exception` requires Rationale + follow-up |
| Justification | text, required unless `upgraded` | Dated; exception records a tracked follow-up |
| License | license name (e.g. MIT/Apache-2.0) | Required for every record; verified when the inventory is built (2026-12-14 clarification); must be license-compatible per FR-012 |
| Max known severity | `none` \| `low` \| `medium` \| `high` \| `critical` | From `security-audit` scan; `high`/`critical` only with a documented dated exception (FR-002) |
| Verified at | ISO date | Date latest-stable check and vulnerability scan were run |

Validation rules:

- 100% of declared components have a record (SC-002).
- Every record carries a License value verified at inventory build
  time (FR-012, 2026-12-14 clarification).
- Zero records end `upgraded` below latest stable without
  `justified-exception` + justification.
- The sole `runtime` record follows R-02: upgrade in place, or
  replacement on verified incompatibility (JDK serialization, then
  Apache Fury first / Kryo second — 2026-12-14) — never a silent pin.

## Java Baseline

| Field | Value | Rules |
|---|---|---|
| Primary build JDK | 25 (latest LTS) | Build tooling/developer JDK; CI job on 25 |
| Minimum supported runtime | 21 (previous LTS) | Bytecode level via `<release>21</release>`; CI job on 21 |
| Supported window | [21, 25] | Stated identically in poms/docs/Javadoc (FR-013/FR-014) |
| Release version | 2.0.0 (current 2.0.0-SNAPSHOT) | Major-version release for this transition (FR-013, 2026-12-14 clarification: use current) |

State transition: `Java 8 (current)` → `window [21, 25]` exactly
once, at merge of this feature, shipped as a major-version release.
Consumers below 21 are dropped by that transition (breaking,
announced — FR-013); no reverse transition exists within the release.

## CI Configuration

| Field | Value | Rules |
|---|---|---|
| Service | GitHub Actions only | `.travis.yml` absent; zero `travis` references in active config (FR-008) |
| Triggers | push + pull request to default branch | |
| Matrix | temurin JDK [21, 25], both blocking | Failure on either blocks merge (clarification Q5) |
| Build command | `./mvnw -B package` (+ JaCoCo check in lifecycle) | Same command locally and in CI (FR-008) |
| Audit step | `security-audit` profile with NVD key from CI secret | Evidence report retained per run; missing NVD key blocks merge unless dated exception recorded (2026-12-14 clarification) |

## Segment Store (existing, unchanged lifecycle)

Disk-overflow working storage under `${java.io.tmpdir}/oasis-collection/<pid>/`,
created per process and removed on cleanup/exit (background
directories queue in the segmented classes). Invariants preserved by
this feature: within-run write/read round-trips identical (FR-004);
no cross-version on-disk compatibility is promised (spec assumption);
files are closed before removal on every path (Constitution
Principle V). If R-02 Step 2 fires, the store's wire format changes
with the serializer — permitted because stores never outlive the
writing process/release boundary in supported use.
