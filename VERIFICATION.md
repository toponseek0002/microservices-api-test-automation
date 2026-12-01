# Verification status

Integration status: NOT RUN in the authoring environment. No Docker, Maven, PostgreSQL or Newman available; network dependency resolution failed.

Next: run `scripts/verify.ps1` on a disposable Windows Docker environment or run the included GitHub Actions workflow. Save the actual JSON/JUnit reports and SQL outputs, record Git HEAD, and inspect failures rather than replacing or weakening assertions. Use only the verified counts and evidence in the public case study.

## Checks actually completed in authoring environment

- Java 21: compiled `OrderPolicy.java` and `OrderPolicyCheck.java` with `javac`; executed the check program: PASS, 6 assertions.
- XML: all three Maven POMs parsed.
- JSON: Postman collection and both environments parsed; 15 distinct requests and 47 planned assertions.
- JavaScript: all 15 Postman test scripts passed Node.js syntax checking. Postman runtime semantics have not been exercised.
- YAML: Compose and CI workflow parsed; shell script passed `bash -n`. Docker Compose validation and PowerShell execution have not been performed.
- SQL: checked fixture ID alignment with the collection; SQL was not executed or validated by PostgreSQL.

These checks do not establish that the full Spring Boot application builds or that integration tests pass.
