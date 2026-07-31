import type { SubscriptionExtraction } from './schemas.js';

export function needsReview(extraction: SubscriptionExtraction, threshold = .75): boolean {
  const criticalMissing = !extraction.providerName || extraction.recurringPrice === null || !extraction.billingFrequency;
  return criticalMissing || extraction.overallConfidence < threshold;
}
