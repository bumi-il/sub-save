# MVP implementation plan

1. Establish npm workspaces for the shared domain, API, and Vue client.
2. Implement integer-agorot money math, eligibility rules, cost projections, and transparent ranking in the dependency-free shared package.
3. Add Mongo models and thin REST controllers over authentication, private upload storage, document jobs, subscriptions, matches, deals, and monitoring.
4. Isolate document extraction behind mock and OpenAI adapters. Validate every result, retry invalid output once, and record usage.
5. Build an RTL/LTR Vue/Vuetify client covering the user journey and basic administration.
6. Verify the risk-bearing domain and API behavior with automated tests; provide seeded demo data, Docker, CI, and operational documentation.

The MVP deliberately uses a Mongo-backed job collection with an in-process poller. This keeps local operation simple while preserving a replaceable queue boundary.
