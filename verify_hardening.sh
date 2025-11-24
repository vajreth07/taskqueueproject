#!/bin/bash

BASE_URL="http://localhost:8080/api"

echo "1. Testing Validation (Missing Type)..."
RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/jobs" \
  -H "Content-Type: application/json" \
  -d '{"payload":"{}"}')
HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
BODY=$(echo "$RESPONSE" | head -n -1)

if [ "$HTTP_CODE" -eq 400 ]; then
  echo "✅ Validation Passed (400 Bad Request)"
  echo "Response: $BODY"
else
  echo "❌ Validation Failed (Expected 400, got $HTTP_CODE)"
  echo "Response: $BODY"
fi

echo ""
echo "2. Testing Valid Job..."
curl -s -X POST "$BASE_URL/jobs" \
  -H "Content-Type: application/json" \
  -d '{"type":"HARDENING_TEST", "payload":"{}"}'
echo ""

echo ""
echo "3. Testing Rate Limit (11 requests)..."
for i in {1..11}; do
  curl -s -o /dev/null -w "%{http_code} " -X POST "$BASE_URL/jobs" \
    -H "Content-Type: application/json" \
    -H "X-User-ID: rate-limit-test" \
    -d '{"type":"RATE_TEST", "payload":"{}"}'
done
echo ""
