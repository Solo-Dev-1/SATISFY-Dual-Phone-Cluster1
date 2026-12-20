"""SATISFY Dual Phone Cluster - Worker prototype.

Accepts only the explicitly allow-listed ping and sum_squares tasks.
Never executes shell commands or arbitrary code received over the network.
"""
import json
import socket
import threading

from discovery import serve_discovery

HOST = "0.0.0.0"
PORT = 5055
MAX_N = 100_000
MAX_REQUEST_BYTES = 4096
CLIENT_TIMEOUT_SECONDS = 5


def handle_request(request):
    if not isinstance(request, dict):
        raise ValueError("Request must be a JSON object")

    task = request.get("task")
    if task == "ping":
        return {"ok": True, "task": "ping", "status": "online"}
    if task != "sum_squares":
        raise ValueError("Unsupported task")

    n = request.get("n")
    if isinstance(n, bool) or not isinstance(n, int):
        raise ValueError("n must be an integer")
    if not 0 <= n <= MAX_N:
        raise ValueError(f"n must be between 0 and {MAX_N}")

    return {
        "ok": True,
        "task": "sum_squares",
        "n": n,
        "result": n * (n + 1) * (2 * n + 1) // 6,
    }


def main():
    print(f"SATISFY Worker listening on {HOST}:{PORT}")
    print("Allowed tasks: ping, sum_squares")
    discovery_thread = threading.Thread(target=serve_discovery, daemon=True)
    discovery_thread.start()
    print("UDP discovery listening on port 5056")
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server:
        server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        server.bind((HOST, PORT))
        server.listen(5)

        while True:
            conn, address = server.accept()
            with conn:
                conn.settimeout(CLIENT_TIMEOUT_SECONDS)
                print(f"Connected: {address[0]}")
                try:
                    with conn.makefile("rb") as stream:
                        data = stream.readline(MAX_REQUEST_BYTES + 1)
                    if not data or len(data) > MAX_REQUEST_BYTES or not data.endswith(b"\n"):
                        raise ValueError("Invalid or oversized request line")
                    request = json.loads(data.decode("utf-8"))
                    response = handle_request(request)
                except (ValueError, UnicodeDecodeError, json.JSONDecodeError, OSError) as exc:
                    response = {"ok": False, "error": str(exc)}
                except socket.timeout:
                    response = {"ok": False, "error": "Request timed out"}

                try:
                    conn.sendall((json.dumps(response) + "\n").encode("utf-8"))
                except OSError:
                    print("Could not send response; client disconnected.")


if __name__ == "__main__":
    main()
