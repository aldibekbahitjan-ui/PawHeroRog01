"""Gateway contract tests: no provider credentials and no external network access."""
from __future__ import annotations

import base64
import hashlib
import hmac
import http.client
import io
import json
from pathlib import Path
import sys
import threading
import time
import unittest
from contextlib import redirect_stderr

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gateway as g

SECRET = b"test-only-secret-not-for-deployment-0123456789"
MEAL = {"dishName": "Oatmeal", "servingGrams": 250, "calories": 180,
        "protein": 6, "carbs": 30, "fat": 4, "chatResponse": "Approximate; review before saving."}


def fake_provider_worker(pipe, key, model, payload):
    # The injected child process never constructs a socket or contacts a provider.
    request = json.loads(payload)
    pipe.send({"result": {"chatResponse": request["contents"][-1]["parts"][-1]["text"]}})
    pipe.close()


def stalled_provider_worker(pipe, key, model, payload):
    time.sleep(20)


class GatewayContractTests(unittest.TestCase):
    def expect_error(self, status, call):
        with self.assertRaises(g.GatewayError) as result:
            call()
        self.assertEqual(status, result.exception.status)

    def test_authentication_valid_expiry_and_tampering(self):
        token = g.issue_token(SECRET, "account_17", ttl=60, now=1000)
        self.assertEqual("account_17", g.authenticate("Bearer " + token, SECRET, now=1059))
        for auth, now in ((None, 1000), ("Basic " + token, 1000), ("Bearer " + token, 1060),
                          ("Bearer " + token, 900), ("Bearer " + token + "x", 1000)):
            self.expect_error(401, lambda auth=auth, now=now: g.authenticate(auth, SECRET, now))
        self.expect_error(401, lambda: g.authenticate("Bearer " + token, b"different-key" * 4, 1000))

    def test_token_parameters_and_signed_wrong_claims(self):
        for subject, ttl in (("person@example.com", 60), ("valid", 0), ("valid", 3601)):
            with self.assertRaises(ValueError):
                g.issue_token(SECRET, subject, ttl, 1000)
        claims = {"sub": "valid", "aud": "other-service", "iat": 1000, "exp": 1060, "v": 1}
        payload = g._b64(json.dumps(claims).encode())
        signature = g._b64(hmac.new(SECRET, payload.encode(), hashlib.sha256).digest())
        self.expect_error(401, lambda: g.authenticate("Bearer " + payload + "." + signature, SECRET, 1000))

    def test_strict_json_rejects_duplicate_and_nonfinite_data(self):
        for raw in ('{"language":"EN","language":"RU"}', '{"calories":NaN}',
                    '{"calories":Infinity}', b'"\xff"', '{"unclosed":'):
            self.expect_error(400, lambda raw=raw: g.strict_json(raw))

    def test_request_validation_before_provider(self):
        valid = g.validate_request({"language": "RU", "message": "  Вода после ходьбы?  "})
        self.assertEqual("Вода после ходьбы?", valid["message"])
        self.assertEqual([], valid["conversation"])
        for value in ([], {"message": ""}, {"message": "x", "providerUrl": "https://example.org"},
                      {"message": "x" * 4001}, {"message": "x", "language": "unknown"},
                      {"message": "x", "conversation": [{"text": "x", "isUser": 1}]},
                      {"message": "x", "conversation": [{"text": "x", "isUser": True}] * 9}):
            self.expect_error(422, lambda value=value: g.validate_request(value))

    def test_image_limits_and_dimensions(self):
        for image in ({"mimeType": "image/png", "data": "AAAA"},
                      {"mimeType": "image/jpeg", "data": "not-base64"},
                      {"mimeType": "image/jpeg", "data": base64.b64encode(b"not-jpeg").decode()},
                      {"mimeType": "image/jpeg", "data": "A" * 1_066_669}):
            self.expect_error(422, lambda image=image: g.validate_request({"image": image}))
        # A malformed JPEG claiming a 65535px width is rejected without decoding pixels.
        huge_frame = b"\xff\xd8\xff\xc0\x00\x0b\x08\x00\x01\xff\xff\x01\x01\x11\x00\xff\xd9"
        image = {"mimeType": "image/jpeg", "data": base64.b64encode(huge_frame).decode()}
        self.expect_error(422, lambda: g.validate_request({"image": image}))

    def test_provider_payload_uses_fixed_system_and_language(self):
        request = g.validate_request({"language": "KK", "message": "hello",
                                      "conversation": [{"text": "previous", "isUser": False}]})
        body = json.loads(g.provider_payload(request))
        self.assertEqual("model", body["contents"][0]["role"])
        self.assertEqual("hello", body["contents"][-1]["parts"][-1]["text"])
        self.assertIn("Kazakh", body["system_instruction"]["parts"][0]["text"])
        self.assertEqual(["chatResponse"], body["generationConfig"]["responseSchema"]["required"])
        with self.assertRaises(ValueError):
            g.Settings(SECRET, model="../../different-provider")

    def test_result_cannot_create_partial_or_impossible_meal(self):
        self.assertEqual(MEAL, g.validate_result(MEAL))
        for value in ({"chatResponse": ""}, {"chatResponse": "hello", "dishName": "Food"},
                      dict(MEAL, calories=-1), dict(MEAL, protein=True), dict(MEAL, fat=float("nan")),
                      dict(MEAL, servingGrams=0), dict(MEAL, calories=20001),
                      dict(MEAL, unexpected="field"), dict(MEAL, isHealthy="true")):
            self.expect_error(502, lambda value=value: g.validate_result(value))

    def test_provider_envelope_requires_complete_answer(self):
        envelope = {"candidates": [{"finishReason": "STOP", "content": {"parts": [
            {"text": "secret thought", "thought": True}, {"text": json.dumps(MEAL)}]}}]}
        self.assertEqual(MEAL, g.extract_result(json.dumps(envelope).encode()))
        envelope["candidates"][0]["finishReason"] = "MAX_TOKENS"
        self.expect_error(502, lambda: g.extract_result(json.dumps(envelope).encode()))
        self.expect_error(502, lambda: g.extract_result(b'{"promptFeedback":{"blockReason":"SAFETY"}}'))
        self.expect_error(502, lambda: g.extract_result(b'[]'))

    def test_rate_limit_per_identity_global_and_expiration(self):
        now = [0.0]
        limiter = g.RateLimiter(per_subject=2, global_limit=3, window=60, clock=lambda: now[0])
        self.assertTrue(limiter.allow("one"))
        self.assertTrue(limiter.allow("one"))
        self.assertFalse(limiter.allow("one"))
        self.assertTrue(limiter.allow("two"))
        self.assertFalse(limiter.allow("three"))
        now[0] = 60
        self.assertTrue(limiter.allow("three"))
        self.assertEqual({"three"}, set(limiter.subjects))

    def test_provider_not_configured_and_deadline_are_explicit(self):
        request = g.validate_request({"message": "hello"})
        self.expect_error(503, lambda: g.call_provider(g.Settings(SECRET), request, fake_provider_worker))
        result = g.call_provider(g.Settings(SECRET, "test-key"), request, fake_provider_worker)
        self.assertEqual({"chatResponse": "hello"}, result)
        started = time.monotonic()
        self.expect_error(504, lambda: g.call_provider(g.Settings(SECRET, "test-key", provider_deadline=.1), request, stalled_provider_worker))
        self.assertLess(time.monotonic() - started, 4)

    def test_failed_provider_releases_inflight_slot(self):
        def failing_provider(*_):
            raise g.GatewayError(503, "provider_unavailable")
        app = g.GatewayApplication(g.Settings(SECRET), provider=failing_provider)
        for _ in range(8):
            self.expect_error(503, lambda: app.answer(b'{"message":"hello"}'))
        self.assertTrue(app.inflight.acquire(blocking=False))
        app.inflight.release()


class GatewayHttpTests(unittest.TestCase):
    def setUp(self):
        self.calls = []
        self.reply = {"chatResponse": "Informational response; no data saved."}
        def provider(settings, request):
            self.calls.append(request)
            return self.reply
        self.app = g.GatewayApplication(g.Settings(SECRET), provider=provider)
        self.server = g.GatewayServer(("127.0.0.1", 0), self.app)
        self.thread = threading.Thread(target=self.server.serve_forever, kwargs={"poll_interval": .01}, daemon=True)
        self.thread.start()
        self.authorization = "Bearer " + g.issue_token(SECRET, "test-account")

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.thread.join(timeout=2)

    def request(self, method="POST", path="/v1/assistant", body=b'{"message":"hello"}', headers=None):
        connection = http.client.HTTPConnection(*self.server.server_address, timeout=3)
        try:
            connection.request(method, path, body=body, headers=headers or {
                "Authorization": self.authorization, "Content-Type": "application/json"})
            response = connection.getresponse()
            return response.status, dict(response.getheaders()), response.read()
        finally:
            connection.close()

    def manual_post(self, headers):
        connection = http.client.HTTPConnection(*self.server.server_address, timeout=3)
        try:
            connection.putrequest("POST", "/v1/assistant")
            for name, value in headers:
                connection.putheader(name, value)
            connection.endheaders(b"{}")
            response = connection.getresponse()
            return response.status, response.read()
        finally:
            connection.close()

    def test_authenticated_success_is_uncached_and_never_saved_by_gateway(self):
        status, headers, body = self.request()
        self.assertEqual(200, status)
        self.assertEqual(self.reply, json.loads(body)["result"])
        self.assertEqual("no-store", headers["Cache-Control"])
        self.assertEqual("close", headers["Connection"])
        self.assertEqual("hello", self.calls[0]["message"])

    def test_missing_auth_does_not_contact_provider_or_log_prompt(self):
        stderr = io.StringIO()
        with redirect_stderr(stderr):
            status, _, body = self.request(body=b'{"message":"private food details"}', headers={"Content-Type": "application/json"})
        self.assertEqual(401, status)
        self.assertEqual([], self.calls)
        self.assertNotIn(b"private food details", body)
        self.assertEqual("", stderr.getvalue())

    def test_invalid_http_framing_never_calls_provider(self):
        common = [("Authorization", self.authorization), ("Content-Type", "application/json")]
        cases = ((400, common),
                 (400, common + [("Content-Length", "2"), ("Transfer-Encoding", "chunked")]),
                 (400, common + [("Content-Length", "2"), ("Content-Length", "2")]),
                 (400, common + [("Content-Length", "9" * 100)]),
                 (413, common + [("Content-Length", str(g.MAX_REQUEST + 1))]),
                 (401, common + [("Authorization", self.authorization), ("Content-Length", "2")]))
        for expected, headers in cases:
            self.assertEqual(expected, self.manual_post(headers)[0])
        self.assertEqual([], self.calls)

    def test_unicode_response_matches_advertised_utf8_limit(self):
        self.reply = {"chatResponse": "я" * 6000}
        status, _, body = self.request()
        self.assertEqual(200, status)
        self.assertEqual(self.reply, json.loads(body)["result"])
        self.assertLess(len(body), g.MAX_RESPONSE)

    def test_routes_health_and_unknown_endpoint(self):
        status, _, body = self.request("GET", "/healthz", None)
        self.assertEqual(200, status)
        self.assertFalse(json.loads(body)["aiConfigured"])
        self.assertEqual(404, self.request("POST", "/v1/assistant?url=other")[0])
        self.assertEqual([], self.calls)

    def test_rate_limit_and_server_busy_are_recoverable(self):
        self.app.limiter = g.RateLimiter(per_subject=1)
        self.assertEqual(200, self.request()[0])
        status, headers, _ = self.request()
        self.assertEqual(429, status)
        self.assertEqual("60", headers["Retry-After"])
        self.app.limiter = g.RateLimiter()
        for _ in range(4):
            self.app.inflight.acquire()
        try:
            self.assertEqual(503, self.request()[0])
        finally:
            for _ in range(4):
                self.app.inflight.release()
        self.assertEqual(200, self.request()[0])


if __name__ == "__main__":
    unittest.main()
