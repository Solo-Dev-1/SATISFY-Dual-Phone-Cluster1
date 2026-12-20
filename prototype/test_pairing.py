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
        self.session = PairingSession(clock=self.clock)
        self.code = self.session.begin()

    def test_begin_creates_six_digit_pending_code(self):
        self.assertEqual(len(self.code), 6)
        self.assertTrue(self.code.isascii() and self.code.isdigit())
        self.assertEqual(self.session.state, PairingSession.PENDING)
        self.assertEqual(self.session.attempts_remaining, 5)

    def test_correct_code_approves_once(self):
        self.assertTrue(self.session.approve(self.code))
        self.assertEqual(self.session.state, PairingSession.PAIRED)
        self.assertFalse(self.session.approve(self.code))

    def test_wrong_code_does_not_pair(self):
        wrong_code = "000000" if self.code != "000000" else "000001"
        self.assertFalse(self.session.approve(wrong_code))
        self.assertEqual(self.session.state, PairingSession.PENDING)
        self.assertEqual(self.session.attempts_remaining, 4)

    def test_attempt_limit_clears_pending_code(self):
        wrong_code = "000000" if self.code != "000000" else "000001"
        for _ in range(5):
            self.assertFalse(self.session.approve(wrong_code))
        self.assertEqual(self.session.state, PairingSession.UNPAIRED)
        self.assertEqual(self.session.attempts_remaining, 0)

    def test_expired_code_is_rejected(self):
        self.clock.now += 120
        self.assertFalse(self.session.approve(self.code))
        self.assertEqual(self.session.state, PairingSession.EXPIRED)

    def test_state_property_expires_pending_code(self):
        self.clock.now += 120
        self.assertEqual(self.session.state, PairingSession.EXPIRED)

    def test_revoke_clears_pairing(self):
        self.assertTrue(self.session.approve(self.code))
        self.session.revoke()
        self.assertEqual(self.session.state, PairingSession.REVOKED)

    def test_cannot_begin_again_while_paired(self):
        self.session.approve(self.code)
        with self.assertRaises(RuntimeError):
            self.session.begin()

    def test_cannot_replace_pending_code(self):
        with self.assertRaises(RuntimeError):
            self.session.begin()

    def test_invalid_code_types_are_rejected(self):
        for value in (None, 123456, "12345", "abcdef", "１２３４５６"):
            with self.subTest(value=value):
                self.assertFalse(self.session.approve(value))

    def test_invalid_configuration_is_rejected(self):
        for value in (0, -1, True, "120"):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    PairingSession(ttl_seconds=value)
        for value in (0, -1, True, 2.5):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    PairingSession(max_attempts=value)


if __name__ == "__main__":
    unittest.main()
