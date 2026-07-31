# SubSave

SubSave is a production-oriented MVP for finding recurring subscription savings from uploaded invoices. It starts with Israeli mobile plans, works in Hebrew and English, and keeps AI in a deliberately narrow role: document extraction. Users review every extraction; eligibility, costs, warnings, and ranking are deterministic.

## What is included

- Vue 3, TypeScript, Vuetify, Router, Pinia, Axios, i18n, and responsive RTL/LTR UI
- Express, TypeScript, MongoDB/Mongoose, Zod, Pino, Helmet, CORS, Multer, and rate limiting
- Argon2id login with short-lived HTTP-only cookie and CSRF protection
- Private local storage adapter, magic-byte upload validation, SHA-256 per-user deduplication, and ownership enforcement
- Mongo-backed asynchronous worker with atomic job locking, retries, and failure/manual-entry paths
- Strict versioned extraction schema plus deterministic mock scenarios and server-only OpenAI adapter
- Integer-agorot 12/24-month pricing, eligibility, compatibility, warnings, ranking, and score breakdowns
- User dashboard/review/comparison flow; admin deal CRUD, verification/audit state, failures, runs, and unit-economics statistics APIs
- 16 fictional seed deals, sample subscription/matches, tests, Docker Compose, and CI

## Architecture

This npm-workspace monorepo contains:

```text
apps/client       Vue web application
apps/server       API, worker, Mongo models, storage and AI adapters
packages/shared   schemas and deterministic financial/domain logic
docs              architecture, extraction, matching and roadmap
```

See [architecture](docs/architecture.md), [AI extraction](docs/ai-extraction.md), and [deal matching](docs/deal-matching.md).

## Local setup

Prerequisites: Node.js 20+, npm 10+, and Docker (or a local MongoDB 7+).

```bash
cp .env.example .env
npm install
docker compose up -d mongo
npm run seed
npm run dev
```

On PowerShell, use `Copy-Item .env.example .env`. The client is at `http://localhost:5173`; the API is at `http://localhost:3000`. Vite proxies `/api` during development.

Seed credentials default to `admin@example.local` / `AdminDemo!2026` and `user@example.local` / `UserDemo!2026` only when seed-specific environment values are omitted. Change them in `.env`; these are development fixtures, never production defaults.

## Mocked AI

No paid request is needed:

```env
AI_PROVIDER=mock
MOCK_AI_SCENARIO=success
```

Supported scenarios are `success`, `low_confidence`, `invalid`, `timeout`, `rate_limit`, and `failure`. Restart the API after changing one. Three sanitized representations live in `apps/server/fixtures`.

## Real OpenAI extraction

Set these only on the server:

```env
AI_PROVIDER=openai
OPENAI_API_KEY=your-server-side-key
OPENAI_EXTRACTION_MODEL=gpt-5.6-luna
```

The browser never receives the key. The adapter uses the OpenAI Responses API with file input and strict JSON-schema output, then independently validates the result with Zod. Review current model availability, pricing, data controls, regional requirements, and retention terms before production use.

## Configuration

`.env.example` lists every supported variable. Production requires a random `AUTH_SECRET` of at least 32 characters. Important controls include the exact CORS `CLIENT_URL`, cookie domain, upload size/directory, extraction confidence threshold, AI provider/model, deal freshness, and documented retention period. Configuration is validated and unsafe production auth defaults fail fast.

## Tests and builds

```bash
npm run typecheck
npm run lint
npm test
npm run build
npm audit --audit-level=high
```

Tests never use OpenAI. Shared tests cover money normalization, promotions, fees, 12/24-month savings, rules, customer/line compatibility, scoring inputs, confidence, and strict AI validation. API integration tests use an ephemeral MongoDB and cover registration/login, cookie access, upload signatures, ownership, deletion, and admin authorization. Client tests cover authentication validation, upload/privacy content, confidence policy, comparison money handling, and admin guard policy.

## Docker

Set a strong `AUTH_SECRET` in `.env`, then run:

```bash
docker compose up --build
```

Open `http://localhost:8080`. Mongo and uploads use named persistent volumes. To seed a fully containerized environment, run `docker compose exec server npm run seed -w @subsave/server`.

## Security and privacy

Uploads are private and are never served as static assets. API responses omit storage keys and hashes. Server logs redact auth/cookie/key/document/prompt fields. Controllers never accept a frontend `userId`. State changes require CSRF tokens. Filenames do not form storage paths, file signatures are verified, auth/upload endpoints are rate limited, and admin mutations retain audit metadata.

Before public launch, arrange an independent threat model and penetration test; add TLS, managed secrets, refresh-token rotation or server-side sessions, account recovery/email verification, malware scanning/content disarm, object-storage lifecycle enforcement, backup/restore drills, deletion reconciliation, security monitoring, and applicable Israeli privacy/consumer-law review.

## Known MVP limitations

- The in-process worker is appropriate for a single API replica; use a dedicated queue for horizontal scale.
- Retention is configured/documented but not yet enforced by a scheduled purge.
- Local storage has no malware scanning; S3/object storage is represented only by the interface boundary.
- Deal draft extraction is a conservative server-side draft parser; a full reviewed multimodal OpenAI deal-source adapter remains future work.
- Optional natural-language match explanations are disabled; the UI presents deterministic reasons and warnings.
- The access cookie is short-lived and has no refresh rotation, account recovery, MFA, or email verification.
- Admin monitoring endpoints exist; the UI focuses on headline metrics and deal operations rather than every raw table.
- Playwright E2E is not included; the core path is covered at domain/API/client levels.
- Affiliate clicks/conversions are modeled only as placeholders and no affiliate network is integrated.

## Roadmap

See [future roadmap](docs/future-roadmap.md). The recommended next engineering steps are managed private object storage plus malware scanning, a durable multi-worker queue, refresh/session rotation, scheduled retention/deletion jobs, richer extraction evaluations, Playwright coverage, and reviewed provider deal feeds.
