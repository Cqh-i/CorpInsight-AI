# Copilot Instructions

## Git Commit Convention

- Follow [Conventional Commits](https://www.conventionalcommits.org/) format: `<type>(<scope>): <description>`
- Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`, `build`, `ci`, `perf`, `revert`
- Subject line must not exceed 50 characters
- All commit messages (subject, body, footer) must be written in English

## General Coding Standards

- All code comments and log messages must be written in English.
- Evidence before code change: collect baseline metrics (logs, test results, repro steps) before any fix/refactor/optimization. After change, re-measure and report PASS/FAIL with diff. No change without data.
- Bug fix must include test: write a failing test first (reproduces the bug on old code), then fix root cause to make it pass. If truly untestable, document why and provide an alternative verification plan.
- Root cause only — no workarounds: identify ownership (frontend / backend / infra / config / third-party), fix at the source. No patching, swallowing errors, fake success, or hiding failures. Every fix must include acceptance criteria, regression test points, and observable metrics.
- Guard Clause: use early return / early throw for edge cases at the top of methods. Keep main logic at the outermost level. Avoid unnecessary if-else nesting.
