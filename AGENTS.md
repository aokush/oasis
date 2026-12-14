# Oasis Agent Instructions

These rules govern agent and contributor work in this repository. The
project constitution at `.specify/memory/constitution.md` is the
canonical governance document and prevails over this file on conflict.

## Build & Validation

- Write tests first and observe the intended failure before changing production code; bug fixes start with a reproducing test.
- Run the full build with `mvn -B package` and keep the whole test suite green before proposing a change for merge.
- Maintain 100% line and branch coverage of `src/main` as measured by JaCoCo; never lower coverage or weaken tests to pass.
- Keep the project's configured Checkstyle rules at zero violations over main and test sources; warnings are defects.
- Keep generated Javadoc clean and accurate for every public type and member.
- Treat Oasis as an open-source library: preserve public API and `java.util` contract behavior within a major version.
- Keep known critical or high dependency vulnerabilities at zero at merge, or record a dated exception with a tracked follow-up.

## Git Workflow

- Use focused commits in Conventional Commit style, for example `docs:`, `fix:`, or `feat:`.
- Do not force-push to the main branch.
- Include an explicit constitution-compliance statement in every pull request covering API compatibility, coverage, and style.
- Reviewers must reject changes that delete, skip, or weaken tests or quality gates to get a green build.

## Release Workflow

- Never publish a release artifact that fails any quality gate.
- Attach source and Javadoc artifacts to every release.
- Ship breaking API, behavioral, serialization, or Java-baseline changes only in a major-version release with release notes and migration guidance.
- Keep runtime dependencies minimal, version-pinned, and license-compatible; justify any addition or replacement.
- Remove the temporary Sync Impact Report from the constitution before committing an amended constitution.
