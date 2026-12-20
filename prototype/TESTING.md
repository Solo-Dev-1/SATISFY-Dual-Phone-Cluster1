# Test the Python Prototype

## 1. Get the files on both Android devices

Clone or download the repository, then open the `prototype` folder. Python 3 is required; no third-party packages are needed.

## 2. Run the Worker

On the Worker device:

```bash
cd prototype
python worker.py
```

The Worker listens for task requests on TCP port 5055 and discovery broadcasts on UDP port 5056.

## 3. Discover Workers automatically

With the Worker running, use the Master device:

```bash
python master.py --discover
```

The Master sends a UDP broadcast on local network port 5056 and lists Workers that answer. Both devices must be on the same Wi-Fi/LAN, and the network must allow device-to-device broadcast traffic. Discovery does not pair devices or authenticate them; use only a trusted private network.

## 4. Run a task

For now, copy the discovered Worker's IP address and run:

```bash
python master.py WORKER_IP 1000
```

Expected result:

```text
Worker completed sum_squares for n=1000
Result: 333833500
```

## 5. Check Worker status

```bash
python master.py WORKER_IP --status
```

A reachable Worker should report `Worker status: online`. This is a one-time health check, not continuous monitoring.

## 6. Run unit tests

From the prototype folder:

```bash
python -m unittest -v
```

## Important safety note

This is an early LAN-only prototype. It has no authentication or encryption. Use it only on a trusted private network and do not expose ports 5055 or 5056 to the internet. Discovery is not proof of identity. The Worker accepts only the fixed `ping` and `sum_squares` tasks; it does not run shell commands or arbitrary code.

Wi-Fi Direct, automatic pairing, authentication, and encrypted transport are not implemented yet.
