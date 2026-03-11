from locust import HttpUser, task, between
import random
from datetime import datetime

class PipelineLoadTest(HttpUser):
    host = "http://127.0.0.1:54508"
    wait_time = between(1, 3)

    # Test modes and paths
    test_modes = {
        "normal": {
            "path": "pipelines/normal/",
            "expected_status": [200],
            "weight": 3  # 30% of traffic
        },
        "slow": {  
            "path": "pipelines/slow/",
            "expected_status": [200],
            "weight": 3  # 30% of traffic
        }
    }

    @task
    def execute_pipeline(self):
        # Weighted random selection
        mode = random.choices(
            list(self.test_modes.keys()),
            weights=[v['weight'] for v in self.test_modes.values()],
            k=1
        )[0]

        config = self.test_modes[mode]
        pipeline_file = f"{config['path']}book_url_pipeline_{random.randint(1, 4)}.json"
        print(f"[{datetime.now().strftime('%H:%M:%S')}] Running mode: {mode}, file: {pipeline_file}")
        with self.client.post(
                "/run-pipeline-path-url",
                json={
                    "path": pipeline_file,
                },
                catch_response=True
        ) as response:
            if response.status_code not in config['expected_status']:
                response.failure(f"Unexpected status {response.status_code} for mode {mode}")
            else:
                response.success()
