#!/bin/bash

BASE_URL="http://localhost:8080"

echo "1. Checking API Health..."
curl -s "$BASE_URL/api/stats" > /dev/null
if [ $? -eq 0 ]; then
    echo "✅ API is reachable"
else
    echo "❌ API is not reachable"
    exit 1
fi

echo -e "\n2. Submitting a Job..."
RESPONSE=$(curl -s -X POST "$BASE_URL/api/jobs" \
  -H "Content-Type: application/json" \
  -H "X-User-ID: test-user" \
  -d '{"type":"EMAIL_DELIVERY", "payload":"{\"to\":\"user@example.com\"}"}')

JOB_ID=$(echo $RESPONSE | grep -o '"id":"[^"]*"' | cut -d'"' -f4)

if [ -z "$JOB_ID" ]; then
    echo "❌ Failed to submit job. Response: $RESPONSE"
    exit 1
else
    echo "✅ Job submitted. ID: $JOB_ID"
fi

echo -e "\n3. Waiting for Job Processing (Worker should pick it up)..."
STATUS="PENDING"
RETRIES=0
MAX_RETRIES=10

while [ "$STATUS" != "COMPLETED" ] && [ "$STATUS" != "FAILED" ] && [ $RETRIES -lt $MAX_RETRIES ]; do
    sleep 1
    JOB_DETAILS=$(curl -s "$BASE_URL/api/jobs/$JOB_ID")
    STATUS=$(echo $JOB_DETAILS | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
    echo "   Current Status: $STATUS"
    RETRIES=$((RETRIES+1))
done

if [ "$STATUS" == "COMPLETED" ]; then
    echo "✅ Job processed successfully!"
else
    echo "❌ Job failed to complete. Final Status: $STATUS"
    exit 1
fi

echo -e "\n4. Verifying Stats..."
STATS=$(curl -s "$BASE_URL/api/stats")
echo "Stats Response: $STATS"

if [[ "$STATS" == *"completed"* ]]; then
    echo "✅ Stats contain COMPLETED count."
else
    echo "❌ Stats do not show completed jobs."
fi

echo -e "\n✅ Complete flow verification passed!"
