#!/bin/bash
echo "Testing rate limit from UI perspective..."
echo "Submitting 12 jobs rapidly (limit is 10/min)"
echo ""

for i in {1..12}; do
    RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "http://localhost:8080/api/jobs" \
      -H "Content-Type: application/json" \
      -H "X-User-ID: ui-test-user" \
      -d '{"type":"EMAIL_DELIVERY", "payload":"{}"}')
    
    HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
    BODY=$(echo "$RESPONSE" | head -n-1)
    
    if [ "$HTTP_CODE" == "200" ]; then
        echo "✅ Job $i: Accepted"
    else
        echo "❌ Job $i: Rejected (HTTP $HTTP_CODE)"
        echo "   Response: $BODY" | head -c 100
        echo ""
    fi
done
