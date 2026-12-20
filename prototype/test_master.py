"""Unit tests for Master-side task and response validation."""
import unittest

from master import (\n    build_request,\n    validate_ping_response,\n    validate_response,\n)


class MasterValidationTests(unittest.TestCase):
    def test_accept_valid_ping_response(self):\n        self.assertEqual(\n            validate_ping_response({"ok": True, "task": "ping", "status": "online"}),\n            {"status": "online"},\n        )\n\n    def test_reject_invalid_ping_response(self):\n        for response in (\n            None,\n            {"ok": False, "task": "ping", "status": "online"},\n            {"ok": True, "task": "other", "status": "online"},\n            {"ok": True, "task": "ping", "status": "offline"},\n        ):\n            with self.subTest(response=response):\n                with self.assertRaises(ValueError):\n                    validate_ping_response(response)\n\n    def test_build_valid_request(self):
        self.assertEqual(
            build_request(10),
            {"task": "sum_squares", "n": 10},
        )

    def test_reject_invalid_request_values(self):
        for value in (-1, 100001, "10", 10.0, True, None):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    build_request(value)

    def test_accept_valid_worker_response(self):
        response = {
            "ok": True,
            "task": "sum_squares",
            "n": 10,
            "result": 385,
        }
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
            response = {
                "ok": True,
                "task": "sum_squares",
                "n": 10,
                "result": result,
            }
            with self.subTest(result=result):
                with self.assertRaises(ValueError):
                    validate_response(response, 10)


if __name__ == "__main__":
    unittest.main()
