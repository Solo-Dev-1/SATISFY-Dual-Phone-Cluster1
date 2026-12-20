# SATISFY Dual Phone Cluster

An experimental project exploring how two Android devices can cooperate on supported computing tasks.

## Project concept

The project uses two device roles:

- **Master** — coordinates tasks, sends work, and collects results.
- **Worker** — receives supported tasks, processes them, and returns results.

The long-term goal is to connect devices directly using **Wi-Fi Direct**, without requiring a Wi-Fi router or internet connection for local communication.

## Current status

- A Python proof of concept has been tested over SSH on a shared local Wi-Fi network.
- Remote command execution between devices was tested.
- Basic device status monitoring, including memory and load information, was tested.
- The Android app, automatic nearby-device discovery, secure pairing, and Wi-Fi Direct transport are not yet implemented.

## Planned features

1. Define the Master/Worker architecture.
2. Add nearby-device discovery.
3. Add secure device pairing and connection approval.
4. Implement Wi-Fi Direct communication.
5. Build a task scheduler to distribute supported workloads.
6. Collect results and show device status.
7. Improve reliability, error handling, and reconnect behavior.

## Important technical note

This project does **not** merge the physical RAM of two devices into one memory pool. Each device keeps its own RAM. The goal is to distribute compatible tasks between devices. GPU sharing is not implemented.

## Development approach

Development is planned in stages, beginning with a small working prototype and gradually moving toward an Android application.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE).
