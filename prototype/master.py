"""SATISFY Dual Phone Cluster - Master prototype.

Connects to a configured Worker and sends one allow-listed computation.
"""
import json
import socket
import sys

PORT = 5055
TIMEOUT_SECONDS = 5
MAX_N = 100_000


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
            sock.sendall(json.dumps(request).encode("utf-8"))
            data = sock.recv(4096)
        response = json.loads(data.decode("utf-8"))
    except (OSError, UnicodeDecodeError, json.JSONDecodeError) as exc:
        print(f"Connection or response error: {exc}")
        raise SystemExit(1)

    if not response.get("ok"):
        print("Worker rejected the task:", response.get("error", "unknown error"))
        raise SystemExit(1)

    print(f"Worker completed {response['task']} for n={response['n']}")
    print("Result:", response["result"])


if __name__ == "__main__":
    main()
