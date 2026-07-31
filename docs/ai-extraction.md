# AI extraction

The server uses `SubscriptionDocumentExtractor`; `MockExtractor` is the default and `OpenAIExtractor` is selected only with `AI_PROVIDER=openai`. The conservative prompt is `subscription-extraction-v1`, the schema is version `1`, and both identifiers are saved with every run.

The model is instructed to return only document-supported values, use `null`, distinguish recurring and one-time charges, redact sensitive identifiers from evidence, and return confidence/evidence. Structured output is still untrusted: Zod validates it after receipt. Invalid output triggers one corrective request; a second validation failure becomes an explicit failed job. Transport failures use the bounded job retry policy.

Every successful extraction goes to review. Confidence below `AI_EXTRACTION_CONFIDENCE_THRESHOLD` and missing provider, recurring price, or frequency are explicitly low-confidence conditions. Nothing is automatically confirmed.

Only document bytes, MIME type, safe filename, prompt, and schema are sent to OpenAI. Logs never contain bytes, raw prompts, invoices, cookies, or credentials. Local files are private and referenced by randomized keys. `DOCUMENT_RETENTION_DAYS` documents the intended policy; scheduled enforcement is a deployment responsibility in this MVP.

Token counts and latency come from provider metadata. `src/ai/pricing.ts` centralizes per-model estimates; update it whenever provider pricing changes. Evaluation samples belong in `apps/server/fixtures/`; keep them synthetic or irreversibly sanitized and cover normal, low-confidence, multilingual, malformed, timeout, and rate-limit cases.
