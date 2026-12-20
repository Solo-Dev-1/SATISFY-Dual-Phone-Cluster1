"""SATISFY Dual Phone Cluster - Master prototype."""
import json
import socket
import sys

from discovery import discover_workers

PORT = 5055
TIMEOUT_SECONDS = 5
MAX_N = 100_000
MAX_RESPONSE_BYTES = 4096


def build_request(n):
    if isinstance(n, bool) or not isinstance(n, int):
        raise ValueError("n must be an integer")
    if not 0 <= n <= MAX_N:
        raise ValueError(f"n must be between 0 and {MAX_N}")
    return {"task": "sum_squares", "n": n}


def validate_response(response, expected_n):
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


def validate_ping_response(response):
    if not isinstance(response, dict):
        raise ValueError("Worker response must be a JSON object")
    if response.get("ok") is not True or response.get("task") != "ping":
        raise ValueError("Worker did not return a valid ping response")
    if response.get("status") != "online":
        raise ValueError("Worker is not reporting online")
    return {"status": "online"}


def send_request(worker_ip, request, port=PORT):
    if not isinstance(worker_ip, str) or not worker_ip.strip():
        raise ValueError("Worker address must not be empty")
    if isinstance(port, bool) or not isinstance(port, int) or not 1 <= port <= 65535:
        raise ValueError("Worker port must be between 1 and 65535")

    with socket.create_connection(
        (worker_ip.strip(), port), timeout=TIMEOUT_SECONDS
    ) as sock:
        sock.settimeout(TIMEOUT_SECONDS)
        sock.sendall((json.dumps(request) + "\n").encode("utf-8"))
        with sock.makefile("rb") as stream:
            data = stream.readline(MAX_RESPONSE_BYTES + 1)

    if not data or len(data) > MAX_RESPONSE_BYTES or not data.endswith(b"\n"):
        raise ValueError("Invalid or oversized response")
    return json.loads(data.decode("utf-8"))


def run_task(worker_ip, n, port=PORT):
    response = send_request(worker_ip, build_request(n), port)
    return validate_response(response, n)


def check_worker(worker_ip, port=PORT):
    response = send_request(worker_ip, {"task": "ping"}, port)
    return validate_ping_response(response)


def main():
    if len(sys.argv) == 2 and sys.argv[1] == "--discover":
        try:
            workers = discover_workers()
        except OSError as exc:
            print(f"Discovery failed: {exc}")
            raise SystemExit(1)
        if not workers:
            print("No Workers found on this local network.")
            return
        for worker in workers:
            print("Worker found: {}:{}".format(worker["ip"], worker["tcp_port"]))
        return

    if len(sys.argv) == 3 and sys.argv[1] == "--run-discovered":
        try:
            n = int(sys.argv[2])
            workers = discover_workers()
            if not workers:
                raise ValueError("No Workers found on this local network")
            if len(workers) != 1:
                raise ValueError(
                    "Multiple Workers found; use an explicit WORKER_IP to choose one"
                )
            worker = workers[0]
            result = run_task(worker["ip"], n, worker["tcp_port"])
        except (ValueError, OSError, UnicodeDecodeError, json.JSONDecodeError) as exc:
            print(f"Task failed: {exc}")
            raise SystemExit(1)
        print("Connected to discovered Worker:", worker["ip"])
        print(f"Worker completed sum_squares for n={n}")
        print("Result:", result)
        return

    if len(sys.argv) == 3 and sys.argv[2] == "--status":
        try:
            status = check_worker(sys.argv[1])
        except (ValueError, OSError, UnicodeDecodeError, json.JSONDecodeError) as exc:
            print(f"Worker offline or unreachable: {exc}")
            raise SystemExit(1)
        print("Worker status:", status["status"])
        return

    if len(sys.argv) != 3:
        print("Usage:")
        print("  python master.py WORKER_IP N")
        print("  python master.py WORKER_IP --status")
        print("  python master.py --discover")
        print("  python master.py --run-discovered N")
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
