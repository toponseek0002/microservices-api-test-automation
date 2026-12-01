# API and Microservices Test Automation with Database Validation

[![API and database validation](https://github.com/toponseek0002/microservices-api-test-automation/actions/workflows/verify.yml/badge.svg?branch=main)](https://github.com/toponseek0002/microservices-api-test-automation/actions/workflows/verify.yml)

A Spring Boot demo that verifies order and inventory behavior with Postman/Newman and queries each service's PostgreSQL database directly to check what was persisted. The demo uses synthetic inventory and order data.

## What the suite covers

- API contract checks: HTTP status, response payload and business decisions.
- Cross-service workflow: an order and its inventory reservation use the same business ID.
- Idempotency: replaying the same order does not deduct stock twice; conflicting payloads are rejected.
- Negative cases: invalid quantity, insufficient stock and absent records.
- Independent persistence checks: SQL verifies both databases against explicit expected IDs, decisions, quantities and stock, without relying on the application APIs.

## Architecture

```mermaid
flowchart LR
    T[Postman / Newman] --> O[Order Service]
    T --> I[Inventory Service]
    O -->|Reservation request| I
    O --> OD[(Orders database)]
    I --> ID[(Inventory database)]
    S[Independent SQL checks] -.-> OD
    S -.-> ID
```

Two Spring Boot processes own separate PostgreSQL databases on one local instance for simplicity. Requests use a stable UUID. The inventory service performs a conditional stock update in a local transaction. Rejected reservations are stored for deterministic replay. The order service stores its own decision in a separate transaction. Neither service queries the other service's database.

## Run the demo

Use Docker Desktop in Linux container mode or Docker Engine with a Compose plugin that supports `up --wait`. The initial build requires internet access to download images and dependencies. Reserve local ports 8080 for Orders and 8081 for Inventory. PostgreSQL runs on the Compose network and uses disposable demo credentials.

From the repository root, on Windows PowerShell:

```powershell
.\scripts\verify.ps1
```

On Linux/macOS:

```bash
bash scripts/verify.sh
```

On a fresh database volume, the fixture seeds 10 units of `DEMO-001`. The collection runs 15 requests in order. The SQL checks require a confirmed order for 3 units, a rejected order for 9 units, the two matching reservation decisions, and 7 units of remaining stock.

To run the same API suite interactively, import `postman/order-inventory.postman_collection.json` and `postman/local.postman_environment.json`, select the local environment, and run the collection from the beginning against a fresh fixture. Then run the two SQL checks independently:

```bash
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d orders -f /checks/orders.sql
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d inventory -f /checks/inventory.sql
```

For a repeat run, reset the fixture before running the script again. In this repository, `docker compose down -v` deletes the disposable demo database volume. Use `docker compose down` to shut down the stack and keep its database volume.

## Test design

| Scenario | API evidence | Independent database evidence |
|---|---|---|
| Successful order | Confirmed order, matching reservation | Expected rows, SKU and quantity in both databases |
| Idempotent replay | Same result; stock remains 7 | Exactly two total orders/reservations after suite; reserved quantity is 3 |
| Conflicting order ID | HTTP 409 | Original confirmed row unchanged |
| Invalid quantity | HTTP 400; reads return 404 | Invalid ID absent in both databases |
| Insufficient stock | Rejected order and reservation | Rejected rows persisted; stock remains 7 |

## Reports and CI

| Output | Contents |
|---|---|
| `reports/newman.json` | Requests, executed assertions and failure details |
| `reports/newman.xml` | JUnit XML for reporting tools |
| `reports/orders-sql.txt` | Orders database checks and persisted decisions |
| `reports/inventory-sql.txt` | Inventory database checks, reservation decisions and remaining stock |

The [GitHub Actions workflow](.github/workflows/verify.yml) runs the Bash verification script on pushes, pull requests and manual dispatches. It uploads available reports, the verification transcript and Compose service logs as `api-database-validation`, then removes the disposable CI database volume.

## Trade-offs and boundaries

Each service commits its own transaction. If inventory commits and the order transaction fails, replaying the same UUID can recover the reservation decision. This suite covers sequential requests and persisted state. Automatic reconciliation, injected failures and concurrency are outside its coverage.

## Verification status

![Local Docker Desktop run showing 47 Newman assertions with zero failures and passing SQL checks for Orders and Inventory](docs/test-results.png)

See [verification results](VERIFICATION.md) for the measured outcomes and the status of the GitHub-hosted workflow.
