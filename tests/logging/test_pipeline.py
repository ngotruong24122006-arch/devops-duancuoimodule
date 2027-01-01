import json
import os
import pathlib
import shutil
import subprocess
import tempfile
import time
import unittest
import urllib.error
import urllib.parse
import urllib.request
import uuid


ROOT = pathlib.Path(__file__).resolve().parents[2]
FLUENT_BIT_CONFIG = (ROOT / "infra/logging/fluent-bit.conf").read_text()
PARSERS_CONFIG = (ROOT / "infra/logging/parsers.conf").read_text()
ES_URL = os.environ.get("OLP_TEST_ES_URL", "http://127.0.0.1:9200").rstrip("/")
DOCKER_NETWORK = os.environ.get("OLP_TEST_DOCKER_NETWORK", "olp-net")
TRACE_ID = "7bdcea7c-da9e-4786-995a-e28b1ab56eb9"


class FluentBitConfigTest(unittest.TestCase):
    def test_tail_input_has_persistent_offsets_and_filesystem_buffer(self):
        self.assertIn("Name              tail", FLUENT_BIT_CONFIG)
        self.assertIn("/var/lib/docker/containers/*/*.log", FLUENT_BIT_CONFIG)
        self.assertIn("Read_from_Head    true", FLUENT_BIT_CONFIG)
        self.assertIn("/var/lib/fluent-bit/tail/containers.db", FLUENT_BIT_CONFIG)
        self.assertIn("storage.type      filesystem", FLUENT_BIT_CONFIG)
        self.assertNotIn("Name   forward", FLUENT_BIT_CONFIG)

    def test_parsers_and_elasticsearch_retry_are_configured(self):
        self.assertIn("Name        docker", PARSERS_CONFIG)
        self.assertIn("Name        spring_json", PARSERS_CONFIG)
        self.assertIn("Reserve_Data  On", FLUENT_BIT_CONFIG)
        self.assertIn("Preserve_Key  On", FLUENT_BIT_CONFIG)
        self.assertIn("Retry_Limit         False", FLUENT_BIT_CONFIG)
        self.assertIn("Generate_ID         On", FLUENT_BIT_CONFIG)
        self.assertIn("environment: production", (ROOT / "config-repo/application-prod.yml").read_text())
        self.assertIn('defaultValue="local"', (ROOT / "common-web/src/main/resources/logback-spring.xml").read_text())
        self.assertNotIn("driver: fluentd", (ROOT / "docker-compose.monitoring.yml").read_text())


class FluentBitElasticsearchIntegrationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if not shutil.which("docker"):
            raise unittest.SkipTest("Docker CLI is unavailable")
        try:
            subprocess.run(
                ["docker", "info"],
                check=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                timeout=10,
            )
            subprocess.run(
                ["docker", "network", "inspect", DOCKER_NETWORK],
                check=True,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                timeout=10,
            )
            with urllib.request.urlopen(ES_URL, timeout=3):
                pass
        except (OSError, subprocess.SubprocessError, urllib.error.URLError):
            raise unittest.SkipTest(
                "Requires a running Elasticsearch on OLP_TEST_ES_URL and "
                f"a Docker network named {DOCKER_NETWORK}"
            )

    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory(prefix="olp-fluent-bit-test-")
        self.root = pathlib.Path(self.temp_dir.name)
        self.containers_dir = self.root / "containers"
        self.containers_dir.mkdir()
        (self.root / "tail").mkdir()
        (self.root / "storage").mkdir()
        self.name = "olp-log-test-" + uuid.uuid4().hex[:12]
        self.index_prefix = "olp-logs-test-" + uuid.uuid4().hex
        self.container_ids = {
            "user-service": "a" * 64,
            "course-service": "b" * 64,
        }
        self._write_fixture_logs()
        self._start_fluent_bit()

    def tearDown(self):
        subprocess.run(
            ["docker", "rm", "-f", self.name],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
            check=False,
        )
        try:
            self._request("DELETE", f"/{self.index_prefix}-*")
        except (OSError, urllib.error.HTTPError):
            pass
        self.temp_dir.cleanup()

    def _docker_record(self, record):
        return json.dumps(
            {
                "log": json.dumps(record, separators=(",", ":")) + "\n",
                "stream": "stdout",
                "time": "2027-01-01T06:54:26.722579285Z",
            }
        )

    def _write_fixture_logs(self):
        records = {
            "user-service": [
                {
                    "@timestamp": "2027-01-01T06:54:26.722579285Z",
                    "message": "Business operation completed",
                    "service": "user-service",
                    "environment": "production",
                    "traceId": TRACE_ID,
                    "correlationId": TRACE_ID,
                    "level": "INFO",
                },
                {
                    "message": "Warning fixture",
                    "service": "user-service",
                    "environment": "production",
                    "traceId": "warn-trace",
                    "correlationId": "warn-trace",
                    "level": "WARN",
                },
                {
                    "message": "Error fixture",
                    "service": "user-service",
                    "environment": "production",
                    "traceId": "error-trace",
                    "correlationId": "error-trace",
                    "level": "ERROR",
                    "stack_trace": "java.lang.IllegalStateException\n  at Example.run",
                },
            ],
            "course-service": [
                {
                    "message": "Second service fixture",
                    "service": "course-service",
                    "environment": "production",
                    "traceId": "course-trace",
                    "correlationId": "course-trace",
                    "level": "INFO",
                }
            ],
        }
        for service, container_id in self.container_ids.items():
            container_dir = self.containers_dir / container_id
            container_dir.mkdir()
            log_path = container_dir / f"{container_id}-json.log"
            with log_path.open("w", encoding="utf-8") as log_file:
                for record in records[service]:
                    log_file.write(self._docker_record(record) + "\n")
                if service == "user-service":
                    for line in (
                        "java.lang.IllegalArgumentException: plain text",
                        "    at com.olp.Example.run(Example.java:1)",
                    ):
                        log_file.write(
                            json.dumps(
                                {
                                    "log": line + "\n",
                                    "stream": "stderr",
                                    "time": "2027-01-01T06:54:27.000000000Z",
                                }
                            )
                            + "\n"
                        )

    def _start_fluent_bit(self):
        volumes = [
            (self.containers_dir, "/var/lib/docker/containers", "ro"),
            (self.root / "tail", "/var/lib/fluent-bit/tail", None),
            (self.root / "storage", "/var/lib/fluent-bit/storage", None),
            (ROOT / "infra/logging/fluent-bit.conf", "/fluent-bit/etc/fluent-bit.conf", "ro"),
            (ROOT / "infra/logging/parsers.conf", "/fluent-bit/etc/parsers.conf", "ro"),
            (ROOT / "infra/logging/enrich.lua", "/fluent-bit/etc/enrich.lua", "ro"),
        ]
        command = [
            "docker",
            "run",
            "--detach",
            "--name",
            self.name,
            "--network",
            DOCKER_NETWORK,
            "--user",
            "0:0",
            "--env",
            f"ES_INDEX_PREFIX={self.index_prefix}",
        ]
        for host_path, container_path, mode in volumes:
            mount = f"{host_path.resolve()}:{container_path}"
            if mode:
                mount += f":{mode}"
            command.extend(["--volume", mount])
        command.append("fluent/fluent-bit:3.1.9")
        subprocess.run(command, check=True, stdout=subprocess.PIPE, text=True)

    def _request(self, method, path, body=None):
        data = json.dumps(body).encode("utf-8") if body is not None else None
        request = urllib.request.Request(
            ES_URL + path,
            data=data,
            method=method,
            headers={"Content-Type": "application/json"},
        )
        with urllib.request.urlopen(request, timeout=5) as response:
            return json.loads(response.read().decode("utf-8"))

    def _search(self, query):
        encoded_prefix = urllib.parse.quote(self.index_prefix + "-*", safe="*-")
        return self._request(
            "POST",
            f"/{encoded_prefix}/_search",
            {"query": query},
        )["hits"]["hits"]

    def _wait_for_trace(self, trace_id, timeout=90):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            try:
                hits = self._search({"term": {"traceId.keyword": trace_id}})
                if hits:
                    return hits
            except (OSError, urllib.error.HTTPError):
                pass
            time.sleep(2)
        self.fail(f"Timed out waiting for traceId {trace_id} in Elasticsearch")

    def test_tail_parse_metadata_stacktrace_restart_and_services(self):
        trace_hits = self._wait_for_trace(TRACE_ID)
        document = trace_hits[0]["_source"]
        self.assertEqual(document["traceId"], TRACE_ID)
        self.assertEqual(document["correlationId"], TRACE_ID)
        self.assertEqual(document["serviceName"], "user-service")
        self.assertEqual(document["service"], "user-service")
        self.assertEqual(document["environment"], "production")
        self.assertEqual(document["level"], "INFO")
        self.assertEqual(document["message"], "Business operation completed")
        self.assertTrue(document["@timestamp"].startswith("2027-01-01T06:54:26"))
        self.assertEqual(document["container_id"], self.container_ids["user-service"])
        self.assertEqual(document["container_name"], "olp-user-service")
        self.assertIn(f"/{self.container_ids['user-service']}/", document["source"])

        error = self._wait_for_trace("error-trace")[0]["_source"]
        self.assertEqual(error["level"], "ERROR")
        self.assertIn("IllegalStateException", error["stack_trace"])
        warning = self._wait_for_trace("warn-trace")[0]["_source"]
        self.assertEqual(warning["level"], "WARN")
        course = self._wait_for_trace("course-trace")[0]["_source"]
        self.assertEqual(course["serviceName"], "course-service")
        self.assertEqual(course["container_id"], self.container_ids["course-service"])

        plain_text = self._search({"match_phrase": {"log": "plain text"}})
        stack_line = self._search({"match_phrase": {"log": "Example.run"}})
        self.assertTrue(plain_text)
        self.assertTrue(stack_line)
        self.assertTrue((self.root / "tail" / "containers.db").exists())

        subprocess.run(["docker", "restart", self.name], check=True, timeout=30)
        time.sleep(5)
        self.assertEqual(len(self._search({"term": {"traceId.keyword": TRACE_ID}})), 1)


if __name__ == "__main__":
    unittest.main()
