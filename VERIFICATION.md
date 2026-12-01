# Verification results

## Fact

On 2026-12-01, `scripts/verify.ps1` passed on Windows Docker Desktop with Linux containers and a fresh PostgreSQL volume. Docker Engine was 29.8.0 and Docker Compose was v5.5.1.

| Check | Observed result |
|---|---|
| Newman 6.2.1 | 15 requests and 47 assertions, with zero failures |
| JUnit export | 47 test cases across 15 suites, with zero failures, errors or skips |
| Orders SQL | One `CONFIRMED` order for 3 units and one `REJECTED` order for 9 units |
| Inventory SQL | One `RESERVED` reservation for 3 units and one `REJECTED` reservation for 9 units. `DEMO-001` had 7 units remaining |
| Invalid request | The invalid UUID was absent from both databases |
| GitHub Actions configuration | `actionlint` 1.7.12 reported zero errors |

The initial PowerShell run passed the API assertions and SQL checks but omitted the Newman report files. Quoting the reporter list as one PowerShell argument restored both exports. Both verification scripts now require nonempty Newman reports before returning success.

## Unknown

The workflow's execution on a GitHub-hosted runner, including the artifact upload, has yet to be verified. See [README](README.md) for the suite's coverage and reproduction commands.
