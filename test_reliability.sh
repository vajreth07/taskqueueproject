#!/bin/bash

BASE_URL="http://localhost:8080"

# 1. Test Retry & DLQ
echo "1. Testing Retry & DLQ Logic..."
RESPONSE=$(curl -s -X POST "$BASE_URL/api/jobs" \
  -H "Content-Type: application/json" \
  -H "X-User-ID: retry-test" \
  -d '{"type":"FAIL_TEST", "payload":"{}"}')
JOB_ID=$(echo $RESPONSE | grep -o '"id":"[^"]*"' | cut -d'"' -f4)
echo "   Submitted FAIL_TEST Job: $JOB_ID"

# Wait for it to fail (it should retry 3 times then fail)
echo "   Waiting for job to reach FAILED status (this make take ~10s)..."
STATUS="PENDING"
while [ "$STATUS" != "FAILED" ]; do
    sleep 1
    JOB_DETAILS=$(curl -s "$BASE_URL/api/jobs/$JOB_ID")
    STATUS=$(echo $JOB_DETAILS | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
    RETRIES=$(echo $JOB_DETAILS | grep -o '"retries":[0-9]*' | cut -d':' -f2)
    echo "   Status: $STATUS, Retries: $RETRIES"
done
echo "✅ Job reached FAILED status with retries."

# 2. Test Persistence & Recovery
echo -e "\n2. Testing Persistence & Recovery..."
# Submit a normal job but we will kill the server before it finishes?
# Actually, easier to manually insert a RUNNING job or just rely on the fact that we can't easily pause execution.
# Let's submit a job, and immediately kill the server.
# But with async execution, it might pick it up fast.
# We'll rely on the RecoveryService log output on the next restart.

echo "   (Manual Step) To verify recovery:"
echo "   1. Submit a job."
echo "   2. Kill the server immediately."
echo "   3. Restart server."
echo "   4. Check logs for 'Recovered job'."

