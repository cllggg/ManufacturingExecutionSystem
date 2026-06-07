#!/bin/bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
A="Authorization: Bearer $TOKEN"
API="http://localhost:8080/api/v1"

echo "=== Routings ==="
curl -s -H "$A" "$API/master-data/routings?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"code\"]}: {r[\"id\"]}')
"

echo "=== Products ==="
curl -s -H "$A" "$API/master-data/products?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"code\"]}: {r[\"id\"]}')
"

echo "=== Lines ==="
curl -s -H "$A" "$API/master-data/lines" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']:
    print(f'  {r[\"code\"]}: {r[\"id\"]}')
"

echo "=== Equipment ==="
curl -s -H "$A" "$API/master-data/equipment?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"code\"]}: {r[\"id\"]}')
"

echo "=== Teams ==="
curl -s -H "$A" "$API/master-data/teams?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"code\"]}: {r[\"id\"]}')
"

echo "=== Employees ==="
curl -s -H "$A" "$API/master-data/employees?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"code\"]}: {r[\"id\"]} - {r[\"name\"]}')
"

echo "=== Work Orders ==="
curl -s -H "$A" "$API/work-orders?pageSize=50" | python3 -c "
import sys,json
d=json.load(sys.stdin)
for r in d['data']['records']:
    print(f'  {r[\"orderNo\"]}: {r[\"id\"]} status={r[\"status\"]}')
"