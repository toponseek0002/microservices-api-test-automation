$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
function Run-Docker { & docker @args; if ($LASTEXITCODE -ne 0) { throw "Docker command failed: $args" } }
New-Item -ItemType Directory -Force reports | Out-Null
$newmanReports = 'reports/newman.xml', 'reports/newman.json'
Remove-Item -LiteralPath ($newmanReports + @('reports/orders-sql.txt', 'reports/inventory-sql.txt')) -ErrorAction SilentlyContinue
Run-Docker compose up -d --build --wait db inventory orders
Run-Docker compose build newman
Run-Docker compose run --rm --no-deps newman run postman/order-inventory.postman_collection.json -e postman/docker.postman_environment.json -r 'cli,junit,json' --reporter-junit-export reports/newman.xml --reporter-json-export reports/newman.json --timeout-request 10000
& docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d orders -f /checks/orders.sql 2>&1 | Tee-Object -FilePath reports/orders-sql.txt
if ($LASTEXITCODE -ne 0) { throw 'Orders database validation failed' }
& docker compose exec -T db psql -X -v ON_ERROR_STOP=1 -U demo -d inventory -f /checks/inventory.sql 2>&1 | Tee-Object -FilePath reports/inventory-sql.txt
if ($LASTEXITCODE -ne 0) { throw 'Inventory database validation failed' }
foreach ($report in $newmanReports) {
    if (!(Test-Path -LiteralPath $report -PathType Leaf) -or (Get-Item -LiteralPath $report).Length -eq 0) {
        throw "Newman did not produce $report"
    }
}
Write-Host 'API and independent SQL validations completed successfully.'
