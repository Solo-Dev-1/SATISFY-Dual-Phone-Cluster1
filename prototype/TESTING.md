# Test the Python Prototype

## 1. Get the files on both Android devices

Clone or download the repository, then open the `prototype` folder.

Python 3 is required. No third-party packages are needed.

## 2. Run the Worker

On the Worker device, run:

```bash
cd prototype
python worker.py
```

The Worker listens on TCP port 5055.

## 3. Find the Worker IP address

On the Worker, check its local Wi-Fi IP address in Android Wi-Fi network details. Both devices must be on the same local network for this prototype.

## 4. Run the Master

On the Master device, run:

```bash
cd prototype
python master.py WORKER_IP 1000
```

Replace `WORKER_IP` with the Worker's local IP address.

Expected result:

```text
Worker completed sum_squares for n=1000
Result: 333833500
```

## 5. Run unit tests

From the prototype folder:

```bash
python -m unittest -v
```

## Important safety note

This is an early LAN-only prototype. It has no authentication or encryption. Use it only on a trusted private network and do not expose port 5055 to the internet. The Worker accepts only the fixed `sum_squares` task; it does not run shell commands or arbitrary code.

Wi-Fi Direct, automatic discovery, authentication, and encrypted transport are not implemented yet.
