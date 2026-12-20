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


def main():
    if len(sys.argv) != 3:
        print("Usage: python master.py WORKER_IP N")
        raise SystemExit(2)

    worker_ip = sys.argv[1]
    try:
        n = int(sys.argv[2])
    except ValueError:
        print("N must be an integer.")
        raise SystemExit(2)

    if not 0 <= n <= MAX_N:
        print(f"N must be between 0 and {MAX_N}.")
        raise SystemExit(2)

    request = {"task": "sum_squares", "n": n}
    try:
        with socket.create_connection((worker_ip, PORT), timeout=TIMEOUT_SECONDS) as sock:
            sock.settimeout(TIMEOUT_SECONDS)
            sock.sendall((json.dumps(request) + "\n").encode("utf-8"))
            with sock.makefile("rb") as stream:
                data = stream.readline(MAX_RESPONSE_BYTES + 1)

        if not data or len(data) > MAX_RESPONSE_BYTES or not data.endswith(b"\n"):
            raise ValueError("Invalid or oversized response")
        response = json.loads(data.decode("utf-8"))
    except (OSError, ValueError, UnicodeDecodeError, json.JSONDecodeError) as exc:
        print(f"Connection or response error: {exc}")
        raise SystemExit(1)

    if not isinstance(response, dict) or not response.get("ok"):
        error = response.get("error", "unknown error") if isinstance(response, dict) else "invalid response"
        print("Worker rejected the task:", error)
        raise SystemExit(1)

    print(f"Worker completed {response['task']} for n={response['n']}")
    print("Result:", response["result"])


if __name__ == "__main__":
    main()
