#!/bin/bash

echo "=== Rate Limiter Benchmarks ==="
echo ""

# Start services
docker-compose up -d
sleep 5

echo "=== Latency Test (Sliding Window) ==="
ab -n 10000 -c 100 \
   "http://localhost:8081/api/v1/ratelimit/check?key=bench1&limit=1000&windowSeconds=60&algorithm=sliding_window" \
   | grep -E "Requests per second|Time per request|50%|95%|99%"

echo ""
echo "=== Latency Test (Token Bucket) ==="
ab -n 10000 -c 100 \
   "http://localhost:8081/api/v1/ratelimit/check?key=bench2&limit=1000&windowSeconds=60&algorithm=token_bucket" \
   | grep -E "Requests per second|Time per request|50%|95%|99%"

echo ""
echo "=== Latency Test (Fixed Window) ==="
ab -n 10000 -c 100 \
   "http://localhost:8081/api/v1/ratelimit/check?key=bench3&limit=1000&windowSeconds=60&algorithm=fixed_window" \
   | grep -E "Requests per second|Time per request|50%|95%|99%"

echo ""
echo "=== Accuracy Test ==="
python3 test/accuracy_test.py

echo ""
echo "=== Redis Failure Test ==="
docker-compose stop redis
sleep 2
echo "Making requests with Redis down (should fail open)..."
curl "http://localhost:8081/api/v1/ratelimit/check?key=failtest&limit=10&windowSeconds=60"
docker-compose start redis

echo ""
echo "Benchmarks complete!"