# Contract: Build & CI (target state)

The externally visible build agreement after this feature. Violations
are caught by CI on both matrix JDKs and by the quickstart checks.

## Commands (identical locally and in CI)

| Purpose | Command | Gate |
|---|---|---|
| Build + test | `./mvnw -B package` (JDK 21 or 25) | compilation clean; 641 tests pass (270-test baseline preserved plus coverage additions) |
| Style | folded into default lifecycle (`validate` → checkstyle `check`) | zero violations, main + test |
| Coverage | folded into default lifecycle (JaCoCo agent + report + check) | 100% line & branch of `src/main` |
| Vulnerability audit | `./mvnw -Psecurity-audit verify` (NVD key via env) | zero known CVSS ≥ 7.0 findings, else dated exception; missing NVD key blocks merge unless dated exception recorded (never silently skipped) |

## Platform agreement

- Maven: wrapper-pinned 3.10.2 (`./mvnw`); no system-Maven dependence.
- JDKs: temurin 21 and 25 in CI, both blocking; bytecode
  `<release>21</release>` from either JDK.
- CI: GitHub Actions (`.github/workflows/maven.yml`) is the only CI;
  `.travis.yml` and all Travis/coveralls configuration are absent.
- Release profile (publishing only): sources + Javadoc jars,
  GPG signing, deployment via
  `org.sonatype.central:central-publishing-maven-plugin` to Maven
  Central (replacing the dead OSSRH/nexus-staging path); release
  designation for this feature is major (Java baseline change).

## Determinism rules

- All plugin/dependency versions pinned in `pom.xml`
  (pluginManagement); no super-POM floating defaults.
- Latest-stable verification is an implementation-start snapshot
  recorded in the Dependency Inventory (data-model.md, including
  the License field per component), not a continuously moving
  target during the change; if re-verification finds a newer
  stable than the research.md snapshot, update every affected pin
  consistently before proceeding.
- Release version for this change is the current 2.0.0-SNAPSHOT,
  released as 2.0.0 (major). Test pass is measured by the Surefire
  "Tests run" count per JDK: 641 total, with the 270-test baseline
  preserved plus coverage additions.
