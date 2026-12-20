# SATISFY Dual Phone Cluster — Pairing Design

## Goal

Add an explicit approval step before a Master can send tasks to a Worker. UDP discovery only finds a device; it does not prove the device is trusted.

## Proposed flow

1. The Worker starts in an unpaired state and displays a fresh, short-lived pairing code locally.
2. The Master discovers the Worker and the user enters that code on the Master.
3. The Worker validates the code, expires it after a short window, and accepts only a limited number of attempts.
4. Both sides establish a per-pair secret using a reviewed authenticated key-exchange design. The short code must not be used directly as the long-term secret.
5. The Worker shows a clear approval result. The Master stores the paired Worker identity and key in private app storage, never in Git or logs.
6. Later task requests authenticate the peer and reject unpaired devices. Provide a way to revoke a pairing.

## Security requirements

- Never commit pairing codes, private keys, tokens, or device identifiers that are secrets.
- Do not treat an IP address, device name, or discovery packet as authentication.
- Do not send task data until pairing and authentication succeed.
- Add expiry, attempt limits, replay protection, and explicit revocation.
- Keep the current allow-listed task model; never add arbitrary shell or code execution.
- Do not expose the Worker service to the public internet.
- Use a maintained cryptographic library and a reviewed protocol rather than inventing cryptography.

## Implementation stages

1. Define and test pairing state transitions: unpaired, pending, paired, revoked, and expired.
2. Add the Worker-side local approval/code display and Master-side code entry.
3. Integrate an authenticated handshake and per-request authentication.
4. Add Android private-storage support and a user-facing revoke control.
5. Test on the same trusted LAN, then evaluate Wi-Fi Direct separately.

## Current limitations

This document is a design only. The Python prototype does not yet implement pairing, authentication, encryption, Wi-Fi Direct, or Android UI. Discovery is not proof of identity. Do not use the prototype on an untrusted network.