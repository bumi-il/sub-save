# Deterministic deal matching

## Candidate filtering

A candidate must be active, share the category, be within its validity range, not be expired, meet line bounds, pass every structured eligibility rule, and satisfy new-customer restrictions. Unverified deals can be included with a strong warning; the current public endpoint excludes expired records.

## Cost formulas

All amounts are integer agorot. For `N` months:

```text
intro months × intro monthly price
+ remaining months × regular monthly price
+ activation + installation
+ N × monthly equipment
```

Annual prices are normalized by dividing agorot by 12 with one controlled rounding point. Current cost is effective monthly price × horizon. Savings is current cost minus candidate cost and may be negative.

Example: ₪79.90 current versus ₪39.90 for 12 months, then ₪59.90, plus ₪19.90 activation gives ₪460.10 first-year and ₪700.10 two-year savings. This exact scenario is a test.

## Ranking and warnings

Eligible deals receive 50% savings, 25% feature compatibility, 15% verification/freshness, and 10% extraction confidence. The API stores each component. Deterministic warnings cover promotion expiry, new customers, activation, reduced data, cancellation-fee omission, stale/unverified deals, and low-confidence extraction. A cheaper offer is never silently called equivalent when a major benefit drops.
