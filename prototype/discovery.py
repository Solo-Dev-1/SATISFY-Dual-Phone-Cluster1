"""Small UDP broadcast discovery for SATISFY Workers.

Discovery only advertises a device on the local network. Task traffic remains
on the separate TCP endpoint and still uses the allow-listed protocol.
"""
import json
import socket

DISCOVERY_PORT = 5056
DISCOVERY_REQUEST = b"SATISFY_DISCOVER_V1"
APP_ID = "satisfy-dual-phone-cluster"
PROTOCOL_VERSION = 1
MAX_PACKET_BYTES = 512


def build_announcement(tcp_port=5055):
    return {
        "app": APP_ID,
        "version": PROTOCOL_VERSION,
        "role": "worker",
        "tcp_port": tcp_port,
    }


def parse_announcement(data):
    if not isinstance(data, bytes) or len(data) > MAX_PACKET_BYTES:
        return None
    try:
        message = json.loads(data.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError):
        return None
    if not isinstance(message, dict):
        return None
    if message.get("app") != APP_ID or message.get("version") != PROTOCOL_VERSION:
        return None
    if message.get("role") != "worker":
        return None
    port = message.get("tcp_port")
    if isinstance(port, bool) or not isinstance(port, int) or not 1 <= port <= 65535:
        return None
    return {"role": "worker", "tcp_port": port}


def serve_discovery(stop_event=None):
    """Respond to local UDP discovery broadcasts until stop_event is set."""
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as server:
        server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        server.bind(("", DISCOVERY_PORT))
        server.settimeout(1.0)
        announcement = json.dumps(build_announcement()).encode("utf-8")
        while stop_event is None or not stop_event.is_set():
            try:
                data, address = server.recvfrom(MAX_PACKET_BYTES + 1)
            except socket.timeout:
                continue
            if data == DISCOVERY_REQUEST:
                server.sendto(announcement, address)


def discover_workers(timeout=2.0):
    """Broadcast a discovery request and return validated Worker endpoints."""
    if not isinstance(timeout, (int, float)) or isinstance(timeout, bool) or timeout <= 0:
        raise ValueError("timeout must be a positive number")

    found = {}
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as client:
        client.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        client.settimeout(min(float(timeout), 0.25))
        client.sendto(DISCOVERY_REQUEST, ("255.255.255.255", DISCOVERY_PORT))
        deadline = __import__("time").monotonic() + float(timeout)
        while True:
            remaining = deadline - __import__("time").monotonic()
            if remaining <= 0:
                break
            client.settimeout(min(remaining, 0.25))
            try:
                data, address = client.recvfrom(MAX_PACKET_BYTES + 1)
            except socket.timeout:
                continue
            parsed = parse_announcement(data)
            if parsed:
                found[address[0]] = {
                    "ip": address[0],
                    "tcp_port": parsed["tcp_port"],
                    "role": parsed["role"],
                }
    return [found[ip] for ip in sorted(found)]
