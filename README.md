# Microservices API Test Automation

A small, independently reproducible engineering demo for validating business outcomes across APIs and PostgreSQL. It uses synthetic inventory and order data; it is not a reconstruction of any customer system.

## What the demo proves when the suite passes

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

Prerequisites: Docker Desktop (Linux containers) or Docker Engine with Compose v2 supporting `up --wait`. Internet access is required to retrieve pinned build dependencies and images. Ports 8080 and 8081 must be free. All services are local-only; credentials are disposable demo credentials, not production secrets.

From the repository root, on Windows PowerShell:

```powershell
.\scripts\verify.ps1
```

On Linux/macOS:

```bash
bash scripts/verify.sh
```

The first run starts a fresh demo database seeded with 10 units of `DEMO-001`. The collection runs 15 requests in order. Expected result after the suite: one confirmed order for 3 units, one rejected order for 9, exactly one successful reservation, and 7 units remaining. The independent SQL assertions fail the run if the persisted state differs. These are expected outcomes, not measured results.

To run the same API suite interactively, import `postman/order-inventory.postman_collection.json` and `postman/local.postman_environment.json`, select the local environment, and run the collection from the beginning against a fresh fixture. Then run the two SQL checks independently:

```bash
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d orders -f /checks/orders.sql
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d inventory -f /checks/inventory.sql
```

**Repeat runs:** this suite intentionally uses fixed UUIDs and a clean fixture. To reset, run `docker compose down -v` **only in this disposable demo directory** (deletes its demo database volume), then rerun the verification script. For normal shutdown without resetting data, use `docker compose down`.

## Test design

| Scenario | API evidence | Independent database evidence |
|---|---|---|
| Successful order | Confirmed order, matching reservation | Expected rows, SKU and quantity in both databases |
| Idempotent replay | Same result; stock remains 7 | Exactly two total orders/reservations after suite; reserved quantity is 3 |
| Conflicting order ID | HTTP 409 | Original confirmed row unchanged |
| Invalid quantity | HTTP 400; reads return 404 | Invalid ID absent in both databases |
| Insufficient stock | Rejected order and reservation | Rejected rows persisted; stock remains 7 |

Newman produces `reports/newman.json` and `reports/newman.xml`; direct SQL produces `reports/orders-sql.txt` and `reports/inventory-sql.txt`. The GitHub Actions workflow runs the same suite, archives evidence even on failure and cleans up the disposable CI database. Only publish a PASS claim after a successful actual run. No report is fabricated or pre-populated.

## Trade-offs and boundaries

The synchronous two-service workflow is a deliberate, small integration example. Separate database transactions are not atomic across services. If inventory commits but the order transaction fails, replaying the same UUID can reconcile the result; automatic reconciliation, compensation, timeouts under injected faults, and concurrent stress testing are outside the demonstrated suite. A durable orchestration/outbox pattern, authentication, per-service DB credentials, secret management and observability would be evaluated for production, not added merely to enlarge a demo. The API is not exposed publicly. There is no performance benchmark or production-readiness claim.

## Verification status

Source package prepared. End-to-end verification requires Docker, Maven dependencies, PostgreSQL and Newman. The local pure Java policy checks are limited to mapping inventory decisions and comparing request payloads; they are not integration results. See `VERIFICATION.md` for the evidence boundary.
