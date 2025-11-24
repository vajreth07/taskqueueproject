#!/bin/bash

BASE_URL="http://localhost:8080"

echo "Submitting 5 jobs..."
for i in {1..5}; do
    curl -s -X POST "$BASE_URL/api/jobs" \
      -H "Content-Type: application/json" \
      -H "X-User-ID: user-$i" \
      -d '{"type":"CONCURRENCY_TEST", "payload":"{}"}' > /dev/null &
done

wait
echo "5 jobs submitted."
echo "Monitoring logs for parallel processing..."
