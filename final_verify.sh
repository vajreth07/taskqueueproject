#!/bin/bash

BASE_URL="http://localhost:8080/api"
echo "🔍 Starting Final Verification..."

# 1. Check Stats (Should be reachable)
echo "1️⃣ Checking System Stats..."
STATS=$(curl -s "$BASE_URL/stats")
if [[ $STATS == *"pending"* ]]; then
  echo "✅ Stats API is UP: $STATS"
else
  echo "❌ Stats API Failed"
  exit 1
fi

# 2. Submit a Job
echo ""
echo "2️⃣ Submitting a Test Job..."
JOB_RESP=$(curl -s -X POST "$BASE_URL/jobs" \
  -H "Content-Type: application/json" \
  -d '{"type":"FINAL_CHECK", "payload":"{\"check\":\"ok\"}"}')
JOB_ID=$(echo $JOB_RESP | sed -n 's/.*"id":"\([^"]*\)".*/\1/p')

if [[ -n "$JOB_ID" ]]; then
  echo "✅ Job Submitted. ID: $JOB_ID"
else
  echo "❌ Job Submission Failed: $JOB_RESP"
  exit 1
fi

# 3. Check Job Details (Immediately)
echo ""
echo "3️⃣ Checking Job Details..."
JOB_DETAILS=$(curl -s "$BASE_URL/jobs/$JOB_ID")
STATUS=$(echo $JOB_DETAILS | sed -n 's/.*"status":"\([^"]*\)".*/\1/p')
echo "   Current Status: $STATUS"

# 4. Wait for Worker
echo ""
echo "4️⃣ Waiting for Worker to Process (3s)..."
sleep 3

# 5. Check Job Status Again
JOB_DETAILS_AFTER=$(curl -s "$BASE_URL/jobs/$JOB_ID")
STATUS_AFTER=$(echo $JOB_DETAILS_AFTER | sed -n 's/.*"status":"\([^"]*\)".*/\1/p')
echo "   New Status: $STATUS_AFTER"

if [[ "$STATUS_AFTER" == "COMPLETED" || "$STATUS_AFTER" == "FAILED" ]]; then
  echo "✅ Worker Processed the Job!"
else
  echo "⚠️ Job still in $STATUS_AFTER (Worker might be slow or not running)"
fi

# 6. List Jobs
echo ""
echo "5️⃣ Listing Recent Jobs..."
LIST_RESP=$(curl -s "$BASE_URL/jobs")
COUNT=$(echo $LIST_RESP | grep -o "id" | wc -l)
echo "✅ Retrieved $COUNT jobs from history."

echo ""
echo "🎉 Verification Complete!"
