from locust import HttpUser, task, between
import random
import string

class RateLimiterUser(HttpUser):
    wait_time = between(0.001, 0.01)  # 1-10ms between requests

    def on_start(self):
        # Each user gets a unique key
        self.user_key = ''.join(random.choices(string.ascii_letters, k=10))

    @task(10)
    def check_sliding_window(self):
        self.client.post(
            "/api/v1/ratelimit/check",
            params={
                "key": self.user_key,
                "limit": 100,
                "windowSeconds": 60,
                "algorithm": "sliding_window"
            }
        )

    @task(5)
    def check_token_bucket(self):
        self.client.post(
            "/api/v1/ratelimit/check",
            params={
                "key": self.user_key,
                "limit": 100,
                "windowSeconds": 60,
                "algorithm": "token_bucket"
            }
        )

    @task(3)
    def check_fixed_window(self):
        self.client.post(
            "/api/v1/ratelimit/check",
            params={
                "key": self.user_key,
                "limit": 100,
                "windowSeconds": 60,
                "algorithm": "fixed_window"
            }
        )