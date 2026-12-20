"""Tests for the in-memory pairing approval state."""
import unittest

from pairing import PairingSession


class FakeClock:
    def __init__(self):
        self.now = 100.0

    def __call__(self):
        return self.now


class PairingSessionTests(unittest.TestCase):
    def setUp(self):
        self.clock = FakeClock()
        self.session = PairingSession(clock=self.clock, code="123456")

    def test_begin_creates_pending_code(self):
        self.assertEqual(self.session.begin(), "123456")
        self.assertEqual(self.session.state, PairingSession.PENDING)
        self.assertEqual(self.session.attempts_remaining, 5)

    def test_correct_code_approves_once(self):
        self.session.begin()
        self.assertTrue(self.session.approve("123456"))
        self.assertEqual(self.session.state, PairingSession.PAIRED)
        self.assertFalse(self.session.approve("123456"))

    def test_wrong_code_does_not_pair(self):
        self.session.begin()
        self.assertFalse(self.session.approve("000000"))
        self.assertEqual(self.session.state, PairingSession.PENDING)
        self.assertEqual(self.session.attempts_remaining, 4)

    def test_attempt_limit_clears_pending_code(self):
        self.session.begin()
        for _ in range(5):
            self.assertFalse(self.session.approve("000000"))
        self.assertEqual(self.session.state, PairingSession.UNPAIRED)
        self.assertEqual(self.session.attempts_remaining, 0)

    def test_expired_code_is_rejected(self):
        self.session.begin()
        self.clock.now += 121
        self.assertFalse(self.session.approve("123456"))
        self.assertEqual(self.session.state, PairingSession.EXPIRED)

    def test_revoke_clears_pairing(self):
        self.session.begin()
        self.assertTrue(self.session.approve("123456"))
        self.session.revoke()
        self.assertEqual(self.session.state, PairingSession.REVOKED)

    def test_cannot_begin_again_while_paired(self):
        self.session.begin()
        self.session.approve("123456")
        with self.assertRaises(RuntimeError):
            self.session.begin()

    def test_invalid_code_types_are_rejected(self):
        self.session.begin()
        for value in (None, 123456, "12345", "abcdef"):
            with self.subTest(value=value):
                self.assertFalse(self.session.approve(value))

    def test_invalid_configuration_is_rejected(self):
        with self.assertRaises(ValueError):
            PairingSession(ttl_seconds=0)
        with self.assertRaises(ValueError):
            PairingSession(max_attempts=0)


if __name__ == "__main__":
    unittest.main()
