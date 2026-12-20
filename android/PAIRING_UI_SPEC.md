# Android Pairing UI — Implementation Specification

## Scope

This milestone defines the Android screens and user flow. It does not claim that an Android app or secure network pairing has been implemented.

## Device roles

- Master: Infinix HOT 30i (Android 12 target).
- Worker: Vista Tablet (Android 14 target).

Both devices should be able to select either role. The labels above are the intended first test setup, not hard-coded device restrictions.

## Screen flow

### 1. Role selection

Show two clear actions:
- **Use as Master** — find and select a Worker.
- **Use as Worker** — wait for a pairing request.

### 2. Worker waiting screen

Show:
- Worker status: waiting for pairing.
- A short-lived pairing code generated locally.
- Countdown until the code expires.
- Cancel pairing action.

The code must not be written to logs, analytics, clipboard, or repository files. The screen must make clear that the code expires and should only be shared with the intended Master.

### 3. Master pairing screen

Show:
- Discovered Worker name and address details available from the transport.
- A manual six-digit code entry field.
- Submit and cancel actions.
- Clear errors for expired code, incorrect code, or too many attempts.

Do not automatically pair just because a Worker appears in discovery results.

### 4. Worker approval result

Show a clear paired or rejected state. A pairing code alone is not sufficient to secure subsequent task traffic; the app must complete an authenticated cryptographic handshake before enabling tasks.

### 5. Paired device screen

Show:
- Paired device identity.
- Connection status.
- Disconnect and revoke-pairing actions.
- A warning if the connection is not authenticated.

## UI state model

- unpaired
- waiting_for_code
- code_expired
- pairing_failed
- handshake_pending
- paired_authenticated
- disconnected
- revoked

Only paired_authenticated may enable task controls.

## Security and privacy requirements

- Keep secrets in Android Keystore-backed private storage where supported.
- Never store secrets in source control, plain-text preferences, logs, or crash reports.
- Do not treat an IP address, device name, or UDP discovery packet as identity.
- Do not use the six-digit code as a long-term encryption key.
- Use a maintained, reviewed authenticated key-exchange protocol and verify peer identity.
- Add replay protection, expiry, attempt limits, and revocation.
- Do not enable task requests until authenticated transport is implemented and tested.
- Request only the Android permissions required by the selected transport and OS version.

## Accessibility and mobile layout

- Large touch targets and readable status text.
- Portrait-first responsive layout for phone and tablet.
- Do not rely on hover or keyboard-only actions.
- Provide clear progress and error states without exposing secrets.

## Not implemented yet

This file is a UI specification. There is no Android Gradle project, Kotlin UI, Wi-Fi Direct transport, persistent pairing storage, or authenticated handshake in this milestone.
