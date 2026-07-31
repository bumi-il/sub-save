# Build a Production-Oriented MVP for an AI-Powered Subscription Savings Platform

You are acting as a senior full-stack engineer, software architect, product engineer, and security-minded technical lead.

Your task is to build a complete, runnable MVP for a web application that helps users identify recurring subscriptions from uploaded invoices and compare them against better available deals.

The product should initially focus on Israeli telecom subscriptions, especially mobile phone plans, but the architecture must support adding other recurring-subscription categories later, such as:

* Home internet
* Television
* Streaming services
* Insurance
* Gym memberships
* Software subscriptions
* Electricity providers
* Other monthly or annual recurring services

Do not build a disposable prototype. Build a clean, maintainable MVP with a sensible architecture, clear documentation, automated tests, Docker support, and production-oriented security practices.

---

# 1. Product Goal

The application allows a user to upload an invoice, bill, receipt, screenshot, or PDF related to a recurring subscription.

The system should:

1. Store the uploaded document securely.
2. Use the OpenAI API to analyze the document.
3. Extract the subscription details into a validated structured format.
4. Ask the user to review and confirm the extracted information.
5. Compare the confirmed subscription against a central database of available deals.
6. Rank relevant alternatives.
7. Calculate estimated monthly and annual savings.
8. Explain the important differences between the current subscription and each suggested deal.
9. Track AI-processing cost and extraction quality.
10. Prepare the application for future affiliate links and automatic deal ingestion.

The AI must not make the final financial comparison on its own.

AI should be used for extracting structured information from unstructured documents and for producing user-friendly explanations.

Filtering, eligibility checks, ranking, and savings calculations must be deterministic application logic.

---

# 2. MVP Scope

Build the following MVP features.

## User features

* User registration
* Login
* Logout
* Secure authentication
* User profile
* Upload an invoice as:

  * PDF
  * JPG
  * JPEG
  * PNG
  * WEBP
* View upload-processing status
* View extracted subscription information
* Edit incorrect extracted values
* Confirm extracted subscription
* View matching deals
* View monthly savings
* View first-year savings
* View multi-year savings when sufficient pricing information exists
* View reasons why a deal was recommended
* View important warnings and tradeoffs
* View all previously scanned subscriptions
* Rescan or reprocess a failed document
* Delete an uploaded document and its related extracted data

## Admin features

Create a basic admin interface that allows an administrator to:

* Create a deal
* Edit a deal
* Disable or archive a deal
* Set a deal expiration date
* Mark a deal as verified or unverified
* Define eligibility rules
* Define whether the deal is for new customers only
* Add affiliate metadata
* View uploaded invoices
* View failed AI extractions
* View AI usage and estimated cost
* View deal-match statistics
* View extraction-confidence statistics

Do not implement a complex role-management system in the MVP.

Support these roles:

* `user`
* `admin`

---

# 3. Recommended Technology Stack

Use the following stack unless there is a strong technical reason to deviate.

## Frontend

* Vue 3
* Vite
* TypeScript
* Vue Router
* Pinia
* Vuetify
* Axios
* VeeValidate
* Zod where useful
* Vitest
* Vue Testing Library

Use the Vue Options API for page-level components where practical, while TypeScript utility modules, stores, and reusable composables may use idiomatic modern Vue patterns.

## Backend

* Node.js
* TypeScript
* Express
* MongoDB
* Mongoose
* Zod
* OpenAI official Node SDK
* Pino for structured logging
* Multer or another secure upload middleware
* Helmet
* CORS with explicit configuration
* Rate limiting
* Vitest or Jest
* Supertest

## Infrastructure

* Docker
* Docker Compose
* MongoDB container for local development
* Local filesystem storage adapter for development
* Abstract file-storage interface prepared for future S3-compatible storage
* `.env` configuration
* Health-check endpoint
* Graceful shutdown
* CI workflow for linting, tests, and builds

Use a monorepo structure with npm workspaces.

Suggested structure:

```text
subscription-savings/
  apps/
    client/
    server/
  packages/
    shared/
  docker/
  docs/
  scripts/
  .github/workflows/
  docker-compose.yml
  package.json
  README.md
```

---

# 4. Core Domain Model

Create clean domain models.

## User

Suggested fields:

```ts
{
  email: string;
  passwordHash: string;
  role: "user" | "admin";
  displayName?: string;
  createdAt: Date;
  updatedAt: Date;
}
```

Normalize email addresses and enforce uniqueness.

## UploadedDocument

Suggested fields:

```ts
{
  userId: ObjectId;
  originalFilename: string;
  mimeType: string;
  sizeBytes: number;
  storageProvider: "local" | "s3";
  storageKey: string;
  sha256: string;
  processingStatus:
    | "uploaded"
    | "queued"
    | "processing"
    | "needs_review"
    | "completed"
    | "failed";
  processingError?: {
    code: string;
    message: string;
  };
  createdAt: Date;
  updatedAt: Date;
}
```

Use a SHA-256 hash to detect duplicate uploads for the same user.

## Subscription

Suggested fields:

```ts
{
  userId: ObjectId;
  documentId: ObjectId;
  category:
    | "mobile"
    | "internet"
    | "television"
    | "streaming"
    | "insurance"
    | "gym"
    | "software"
    | "electricity"
    | "other";
  providerName: string;
  planName?: string;
  billingFrequency: "monthly" | "annual" | "other";
  currency: "ILS" | string;
  recurringPrice: number;
  effectiveMonthlyPrice: number;
  numberOfLines?: number;
  dataAllowanceGb?: number;
  internetSpeedMbps?: number;
  contractEndDate?: Date;
  discountEndDate?: Date;
  cancellationFee?: number;
  activationFee?: number;
  equipmentFeeMonthly?: number;
  includedFeatures: string[];
  additionalFees: Array<{
    label: string;
    amount: number;
    frequency: "one_time" | "monthly" | "annual" | "unknown";
  }>;
  extractionConfidence: number;
  fieldConfidence: Record<string, number>;
  extractionWarnings: string[];
  sourceTextSummary?: string;
  confirmedByUser: boolean;
  confirmedAt?: Date;
  createdAt: Date;
  updatedAt: Date;
}
```

Store monetary values in a consistent format. Prefer integer agorot internally if practical. Otherwise document and enforce decimal-handling rules.

## Deal

Suggested fields:

```ts
{
  category: string;
  providerName: string;
  planName: string;
  description?: string;
  currency: "ILS" | string;
  recurringPrice: number;
  billingFrequency: "monthly" | "annual";
  numberOfLinesMin?: number;
  numberOfLinesMax?: number;
  dataAllowanceGb?: number;
  internetSpeedMbps?: number;
  introductoryPrice?: number;
  introductoryPeriodMonths?: number;
  regularPriceAfterIntro?: number;
  activationFee?: number;
  installationFee?: number;
  equipmentFeeMonthly?: number;
  cancellationCompensation?: number;
  newCustomersOnly: boolean;
  eligibilityRules: Array<{
    field: string;
    operator:
      | "equals"
      | "not_equals"
      | "greater_than"
      | "greater_than_or_equal"
      | "less_than"
      | "less_than_or_equal"
      | "includes"
      | "in";
    value: unknown;
  }>;
  includedFeatures: string[];
  exclusions: string[];
  sourceUrl?: string;
  affiliateUrl?: string;
  affiliateNetwork?: string;
  affiliateCampaignId?: string;
  validFrom?: Date;
  validUntil?: Date;
  lastVerifiedAt?: Date;
  verificationStatus: "verified" | "unverified" | "expired";
  active: boolean;
  createdBy: ObjectId;
  createdAt: Date;
  updatedAt: Date;
}
```

## DealMatch

Suggested fields:

```ts
{
  userId: ObjectId;
  subscriptionId: ObjectId;
  dealId: ObjectId;
  eligible: boolean;
  eligibilityReasons: string[];
  rejectionReasons: string[];
  currentMonthlyCost: number;
  proposedAverageMonthlyCostYearOne: number;
  proposedAverageMonthlyCostYearTwo?: number;
  estimatedSavingsMonthOne?: number;
  estimatedSavingsYearOne: number;
  estimatedSavingsTwoYears?: number;
  switchingCosts: number;
  score: number;
  scoreBreakdown: {
    savings: number;
    featureCompatibility: number;
    confidence: number;
    dealFreshness: number;
  };
  warnings: string[];
  explanation?: string;
  createdAt: Date;
}
```

## AIProcessingRun

Track every OpenAI request.

Suggested fields:

```ts
{
  userId?: ObjectId;
  documentId?: ObjectId;
  purpose:
    | "subscription_extraction"
    | "deal_extraction"
    | "match_explanation";
  model: string;
  status: "started" | "completed" | "failed";
  inputTokens?: number;
  outputTokens?: number;
  cachedInputTokens?: number;
  estimatedCostUsd?: number;
  latencyMs?: number;
  requestId?: string;
  schemaVersion: string;
  promptVersion: string;
  confidence?: number;
  error?: {
    code: string;
    message: string;
  };
  createdAt: Date;
}
```

Never store the OpenAI API key in the database or expose it to the browser.

---

# 5. AI Invoice Extraction

Implement document analysis using the OpenAI API from the backend only.

Use the official OpenAI Node SDK and the current recommended API.

The extraction layer must be isolated behind an interface such as:

```ts
interface SubscriptionDocumentExtractor {
  extract(input: ExtractionInput): Promise<SubscriptionExtractionResult>;
}
```

This allows replacing OpenAI with another provider later.

## Extraction behavior

The model should receive:

* The uploaded image or PDF
* The document MIME type
* A strict description of the expected fields
* Instructions not to invent information
* Instructions to use `null` when information is absent
* Instructions to distinguish recurring charges from one-time charges
* Instructions to recognize discounts and their expiration
* Instructions to identify multiple phone lines when possible
* Instructions to return warnings when the document is unclear
* Instructions to return a confidence score for each important field

Use structured output with a strict JSON schema.

Create and version the schema.

Suggested extraction result:

```ts
{
  documentType:
    | "invoice"
    | "receipt"
    | "contract"
    | "plan_summary"
    | "unknown";
  category:
    | "mobile"
    | "internet"
    | "television"
    | "streaming"
    | "insurance"
    | "gym"
    | "software"
    | "electricity"
    | "other"
    | null;
  providerName: string | null;
  planName: string | null;
  billingFrequency: "monthly" | "annual" | "other" | null;
  currency: string | null;
  recurringPrice: number | null;
  numberOfLines: number | null;
  dataAllowanceGb: number | null;
  internetSpeedMbps: number | null;
  contractEndDate: string | null;
  discountEndDate: string | null;
  cancellationFee: number | null;
  activationFee: number | null;
  equipmentFeeMonthly: number | null;
  includedFeatures: string[];
  additionalFees: Array<{
    label: string;
    amount: number | null;
    frequency: "one_time" | "monthly" | "annual" | "unknown";
  }>;
  fieldConfidence: Record<string, number>;
  overallConfidence: number;
  warnings: string[];
  evidence: Array<{
    field: string;
    text: string;
    page?: number | null;
  }>;
}
```

Validate every AI result with Zod before saving anything.

If the response fails validation:

1. Log the failed validation safely.
2. Retry once with a correction prompt.
3. If it still fails, mark the document as `failed`.
4. Allow an admin or user to enter the details manually.

Do not silently accept invalid AI output.

## Confidence rules

Apply deterministic rules:

* If overall confidence is below a configurable threshold, mark as `needs_review`.
* If critical fields are missing, mark as `needs_review`.
* Critical fields for mobile:

  * provider
  * recurring price
  * billing frequency
* Never automatically confirm extracted data.
* The user must review and confirm it.

## Privacy

Before sending documents to the model:

* Minimize unnecessary metadata.
* Do not include user passwords, authentication tokens, or unrelated profile data.
* Document what data is sent to OpenAI.
* Avoid logging full document contents.
* Mask sensitive values in logs.
* Provide a configurable retention strategy.

---

# 6. Deal Comparison Engine

Build the deal comparison engine as a deterministic service.

Suggested interface:

```ts
interface DealMatcher {
  findMatches(
    subscription: Subscription,
    deals: Deal[],
  ): Promise<DealMatchResult[]>;
}
```

The matcher must not rely on an LLM for eligibility, pricing, or scoring.

## Matching stages

### Stage 1: Candidate filtering

Filter by:

* Active deal
* Correct category
* Valid date range
* Verification status
* Customer eligibility
* Number of lines
* Required minimum features
* Applicable geography when added later
* New-customer restrictions
* Other structured eligibility rules

### Stage 2: Cost calculation

Calculate:

* Current effective monthly cost
* Deal cost in month one
* Deal average monthly cost during year one
* Deal average monthly cost during year two
* Activation fees
* Installation fees
* Equipment costs
* Introductory pricing period
* Price after promotion
* Cancellation fee when relevant
* Total expected cost over:

  * 12 months
  * 24 months

### Stage 3: Compatibility

For mobile plans, compare:

* Number of lines
* Data allowance
* Relevant included features
* Contract limitations
* Known exclusions

Do not recommend a plan as equivalent when it materially reduces a major user benefit unless that reduction is clearly displayed.

### Stage 4: Ranking

Create a transparent score.

Example weighting:

```text
Savings score: 50%
Feature compatibility: 25%
Deal verification and freshness: 15%
Extraction confidence: 10%
```

Keep the scoring configuration centralized and easy to change.

The UI must be able to display the score breakdown.

## Match warnings

Generate deterministic warnings, such as:

* Introductory price expires after 12 months
* New customers only
* Lower data allowance
* Activation fee applies
* Existing cancellation fee was not included
* Deal has not been verified recently
* Current invoice extraction has low confidence

---

# 7. AI Match Explanation

After deterministic matches are calculated, optionally use OpenAI to create a short explanation in clear language.

The model may receive only structured data such as:

* Current plan details
* Proposed deal details
* Deterministic savings result
* Existing warnings
* Compatibility result

The model must not calculate prices independently.

It should explain the already-computed comparison.

Example:

```text
You currently pay ₪79.90 per month for two mobile lines.

This deal costs ₪49.90 per month during the first 12 months and includes a similar data allowance.

After including the activation fee, the estimated first-year saving is ₪330.

Important: the offer is available only to new customers, and the price may increase after the first year.
```

The application should still work when explanation generation is disabled.

---

# 8. Deal Ingestion

For the MVP, deals will primarily be entered manually through the admin interface.

Also create a foundation for AI-assisted deal extraction.

Implement an admin-only flow where an administrator may paste:

* Deal text
* Marketing copy
* HTML text
* Terms
* A screenshot or PDF

The AI extracts a draft Deal object using a strict schema.

The deal must not become active automatically.

Required workflow:

```text
Source content
  -> AI draft extraction
  -> schema validation
  -> admin review
  -> admin verification
  -> active deal
```

Store the source URL and last verification date.

Do not implement broad autonomous web scraping in this MVP.

Create an interface for future deal-source adapters.

---

# 9. API Design

Build a REST API with consistent responses and centralized error handling.

Suggested routes:

## Authentication

```text
POST   /api/auth/register
POST   /api/auth/login
POST   /api/auth/logout
GET    /api/auth/me
```

## Documents

```text
POST   /api/documents
GET    /api/documents
GET    /api/documents/:id
POST   /api/documents/:id/process
POST   /api/documents/:id/retry
DELETE /api/documents/:id
```

## Subscriptions

```text
GET    /api/subscriptions
GET    /api/subscriptions/:id
PATCH  /api/subscriptions/:id
POST   /api/subscriptions/:id/confirm
POST   /api/subscriptions/:id/matches/refresh
GET    /api/subscriptions/:id/matches
```

## Deals

```text
GET    /api/deals
GET    /api/deals/:id
```

## Admin deals

```text
POST   /api/admin/deals
PATCH  /api/admin/deals/:id
DELETE /api/admin/deals/:id
POST   /api/admin/deals/:id/verify
POST   /api/admin/deals/extract-draft
```

## Admin monitoring

```text
GET    /api/admin/ai-runs
GET    /api/admin/failed-extractions
GET    /api/admin/statistics
```

## System

```text
GET    /api/health
GET    /api/ready
```

Use pagination for collection endpoints.

Use a standard error shape:

```ts
{
  error: {
    code: string;
    message: string;
    details?: unknown;
    requestId: string;
  }
}
```

---

# 10. Authentication and Security

Use secure cookie-based authentication.

Recommended approach:

* Short-lived access token in an HTTP-only cookie
* Refresh-token rotation or a secure server-side session strategy
* `Secure` cookies in production
* `SameSite=Lax` or stricter when possible
* CSRF protection for state-changing operations
* Password hashing using Argon2id
* Rate limiting for authentication and upload routes
* Account-enumeration-safe login errors
* Input validation on all endpoints
* File MIME validation
* File signature validation, not only filename-extension validation
* Maximum file-size limit
* Randomized storage keys
* Path traversal protection
* Authorization checks on every user-owned resource
* Admin middleware for admin routes
* No stack traces returned in production
* Helmet security headers
* Explicit CORS allowlist
* Request IDs
* Audit logs for admin changes
* Dependency vulnerability checks in CI

Create an authorization helper that ensures a user may access only their own documents, subscriptions, and matches.

The application must never trust `userId` received from the frontend.

---

# 11. Background Processing

Document processing should not block the upload request.

Implement a simple job abstraction.

For the MVP, it may use:

* A MongoDB-backed job collection
* A lightweight in-process worker
* Or another local-development-friendly queue

Structure it so that a dedicated queue such as BullMQ can be introduced later.

Upload flow:

```text
Upload accepted
  -> document record created
  -> processing job created
  -> API returns immediately
  -> worker processes document
  -> frontend polls or receives status updates
```

Polling is sufficient for the MVP.

Do not require Redis unless it materially improves the implementation and is included in Docker Compose.

Ensure duplicate jobs are not processed concurrently.

Implement retry limits and failure states.

---

# 12. Frontend UX

The UI should support Hebrew and English from the beginning.

Use internationalization.

Default direction may be RTL for Hebrew.

Avoid hardcoding user-facing strings inside components.

## Main pages

### Landing page

Explain:

* Upload a subscription invoice
* Let the system identify the plan
* Compare relevant alternatives
* See estimated annual savings

### Authentication

* Register
* Login

### Dashboard

Display:

* Total known monthly subscription cost
* Estimated annual subscription cost
* Potential available savings
* Number of subscriptions
* Upload button
* Recent scans
* Processing statuses

### Upload page

* Drag-and-drop upload
* Accepted-file explanation
* Privacy notice
* Upload progress
* Processing state

### Review extraction page

Show extracted fields in an editable form.

Clearly highlight:

* Low-confidence fields
* Missing fields
* AI warnings
* Evidence snippets where available

Require user confirmation before generating final recommendations.

### Subscription details page

Show:

* Current plan
* Monthly and annual cost
* Source document
* Confirmation state
* Matching deals

### Deal comparison

Use comparison cards or a comparison table.

For each deal show:

* Provider
* Plan
* Monthly price
* First-year total cost
* Estimated annual savings
* Main benefits
* Main compromises
* Introductory-price warning
* Eligibility warning
* Verification date
* Affiliate action button placeholder

Do not show an affiliate button as functional unless an affiliate URL exists.

### Admin area

* Deal table
* Deal create/edit form
* Deal verification state
* Deal-expiration warnings
* AI processing table
* Failed-extraction table
* Basic statistics

## UX requirements

* Loading skeletons
* Empty states
* Error states
* Success feedback
* Accessible labels
* Keyboard accessibility
* Mobile-friendly layout
* Responsive desktop layout
* Confirmation dialog before deletion
* No sensitive document URL exposed publicly

---

# 13. Cost Tracking and Unit Economics

One of the MVP’s main goals is to evaluate whether document extraction is economically viable.

Track:

* Number of uploaded documents
* Number of successful extractions
* Number of failed extractions
* Number of manual corrections
* Average confidence
* Average OpenAI cost per document
* Average processing latency
* Number of matches generated
* Average estimated saving per matched user
* Number of affiliate clicks
* Conversion field placeholder for future tracking

Create an admin dashboard widget showing:

```text
Average AI cost per processed invoice
Median AI cost per processed invoice
Extraction success rate
Manual-review rate
Average estimated yearly user saving
Estimated value-to-processing-cost ratio
```

The ratio may initially be:

```text
average estimated yearly savings / average AI processing cost
```

Clearly label this as a technical metric, not business profitability.

Create a pricing configuration file for model costs.

Do not hardcode assumptions throughout the codebase.

When exact API cost metadata is unavailable, estimate the cost from token usage and the pricing configuration.

---

# 14. Seed Data

Add realistic development seed data.

Create:

* One admin user
* One regular user
* Several mobile plans from fictional providers
* At least 15 deal records
* Deals with:

  * Introductory prices
  * New-customer restrictions
  * Activation fees
  * Multiple lines
  * Different data allowances
  * Expiration dates
  * Verified and unverified states
* Several example subscriptions
* Example match results if useful

Use clearly fictional provider names to avoid presenting outdated real commercial information as current fact.

Example fictional providers:

* Alpha Mobile
* BlueCell
* Nova Telecom
* Orbit Mobile

Document development credentials in `.env.example` or seed documentation, never as production defaults.

---

# 15. Testing

Implement meaningful automated tests.

## Unit tests

Test:

* Monthly-price normalization
* Annual-price normalization
* Introductory-price calculations
* One-time fee calculations
* Twelve-month savings
* Twenty-four-month savings
* Eligibility-rule evaluation
* New-customer restrictions
* Number-of-lines compatibility
* Feature compatibility
* Deal ranking
* Confidence thresholds
* Zod AI-response validation

## Backend integration tests

Test:

* Registration
* Login
* Access control
* Upload validation
* Ownership protection
* Subscription confirmation
* Admin-only deal creation
* Match generation
* Document deletion
* AI extraction failure handling

Mock OpenAI in automated tests.

Never make real paid API requests during the test suite.

## Frontend tests

Test at least:

* Login form
* Upload form
* Extraction review form
* Low-confidence warning display
* Deal-comparison display
* Admin access guard

## End-to-end tests

Add a small Playwright suite if reasonable.

Cover the main happy path:

```text
Register
  -> upload sample invoice
  -> mocked extraction completes
  -> review extraction
  -> confirm subscription
  -> view matching deals
```

---

# 16. Observability

Add:

* Structured server logs
* Request ID per request
* Processing-job logs
* AI-run logs
* Error logging
* Health and readiness endpoints
* Basic metrics service abstraction

Never log:

* Passwords
* API keys
* Authentication cookies
* Full uploaded documents
* Raw invoices
* Full OpenAI prompts containing sensitive data

Create a redaction utility for logs.

---

# 17. Configuration

Create a complete `.env.example`.

Suggested variables:

```env
NODE_ENV=development

CLIENT_URL=http://localhost:5173
SERVER_URL=http://localhost:3000
PORT=3000

MONGODB_URI=mongodb://mongo:27017/subscription_savings

AUTH_SECRET=
REFRESH_TOKEN_SECRET=
COOKIE_DOMAIN=

OPENAI_API_KEY=
OPENAI_EXTRACTION_MODEL=
OPENAI_EXPLANATION_MODEL=
OPENAI_DEAL_EXTRACTION_MODEL=

MAX_UPLOAD_SIZE_MB=10
UPLOAD_STORAGE_PROVIDER=local
LOCAL_UPLOAD_DIRECTORY=./data/uploads

AI_EXTRACTION_CONFIDENCE_THRESHOLD=0.75
AI_PROCESSING_ENABLED=true
AI_EXPLANATIONS_ENABLED=true

DEAL_VERIFICATION_MAX_AGE_DAYS=14

ADMIN_SEED_EMAIL=admin@example.local
ADMIN_SEED_PASSWORD=
USER_SEED_EMAIL=user@example.local
USER_SEED_PASSWORD=
```

Validate configuration on startup.

Fail fast with a useful error if required values are missing.

Allow the application to run with mocked AI in local development.

---

# 18. Docker and Local Development

Provide:

* Dockerfile for client
* Dockerfile for server
* Docker Compose
* MongoDB service
* Persistent MongoDB volume
* Persistent local upload volume
* Development mode
* Production build mode where practical

The project should be runnable with a small number of commands.

Example target workflow:

```bash
cp .env.example .env
npm install
docker compose up -d mongo
npm run seed
npm run dev
```

Also provide a full-container flow:

```bash
docker compose up --build
```

Ensure the README contains exact setup instructions.

---

# 19. CI

Add a GitHub Actions workflow that runs:

* Install
* Type checking
* Linting
* Unit tests
* Backend integration tests
* Frontend tests
* Production builds

Do not require an OpenAI API key in CI.

Use mocked AI providers.

---

# 20. Documentation

Create the following documentation.

## README.md

Include:

* Product overview
* Architecture overview
* Technology stack
* Local setup
* Environment variables
* Running with mocked AI
* Running with real OpenAI
* Tests
* Docker
* Seed data
* Security considerations
* Known limitations

## docs/architecture.md

Include:

* System diagram
* Domain model
* Upload lifecycle
* AI extraction lifecycle
* Deal matching flow
* Security boundaries
* Storage abstraction
* Future integrations

Use Mermaid diagrams.

## docs/ai-extraction.md

Include:

* Prompt versioning
* JSON schema
* Validation behavior
* Retry behavior
* Confidence logic
* Cost tracking
* Privacy considerations
* How to add evaluation samples

## docs/deal-matching.md

Include:

* Candidate filtering
* Eligibility
* Cost formulas
* Ranking formula
* Warning generation
* Example comparisons

## docs/future-roadmap.md

Describe future additions without implementing them now:

* Gmail OAuth integration
* SMS integration
* S3-compatible storage
* Affiliate-network integrations
* Automated deal feeds
* Controlled website ingestion
* User notifications
* Subscription renewal alerts
* Price-change alerts
* Cancellation assistance
* Multi-country support
* Financial account integrations
* Native mobile application

---

# 21. Architecture Requirements

Apply these design principles:

* Clear separation between domain logic and infrastructure
* Thin controllers
* Service layer
* Repository layer or well-structured data-access layer
* Dependency injection where it improves testability
* AI-provider abstraction
* Storage-provider abstraction
* Job-runner abstraction
* Deterministic financial calculations
* Shared API types where useful
* Versioned AI schemas and prompts
* Centralized configuration
* Centralized error handling
* No business logic inside Vue components
* No OpenAI calls from the browser
* No direct MongoDB access from route files

Avoid unnecessary abstraction, but do not tightly couple critical external dependencies.

---

# 22. Important Product Rules

Enforce the following rules:

1. AI output is always treated as untrusted input.
2. Extracted data must be schema-validated.
3. Users must confirm extracted subscription details.
4. Deal eligibility must be deterministic.
5. Savings calculations must be deterministic.
6. AI may explain calculations but may not replace them.
7. Expired deals must never be recommended.
8. Unverified deals may be displayed only with a strong warning or excluded according to configuration.
9. A cheaper deal must not automatically be described as better.
10. Major feature reductions must be prominently displayed.
11. Affiliate links must be clearly marked.
12. Admin-created deals must have an audit trail.
13. Uploaded files must be private.
14. User documents must be isolated by ownership.
15. Deleting a document should delete or safely detach its dependent data.
16. The code must be testable without paid API calls.
17. The application must support a mock extraction provider.

---

# 23. Sample OpenAI Extraction Prompt

Create the actual prompt as a versioned backend file.

Use wording similar to:

```text
You analyze invoices and service-plan documents for recurring subscriptions.

Extract only information directly supported by the document.

Do not guess missing values.

Use null when a field is unavailable.

Separate recurring charges from one-time charges.

A total invoice amount is not necessarily the recurring subscription price.

Identify discounts, promotional periods, equipment fees, activation fees, cancellation fees, number of lines, included data, and contract dates when visible.

For every important field, provide a confidence score from 0 to 1.

Provide short evidence snippets from the document.

Return output strictly according to the provided schema.

The document may be in Hebrew or English.
```

Improve this prompt based on implementation needs, while preserving its conservative behavior.

---

# 24. Mock AI Provider

Build a mock AI provider for local development and tests.

The mock provider should:

* Return deterministic results
* Support different fixtures
* Simulate successful extraction
* Simulate low confidence
* Simulate invalid model output
* Simulate API timeout
* Simulate rate limiting
* Simulate extraction failure

Include at least three sample invoice fixtures or sanitized sample representations.

Do not include real personal information.

---

# 25. Sample Calculation

Implement and test this scenario:

Current subscription:

```json
{
  "category": "mobile",
  "recurringPrice": 79.9,
  "billingFrequency": "monthly",
  "numberOfLines": 1,
  "dataAllowanceGb": 300
}
```

Candidate deal:

```json
{
  "recurringPrice": 39.9,
  "introductoryPrice": 39.9,
  "introductoryPeriodMonths": 12,
  "regularPriceAfterIntro": 59.9,
  "activationFee": 19.9,
  "numberOfLinesMin": 1,
  "numberOfLinesMax": 1,
  "dataAllowanceGb": 500
}
```

Expected approximate calculations:

```text
Current 12-month cost:
79.90 × 12 = 958.80

Deal 12-month cost:
39.90 × 12 + 19.90 = 498.70

First-year saving:
958.80 - 498.70 = 460.10

Current 24-month cost:
79.90 × 24 = 1,917.60

Deal 24-month cost:
39.90 × 12 + 59.90 × 12 + 19.90 = 1,217.50

Two-year saving:
1,917.60 - 1,217.50 = 700.10
```

Use appropriate decimal handling so floating-point errors do not corrupt monetary values.

---

# 26. Implementation Process

Work autonomously and create the project rather than only describing it.

Follow this sequence:

1. Inspect the repository.
2. If it is empty, initialize the monorepo.
3. Create a short implementation plan in a project document.
4. Build the shared types and core domain logic first.
5. Build database models.
6. Build authentication and authorization.
7. Build document upload and storage.
8. Build the job-processing system.
9. Build the AI-provider abstraction and mock provider.
10. Build OpenAI extraction integration.
11. Build deterministic deal matching.
12. Build the REST API.
13. Build the frontend.
14. Build the admin interface.
15. Add tests.
16. Add seed data.
17. Add Docker.
18. Add CI.
19. Add documentation.
20. Run all checks.
21. Fix failures.
22. Review the code for security, correctness, and maintainability.

Do not stop after generating scaffolding.

Do not leave the core workflow as pseudocode.

Do not mark the task complete until the main flow is runnable.

---

# 27. Definition of Done

The project is complete when:

* A new developer can clone it and run it locally.
* A user can register and log in.
* A user can upload an invoice.
* The invoice is processed asynchronously.
* Mock AI works without an API key.
* Real OpenAI extraction works when configured.
* Extracted data is validated.
* The user can edit and confirm extracted data.
* The application finds and ranks matching deals.
* Savings calculations are correct and tested.
* The user can view warnings and explanations.
* An admin can create, edit, verify, and archive deals.
* AI usage and estimated cost are tracked.
* Uploaded documents are access-controlled.
* Tests pass.
* Type checking passes.
* Linting passes.
* Production builds pass.
* Docker Compose runs successfully.
* Documentation is complete.
* No secrets are committed.
* No real paid API calls run during automated tests.

---

# 28. Final Delivery Report

When implementation is complete, provide a concise final report containing:

1. What was built
2. The main architecture decisions
3. Exact commands to run the project
4. Required environment variables
5. How to run with mocked AI
6. How to run with the real OpenAI API
7. Test results
8. Known limitations
9. Recommended next steps
10. Any security or product decisions that still require human review

Also explicitly list anything you were unable to complete.

Begin by inspecting the repository and then implement the complete MVP.
