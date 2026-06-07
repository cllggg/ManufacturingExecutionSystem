#!/bin/bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
A="Authorization: Bearer $TOKEN"
API="http://localhost:8080/api/v1"

echo "=== Equipment (raw) ==="
curl -s -H "$A" "$API/master-data/equipment?pageSize=5" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:3] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Teams (raw) ==="
curl -s -H "$A" "$API/master-data/teams?pageSize=5" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:3] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Employees (raw) ==="
curl -s -H "$A" "$API/master-data/employees?pageSize=5" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:3] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Work Orders (raw) ==="
curl -s -H "$A" "$API/work-orders?pageSize=3" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:1] if isinstance(d['data'], list) else d['data'], indent=2)[:800])"

echo ""
echo "=== Defect Codes (raw) ==="
curl -s -H "$A" "$API/quality/defect-codes?pageSize=5" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:2] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Serial Numbers (raw) ==="
curl -s -H "$A" "$API/traceability/serial-numbers?pageSize=3" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:1] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Exceptions (raw) ==="
curl -s -H "$A" "$API/exceptions?pageSize=3" | python3 -c "import sys,json; d=json.load(sys.stdin); print(type(d['data']).__name__); print(json.dumps(d['data'][:1] if isinstance(d['data'], list) else d['data'], indent=2)[:500])"

echo ""
echo "=== Dashboard (raw) ==="
curl -s -H "$A" "$API/dashboard/overview" | python3 -c "import sys,json; d=json.load(sys.stdin); print(json.dumps(d, indent=2)[:800])"