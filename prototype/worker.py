"""SATISFY Dual Phone Cluster - Worker prototype.

Only accepts the allow-listed sum_squares task. Never executes shell commands
or arbitrary code received over the network.
"""
import json
import socket

HOST = "0.0.0.0"
PORT = 5055
MAX_N = 100_000
MAX_REQUEST_BYTES = 4096


def handle_request(request):
    if not isinstance(request, dict):
        raise ValueError("Request must be a JSON object")

    if request.get("task") != "sum_squares":
        raise ValueError("Unsupported task")

    n = request.get("n")
    if isinstance(n, bool) or not isinstance(n, int):
        raise ValueError("n must be an integer")
    if not 0 <= n <= MAX_N:
        raise ValueError(f"n must be between 0 and {MAX_N}")

    return {"ok": True, "task": "sum_squares", "n": n,
            "result": n * (n + 1) * (2 * n + 1) // 6}


def main():
    print(f"SATISFY Worker listening on {HOST}:{PORT}")
    print("Only the sum_squares task is enabled.")
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server:
        server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        server.bind((HOST, PORT))
        server.listen(1)
        while True:
            conn, address = server.accept()
            with conn:
                print(f"Connected: {address[0]}")
                data = conn.recv(MAX_REQUEST_BYTES + 1)
                try:
                    if len(data) > MAX_REQUEST_BYTES:
                        raise ValueError("Request too large")
                    request = json.loads(data.decode("utf-8"))
                    response = handle_request(request)
                except (ValueError, UnicodeDecodeError, json.JSONDecodeError) as exc:
                    response = {"ok": False, "error": str(exc)}
                conn.sendall((json.dumps(response) + "\n").encode("utf-8"))


if __name__ == "__main__":
    main()
