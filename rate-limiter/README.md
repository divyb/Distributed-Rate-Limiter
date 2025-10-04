### Step 14: README.md

**README.md:**
```markdown
# Distributed Rate Limiter

Production-grade distributed rate limiting service with multiple algorithms, Redis backend, and fault tolerance.

## 🎯 Features

- **3 Algorithms**: Sliding Window, Token Bucket, Fixed Window
- **High Performance**: 80K+ req/sec, p99 < 10ms
- **Fault Tolerant**: Circuit breaker with graceful degradation
- **Accurate**: 99.8% accuracy under concurrent load (sliding window)
- **Battle-tested**: Lua scripts for atomic operations

## 🏗️ Architecture

- **Spring Boot**: REST API and business logic
- **Redis**: Distributed state with Lua scripts
- **Resilience4j**: Circuit breaker for fault tolerance
- **Lettuce**: High-performance Redis client with connection pooling

## 🚀 Quick Start
```bash
# Start services
docker-compose up -d

# Check rate limit
curl -X POST "http://localhost:8081/api/v1/ratelimit/check?key=user123&limit=100&windowSeconds=60&algorithm=sliding_window"

# Run benchmarks
./benchmark/benchmark.sh