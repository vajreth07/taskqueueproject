#!/bin/bash

BASE_URL="http://localhost:8080"
USER_ID="ratelimit-test-user"

echo "Sending 15 requests for user: $USER_ID"
echo "Expected: 10 Success, 5 Failures"

for i in {1..15}; do
    RESPONSE=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/jobs" \
      -H "Content-Type: application/json" \
      -H "X-User-ID: $USER_ID" \
      -d '{"type":"RATELIMIT_TEST", "payload":"{}"}')
    
    if [ "$RESPONSE" == "200" ]; then
        echo "Request $i: ✅ Success (200)"
    else
        echo "Request $i: ❌ Failed ($RESPONSE)"
    fi
done
