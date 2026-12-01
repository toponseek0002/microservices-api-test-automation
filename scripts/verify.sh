#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p reports
rm -f -- reports/newman.xml reports/newman.json reports/orders-sql.txt reports/inventory-sql.txt
docker compose up -d --build --wait db inventory orders
docker compose build newman
docker compose run --rm --no-deps newman run postman/order-inventory.postman_collection.json -e postman/docker.postman_environment.json -r cli,junit,json --reporter-junit-export reports/newman.xml --reporter-json-export reports/newman.json --timeout-request 10000
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d orders -f /checks/orders.sql | tee reports/orders-sql.txt
docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d inventory -f /checks/inventory.sql | tee reports/inventory-sql.txt
for report in reports/newman.xml reports/newman.json; do
  if [[ ! -s "$report" ]]; then
    printf 'Newman did not produce %s\n' "$report" >&2
    exit 1
  fi
done
