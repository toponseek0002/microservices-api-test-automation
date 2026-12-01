#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p reports
docker compose up -d --build --wait db inventory orders
docker compose build newman
docker compose run --rm --no-deps newman run postman/order-inventory.postman_collection.json -e postman/docker.postman_environment.json -r cli,junit,json --reporter-junit-export reports/newman.xml --reporter-json-export reports/newman.json --timeout-request 10000
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d orders -f /checks/orders.sql | tee reports/orders-sql.txt
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d inventory -f /checks/inventory.sql | tee reports/inventory-sql.txt
