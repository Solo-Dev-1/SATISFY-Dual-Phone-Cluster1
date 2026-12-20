# Initial System Architecture

## Goal

Allow two Android devices to cooperate on supported computing tasks over a direct local connection.

## Device roles

### Master
- Discovers or selects a Worker.
- Requests and approves pairing.
- Splits supported work into tasks.
- Sends tasks and collects results.
- Displays connection and task status.

### Worker
- Accepts an approved connection.
- Advertises its supported capabilities.
- Receives and validates tasks.
- Runs supported tasks within resource limits.
- Returns results and status.

## Communication plan

Target transport: Wi-Fi Direct.

The first prototype may use a local Wi-Fi network and SSH/Python to validate task distribution before Wi-Fi Direct is implemented.

## Safety and reliability principles

- Pairing must require clear user approval.
- Do not expose remote command execution to untrusted devices.
- Validate task types and input sizes.
- Apply timeouts and resource limits.
- Keep device credentials and private keys out of Git.
- Provide a way to disconnect a paired device.

## Important limitations

This design does not combine physical RAM into one shared memory pool. Each device retains its own memory. GPU sharing is out of scope for the first prototype.

## Development phases

1. Architecture and repository foundation.
2. Local-network prototype with a fixed, allow-listed task.
3. Task splitting, result collection, and status reporting.
4. Android app interface and device roles.
5. Wi-Fi Direct discovery, pairing, and transport.
6. Reliability, testing, and performance improvements.
