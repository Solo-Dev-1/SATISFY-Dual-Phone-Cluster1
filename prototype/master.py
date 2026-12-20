"""SATISFY Dual Phone Cluster - Master prototype.

Connects to a configured Worker and sends one allow-listed computation.
"""
import json
import socket
import sys

PORT = 5055
TIMEOUT_SECONDS = 5
MAX_N = 100_000
MAX_RESPONSE_BYTES = 4096


def build_request(n):
    """Validate and build a supported task request."""
    if isinstance(n, bool) or not isinstance(n, int):
        raise ValueError("n must be an integer")
    if not 0 <= n <= MAX_N:
        raise ValueError(f"n must be between 0 and {MAX_N}")
    return {"task": "sum_squares", "n": n}


def validate_response(response, expected_n):
    """Reject malformed or mismatched Worker responses."""
    if not isinstance(response, dict):
        raise ValueError("Worker response must be a JSON object")
    if response.get("ok") is not True:
        raise ValueError(response.get("error", "Worker reported failure"))
    if response.get("task") != "sum_squares":
        raise ValueError("Worker returned an unexpected task")
    if response.get("n") != expected_n or isinstance(response.get("n"), bool):
        raise ValueError("Worker returned a mismatched n")
    result = response.get("result")
    if isinstance(result, bool) or not isinstance(result, int):
        raise ValueError("Worker returned an invalid result")
    return result


def run_task(worker_ip, n):
    """Send one validated task to a Worker and return its result."""
    if not isinstance(worker_ip, str) or not worker_ip.strip():
        raise ValueError("Worker address must not be empty")
    request = build_request(n)

    with socket.create_connection(
        (worker_ip.strip(), PORT), timeout=TIMEOUT_SECONDS
    ) as sock:
        sock.settimeout(TIMEOUT_SECONDS)
        sock.sendall((json.dumps(request) + "\\n").encode("utf-8"))
        with sock.makefile("rb") as stream:
            data = stream.readline(MAX_RESPONSE_BYTES + 1)

    if not data or len(data) > MAX_RESPONSE_BYTES or not data.endswith(b"\\n"):
        raise ValueError("Invalid or oversized response")
    response = json.loads(data.decode("utf-8"))
    return validate_response(response, n)


def main():
    if len(sys.argv) != 3:
        print("Usage: python master.py WORKER_IP N")
        raise SystemExit(2)

    worker_ip = sys.argv[1]
    try:
        n = int(sys.argv[2])
        result = run_task(worker_ip, n)
    except (ValueError, OSError, UnicodeDecodeError, json.JSONDecodeError) as exc:
        print(f"Task failed: {exc}")
        raise SystemExit(1)

    print(f"Worker completed sum_squares for n={n}")
    print("Result:", result)


if __name__ == "__main__":
    main()
