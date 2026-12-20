"""In-memory pairing approval state for the SATISFY prototype.

This is a state-machine foundation only. It is NOT peer authentication,
encryption, or a secure key exchange. Never use it to authorize network tasks.
"""
import hmac
import secrets
import threading
import time


class PairingSession:
    UNPAIRED = "unpaired"
    PENDING = "pending"
    PAIRED = "paired"
    REVOKED = "revoked"
    EXPIRED = "expired"

    def __init__(self, ttl_seconds=120, max_attempts=5, clock=None):
        if (
            isinstance(ttl_seconds, bool)
            or not isinstance(ttl_seconds, (int, float))
            or ttl_seconds <= 0
        ):
            raise ValueError("ttl_seconds must be positive")
        if (
            isinstance(max_attempts, bool)
            or not isinstance(max_attempts, int)
            or max_attempts <= 0
        ):
            raise ValueError("max_attempts must be a positive integer")

        self.ttl_seconds = ttl_seconds
        self.max_attempts = max_attempts
        self._clock = clock or time.monotonic
        self._state = self.UNPAIRED
        self._code = None
        self._expires_at = None
        self._attempts = 0
        self._lock = threading.Lock()

    @property
    def state(self):
        with self._lock:
            self._expire_if_needed()
            return self._state

    @property
    def attempts_remaining(self):
        with self._lock:
            self._expire_if_needed()
            return max(0, self.max_attempts - self._attempts)

    def begin(self):
        with self._lock:
            self._expire_if_needed()
            if self._state == self.PAIRED:
                raise RuntimeError("Revoke the existing pairing before starting again")
            if self._state == self.PENDING:
                raise RuntimeError("A pairing attempt is already pending")

            self._code = f"{secrets.randbelow(1_000_000):06d}"
            self._expires_at = self._clock() + self.ttl_seconds
            self._attempts = 0
            self._state = self.PENDING
            return self._code

    def approve(self, submitted_code):
        with self._lock:
            self._expire_if_needed()
            if self._state != self.PENDING:
                return False

            self._attempts += 1
            valid_format = (
                isinstance(submitted_code, str)
                and len(submitted_code) == 6
                and submitted_code.isascii()
                and submitted_code.isdigit()
            )
            if valid_format and hmac.compare_digest(submitted_code, self._code):
                self._state = self.PAIRED
                self._clear_code()
                return True

            if self._attempts >= self.max_attempts:
                self._state = self.UNPAIRED
                self._clear_code()
            return False

    def revoke(self):
        with self._lock:
            self._clear_code()
            self._state = self.REVOKED

    def _expire_if_needed(self):
        if (
            self._state == self.PENDING
            and self._expires_at is not None
            and self._clock() >= self._expires_at
        ):
            self._state = self.EXPIRED
            self._clear_code()

    def _clear_code(self):
        self._code = None
        self._expires_at = None
