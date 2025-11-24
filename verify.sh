#!/bin/bash

BASE_URL="http://localhost:8080/api"

echo "Submitting 5 jobs..."
for i in {1..5}; do
  curl -s -X POST "$BASE_URL/jobs" \
    -H "Content-Type: application/json" \
    -d "{\"type\":\"TEST_JOB\", \"payload\":\"{\\\"id\\\": $i}\"}"
  echo ""
done

echo "Waiting for processing..."
sleep 5

echo "Checking stats..."
curl -s "$BASE_URL/stats"
echo ""

echo "Checking job list..."
curl -s "$BASE_URL/jobs" | grep "status"
