import requests
import time
import threading
from collections import Counter

BASE_URL = "http://localhost:8081/api/v1/ratelimit/check"

def test_accuracy(algorithm, limit, window, num_requests, num_threads):
    """
    Test if rate limiter accurately enforces limits under concurrent load
    """
    results = []

    def make_requests():
        for _ in range(num_requests // num_threads):
            response = requests.post(BASE_URL, params={
                "key": "test_accuracy",
                "limit": limit,
                "windowSeconds": window,
                "algorithm": algorithm
            })
            results.append(response.status_code == 200)

    # Launch threads
    threads = []
    start_time = time.time()

    for _ in range(num_threads):
        t = threading.Thread(target=make_requests)
        t.start()
        threads.append(t)

    for t in threads:
        t.join()

    elapsed = time.time() - start_time

    # Count allowed requests
    allowed = sum(results)
    blocked = len(results) - allowed

    print(f"\n=== {algorithm.upper()} Accuracy Test ===")
    print(f"Limit: {limit} requests / {window}s")
    print(f"Total requests: {len(results)}")
    print(f"Allowed: {allowed}")
    print(f"Blocked: {blocked}")
    print(f"Accuracy: {(min(allowed, limit) / limit) * 100:.2f}%")
    print(f"Over-allowed: {max(0, allowed - limit)} requests")
    print(f"Time: {elapsed:.2f}s")
    print(f"Throughput: {len(results) / elapsed:.0f} req/s")

if __name__ == "__main__":
    # Test each algorithm
    for algo in ["sliding_window", "token_bucket", "fixed_window"]:
        test_accuracy(
            algorithm=algo,
            limit=100,
            window=5,
            num_requests=200,
            num_threads=20
        )
        time.sleep(6)  # Wait for window to reset