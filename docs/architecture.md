# Architecture

```mermaid
flowchart LR
  B[Vue / Vuetify browser] -->|cookie + CSRF REST| A[Express API]
  A --> M[(MongoDB)]
  A --> S[Private storage adapter]
  A --> J[(Processing jobs)]
  W[In-process worker] --> J
  W --> S
  W --> X[Extractor interface]
  X --> O[OpenAI Responses API]
  X --> K[Deterministic mock]
  W --> M
  A --> D[Deterministic matcher]
```

## Boundaries and domain model

`User` owns `UploadedDocument`, `Subscription`, and `DealMatch`. Controllers always derive ownership from the authenticated token. `Deal` is centrally managed and keeps an append-only audit summary. `AIProcessingRun` records model, schema/prompt versions, latency, token usage, estimated cost, confidence, and safe failure information. Money is integer agorot throughout persistence and calculations.

The API/controllers validate transport data and delegate to services. The shared package owns extraction schemas, confidence policy, eligibility evaluation, cost projections, warnings, and ranking. Mongo models are infrastructure. Storage, extraction, and worker boundaries are replaceable interfaces.

## Upload lifecycle

```mermaid
sequenceDiagram
  participant U as User
  participant A as API
  participant S as Private storage
  participant Q as Mongo job
  participant W as Worker
  U->>A: multipart document
  A->>A: size, MIME, magic bytes, SHA-256
  A->>S: randomized key
  A->>Q: unique queued job
  A-->>U: 202 Accepted
  W->>Q: atomic lock
  W->>S: read bytes
  W->>W: extract, validate, retry once
  W-->>U: needs_review / failed (polled)
```

Jobs use a unique document key and atomic `findOneAndUpdate` lock; stale locks can be reclaimed. A BullMQ adapter can replace this local runner without changing upload controllers.

## AI and matching flow

AI receives document bytes, MIME type, a conservative prompt, and a strict schema. It does not receive passwords, cookies, auth tokens, or profile data. Validated extraction remains unconfirmed until user review. Matching then filters active/category/date/eligibility/line constraints, calculates 12/24-month costs, assesses material feature reductions, emits deterministic warnings, and scores savings 50%, compatibility 25%, freshness 15%, and extraction confidence 10%.

## Security boundaries

HTTP-only short-lived auth cookies, SameSite=Lax, double-submit CSRF, Argon2id, explicit CORS, Helmet, request IDs, endpoint rate limits, path-safe random storage keys, upload signatures, log redaction, and resource ownership checks define the initial boundary. Production deployments should add a managed secret store, TLS termination, malware scanning, refresh-token rotation or server sessions, backups, and object storage with retention enforcement.

## Future integrations

Add S3 by implementing `FileStorage`; add BullMQ through the job runner boundary; add provider feeds through reviewed deal-source adapters; and add notifications/affiliate conversions as event consumers. None require changing deterministic financial logic.
