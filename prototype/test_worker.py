"""Unit tests for the allow-listed Worker task."""
import unittest
from worker import MAX_N, handle_request


class WorkerTaskTests(unittest.TestCase):
    def test_ping_reports_online(self):\n        self.assertEqual(\n            handle_request({"task": "ping"}),\n            {"ok": True, "task": "ping", "status": "online"},\n        )\n\n    def test_sum_squares_zero(self):
        self.assertEqual(handle_request({"task": "sum_squares", "n": 0})["result"], 0)

    def test_sum_squares_ten(self):
        self.assertEqual(handle_request({"task": "sum_squares", "n": 10})["result"], 385)

    def test_sum_squares_upper_boundary(self):
        response = handle_request({"task": "sum_squares", "n": MAX_N})
        self.assertTrue(response["ok"])
        self.assertEqual(response["n"], MAX_N)

    def test_reject_non_object_request(self):
        for request in (None, [], "invalid", 10):
            with self.subTest(request=request):
                with self.assertRaises(ValueError):
                    handle_request(request)

    def test_reject_unknown_task(self):
        with self.assertRaises(ValueError):
            handle_request({"task": "run_shell", "n": 1})

    def test_reject_negative_n(self):
        with self.assertRaises(ValueError):
            handle_request({"task": "sum_squares", "n": -1})

    def test_reject_too_large_n(self):
        with self.assertRaises(ValueError):
            handle_request({"task": "sum_squares", "n": MAX_N + 1})

    def test_reject_non_integer_n(self):
        for value in ("10", 10.0, True, None):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    handle_request({"task": "sum_squares", "n": value})

    def test_reject_missing_n(self):
        with self.assertRaises(ValueError):
            handle_request({"task": "sum_squares"})


if __name__ == "__main__":
    unittest.main()
