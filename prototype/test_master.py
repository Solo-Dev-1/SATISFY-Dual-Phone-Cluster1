"""Unit tests for Master-side task and response validation."""
import json
import unittest

from discovery import build_announcement, parse_announcement
from master import (
    build_request,
    send_request,
    validate_ping_response,
    validate_response,
)


class MasterValidationTests(unittest.TestCase):
    def test_parse_valid_discovery_announcement(self):
        packet = json.dumps(build_announcement()).encode("utf-8")
        self.assertEqual(parse_announcement(packet), {"role": "worker", "tcp_port": 5055})

    def test_reject_invalid_discovery_announcement(self):
        for packet in (b"bad", b"{}", b"SATISFY_DISCOVER_V1", b" " * 600):
            with self.subTest(packet=packet):
                self.assertIsNone(parse_announcement(packet))

    def test_send_request_rejects_invalid_port(self):
        for port in (0, 65536, -1, True, "5055"):
            with self.subTest(port=port):
                with self.assertRaises(ValueError):
                    send_request("127.0.0.1", {"task": "ping"}, port)

    def test_send_request_rejects_empty_host(self):
        with self.assertRaises(ValueError):
            send_request(" ", {"task": "ping"})

    def test_accept_valid_ping_response(self):
        self.assertEqual(
            validate_ping_response({"ok": True, "task": "ping", "status": "online"}),
            {"status": "online"},
        )

    def test_reject_invalid_ping_response(self):
        for response in (
            None,
            {"ok": False, "task": "ping", "status": "online"},
            {"ok": True, "task": "other", "status": "online"},
            {"ok": True, "task": "ping", "status": "offline"},
        ):
            with self.subTest(response=response):
                with self.assertRaises(ValueError):
                    validate_ping_response(response)

    def test_build_valid_request(self):
        self.assertEqual(build_request(10), {"task": "sum_squares", "n": 10})

    def test_reject_invalid_request_values(self):
        for value in (-1, 100001, "10", 10.0, True, None):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    build_request(value)

    def test_accept_valid_worker_response(self):
        response = {"ok": True, "task": "sum_squares", "n": 10, "result": 385}
        self.assertEqual(validate_response(response, 10), 385)

    def test_reject_non_object_response(self):
        with self.assertRaises(ValueError):
            validate_response(["not", "an", "object"], 10)

    def test_reject_worker_failure(self):
        with self.assertRaises(ValueError):
            validate_response({"ok": False, "error": "unsupported"}, 10)

    def test_reject_wrong_task_or_n(self):
        wrong_task = {"ok": True, "task": "other", "n": 10, "result": 385}
        wrong_n = {"ok": True, "task": "sum_squares", "n": 9, "result": 285}
        for response in (wrong_task, wrong_n):
            with self.subTest(response=response):
                with self.assertRaises(ValueError):
                    validate_response(response, 10)

    def test_reject_invalid_result(self):
        for result in ("385", 385.0, True, None):
            response = {"ok": True, "task": "sum_squares", "n": 10, "result": result}
            with self.subTest(result=result):
                with self.assertRaises(ValueError):
                    validate_response(response, 10)


if __name__ == "__main__":
    unittest.main()
