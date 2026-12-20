"""In-memory pairing approval state for the SATISFY prototype.

This is a UX/state-machine foundation only. It is NOT peer authentication,
encryption, or a secure key exchange. Do not use it to authorize network tasks.
"""
import secrets
import time
import hmac


class PairingSession:
    UNPAIRED = "unpaired"
    PENDING = "pending"
    PAIRED = "paired"
    REVOKED = "revoked"
    EXPIRED = "expired"

    def __init__(self, ttl_seconds=120, max_attempts=5, clock=None, code=None):
        if isinstance(ttl_seconds, bool) or not isinstance(ttl_seconds, (int, float)) or ttl_seconds <= 0:
            raise ValueError("ttl_seconds must be positive")
        if isinstance(max_attempts, bool) or not isinstance(max_attempts, int) or max_attempts <= 0:
            raise ValueError("max_attempts must be a positive integer")
        self.ttl_seconds = ttl_seconds
        self.max_attempts = max_attempts
        self._clock = clock or time.monotonic
        self._test_code = code
        self.state = self.UNPAIRED
        self._code = None
        self._expires_at = None
        self._attempts = 0

    @property
    def attempts_remaining(self):
        return max(0, self.max_attempts - self._attempts)

    def begin(self):
        if self.state == self.PAIRED:
            raise RuntimeError("Revoke the existing pairing before starting again")
        self._code = self._test_code or f"{secrets.randbelow(1_000_000):06d}"
        self._expires_at = self._clock() + self.ttl_seconds
        self._attempts = 0
        self.state = self.PENDING
        return self._code

    def approve(self, submitted_code):
        if self.state != self.PENDING:
            return False
        if self._clock() >= self._expires_at:
            self.state = self.EXPIRED
            self._clear_code()
            return False
        if self._attempts >= self.max_attempts:
            self.state = self.UNPAIRED
            self._clear_code()
            return False

        self._attempts += 1
        valid_format = isinstance(submitted_code, str) and len(submitted_code) == 6 and submitted_code.isdigit()
        if valid_format and hmac.compare_digest(submitted_code, self._code):
            self.state = self.PAIRED
            self._clear_code()
            return True

        if self._attempts >= self.max_attempts:
            self.state = self.UNPAIRED
            self._clear_code()
        return False

    def revoke(self):
        self._clear_code()
        self.state = self.REVOKED

    def _clear_code(self):
        self._code = None
        self._expires_at = None
