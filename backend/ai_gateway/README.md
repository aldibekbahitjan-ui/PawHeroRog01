# PawHero AI gateway

Reference Python 3.11+ server for the Android client. Uses only the Python standard library. It is included as source and has **not been deployed**. No provider key or working AI access is included in the app.

The manual diary, camera exercise detection and yoga remain usable without this service. Camera workout video is processed on the phone. A meal image or assistant message is sent only after the user requests analysis; the gateway does not receive the profile or Health Connect history automatically.

## Run and verify

Tests do not need keys and never contact an external provider:

```sh
python3 -m unittest discover -s backend/ai_gateway -p 'test_*.py' -v
```

Configure through a secret manager or the service's environment, without committing values:

| Variable | Value |
| --- | --- |
| `PAWHERO_TOKEN_SECRET` | Random secret of at least 32 bytes, shared only with the trusted token issuer |
| `GEMINI_API_KEY` | Server-side Gemini provider key; absent means requests return `503 provider_not_configured` |
| `PAWHERO_GEMINI_MODEL` | `gemini-2.5-flash-lite` (default) or `gemini-2.5-flash` |

Run behind a TLS reverse proxy on the same host:

```sh
python3 backend/ai_gateway/gateway.py serve --host 127.0.0.1 --port 8088
```

`GET /healthz` reports process availability and whether a provider key was supplied; it does not probe Gemini or authenticate a client. `POST /v1/assistant` requires a bearer credential. The process binds to loopback by default; the reference HTTP server does not terminate TLS itself. Do not expose its plaintext listener to the internet.

Example Caddy site (replace the hostname with one you control):

```caddyfile
ai.example.com {
    request_body {
        max_size 1500000
    }
    reverse_proxy 127.0.0.1:8088 {
        transport http {
            dial_timeout 3s
            response_header_timeout 38s
        }
    }
}
```

Keep request body, `Authorization`, provider key and prompt logging disabled in the ingress and surrounding infrastructure. Supply explicit retention, privacy and provider-processing terms before operating a public service. Egress must allow only the configured Gemini host needed by this worker. The Python provider call honors normal proxy and CA trust configuration and never follows redirects.

## Authentication and Android setup

Tokens are HMAC-SHA256 signed envelopes bound to audience `pawhero-ai`, a pseudonymous subject, version and expiry. Default TTL is 15 minutes; the maximum is one hour. The server validates the signature, lifetime and exact claims before reading the body. Tokens can be replayed until expiry; protect them with TLS and short lifetimes. Rotating the signing secret invalidates previously issued tokens.

For a private staging build, a trusted operator can issue a token **after authenticating the intended user**:

```sh
umask 077
python3 backend/ai_gateway/gateway.py issue-token --subject account_17 --ttl 900 > /tmp/pawhero-access-token
```

The command prints a credential, so redirect it to a private file rather than logs. There is no public token-issuing endpoint, password store or simulated login. For a public product, connect a real identity service to `issue_token` or replace this verifier with your identity provider's validated access tokens. That identity and Android sign-in flow are not implemented by this reference server.

Developer Android configuration belongs in untracked `local.properties`:

```properties
AI_GATEWAY_BASE_URL=https://ai.example.com
AI_GATEWAY_DEV_TOKEN=<short-lived token issued by the trusted operator>
```

Sync/build after changing those values. The endpoint may include a base path if the ingress rewrites it, but must use HTTPS and contain no credentials, query string or fragment. The Android client calls `<base>/v1/assistant` and refuses redirects.

`AI_GATEWAY_DEV_TOKEN` is used only in debug builds; it is extractable from such an APK and expires normally. Release builds force it to the empty string. The former `GEMINI_API_KEY` Android field is always empty and ignored; provider keys belong only on the server. A real Android sign-in integration should supply its short-lived credential with `AiGatewaySession.setAccessToken(token)` and call `AiGatewaySession.clear()` on sign-out. That session is memory-only and is not exported in backups. Without a configured endpoint or session the app explains that AI is unavailable and does not send the request.

## Request/response contract

```json
{
  "language": "RU",
  "message": "Что это за блюдо?",
  "conversation": [{"text": "Предыдущее сообщение", "isUser": true}],
  "image": {"mimeType": "image/jpeg", "data": "<base64 JPEG>"}
}
```

`message` and `image` are individually optional; at least one is required. `language` supports EN, RU, KK, ZH, ES, JA and FR. Conversation is at most eight turns of 1,200 characters; the new message is at most 4,000 characters. The client scales images to at most 1,024 px on the longest side, encodes JPEG and limits it to 800,000 bytes. Server validation checks JPEG framing/dimensions without decoding pixels. HTTP bodies are limited to 1,500,000 bytes; compressed and chunked uploads are rejected.

Answers have a single `result` object. A chat answer contains `chatResponse`. A meal answer additionally needs all of `dishName`, positive `servingGrams`, nonnegative bounded `calories`, `protein`, `carbs` and `fat`; `isHealthy` is optional. Non-finite, incomplete or out-of-range results are rejected. The app treats meal estimates as a draft for user review, not an automatically saved diary entry.

```json
{"result":{"chatResponse":"Приблизительная оценка; проверьте перед сохранением.","dishName":"Овсяная каша","servingGrams":250,"calories":180,"protein":6,"carbs":30,"fat":4}}
```

Errors have only a stable code, never provider response bodies, prompts or credentials. Typical statuses: 401/403 for access, 400/413/415/422 for an invalid request, 429 for a quota, 502/503 for provider or configuration errors, 504 for provider deadline. The Android UI handles these as recoverable states and leaves the diary unchanged.

## Limits and operational scope

- Ten accepted requests per pseudonymous account per minute, 60 globally; four concurrent provider processes and eight HTTP handler threads. Excess requests receive 429 or 503. These in-memory quotas reset on restart and do not span replicas; use a shared quota store and billing limits before scaling.
- The provider runs in an isolated spawned worker with a 25-second deadline; stalled DNS/socket work is terminated. Provider output is capped at 65,536 bytes, the client response at 32,768 UTF-8 bytes. The Android client uses a bounded queue, cancellation disconnect and a 35-second overall deadline.
- No request/response content, images, tokens or provider errors are logged or saved by this process. The configured AI provider and reverse proxy have their own policies; the operator is responsible for them.
- Gemini URLs and model names are fixed by server code/configuration; client URLs, redirects, arbitrary tools and uploaded instructions cannot change the egress endpoint.
- `PawAvatarCloudClient` is a separate avatar-storage API. This gateway does **not** implement avatar storage, ownership or renders, and must not be advertised as doing so.

Live Gemini responses, provider billing, identity integration, TLS deployment and handling of production traffic have not been verified by the local tests. Do not treat this reference implementation or a configured URL as proof that a production AI service is running.
