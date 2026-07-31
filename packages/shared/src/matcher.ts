import type { DealInput } from './schemas.js';

export type SubscriptionForMatch = {
  category: string; providerName: string; billingFrequency: 'monthly'|'annual'|'other';
  recurringPriceAgorot: number; effectiveMonthlyPriceAgorot: number; numberOfLines?: number;
  dataAllowanceGb?: number; internetSpeedMbps?: number; includedFeatures: string[];
  cancellationFeeAgorot?: number; extractionConfidence: number; isExistingCustomerOfDealProvider?: boolean;
};
export type DealForMatch = DealInput & { id: string; lastVerifiedAt?: Date };
export type MatchResult = {
  dealId: string; eligible: boolean; eligibilityReasons: string[]; rejectionReasons: string[];
  currentMonthlyCostAgorot: number; proposedAverageMonthlyCostYearOneAgorot: number; proposedAverageMonthlyCostYearTwoAgorot: number;
  estimatedSavingsMonthOneAgorot: number; estimatedSavingsYearOneAgorot: number; estimatedSavingsTwoYearsAgorot: number;
  switchingCostsAgorot: number; score: number; scoreBreakdown: { savings: number; featureCompatibility: number; confidence: number; dealFreshness: number };
  warnings: string[]; cost12MonthsAgorot: number; cost24MonthsAgorot: number;
};

export const toAgorot = (amount: number) => Math.round((amount + Number.EPSILON) * 100);
export const fromAgorot = (amount: number) => amount / 100;
export const monthlyPrice = (amountAgorot: number, frequency: 'monthly'|'annual'|'other') => frequency === 'annual' ? Math.round(amountAgorot / 12) : amountAgorot;

export function dealCost(deal: DealForMatch, months: number): number {
  const base = monthlyPrice(deal.recurringPriceAgorot, deal.billingFrequency);
  const introMonths = Math.min(months, deal.introductoryPeriodMonths ?? 0);
  const intro = deal.introductoryPriceAgorot === undefined ? base : monthlyPrice(deal.introductoryPriceAgorot, deal.billingFrequency);
  const regular = deal.regularPriceAfterIntroAgorot === undefined ? base : monthlyPrice(deal.regularPriceAfterIntroAgorot, deal.billingFrequency);
  return intro * introMonths + regular * (months - introMonths) + (deal.activationFeeAgorot ?? 0) + (deal.installationFeeAgorot ?? 0) + (deal.equipmentFeeMonthlyAgorot ?? 0) * months;
}

function valueAt(source: Record<string, unknown>, path: string): unknown { return path.split('.').reduce<unknown>((value, key) => value && typeof value === 'object' ? (value as Record<string, unknown>)[key] : undefined, source); }
export function evaluateRule(subscription: SubscriptionForMatch, rule: DealInput['eligibilityRules'][number]): boolean {
  const actual = valueAt(subscription as unknown as Record<string, unknown>, rule.field); const expected = rule.value;
  switch (rule.operator) {
    case 'equals': return actual === expected;
    case 'not_equals': return actual !== expected;
    case 'greater_than': return Number(actual) > Number(expected);
    case 'greater_than_or_equal': return Number(actual) >= Number(expected);
    case 'less_than': return Number(actual) < Number(expected);
    case 'less_than_or_equal': return Number(actual) <= Number(expected);
    case 'includes': return Array.isArray(actual) ? actual.includes(expected) : String(actual).includes(String(expected));
    case 'in': return Array.isArray(expected) && expected.includes(actual);
  }
}

export function matchDeals(subscription: SubscriptionForMatch, deals: DealForMatch[], now = new Date()): MatchResult[] {
  const currentMonthly = subscription.effectiveMonthlyPriceAgorot;
  return deals.map((deal): MatchResult => {
    const rejectionReasons: string[] = []; const eligibilityReasons: string[] = []; const warnings: string[] = [];
    if (!deal.active) rejectionReasons.push('Deal is inactive');
    if (deal.category !== subscription.category) rejectionReasons.push('Category does not match');
    if (deal.validFrom && deal.validFrom > now) rejectionReasons.push('Deal is not yet valid');
    if (deal.validUntil && deal.validUntil < now) rejectionReasons.push('Deal has expired');
    if (deal.verificationStatus === 'expired') rejectionReasons.push('Deal verification is expired');
    if (deal.verificationStatus !== 'verified') warnings.push('Deal has not been verified');
    if (deal.newCustomersOnly) { warnings.push('New customers only'); if (subscription.isExistingCustomerOfDealProvider || subscription.providerName.toLowerCase() === deal.providerName.toLowerCase()) rejectionReasons.push('Existing customer is not eligible'); }
    if (subscription.numberOfLines && deal.numberOfLinesMin && subscription.numberOfLines < deal.numberOfLinesMin) rejectionReasons.push('Too few lines');
    if (subscription.numberOfLines && deal.numberOfLinesMax && subscription.numberOfLines > deal.numberOfLinesMax) rejectionReasons.push('Too many lines');
    for (const rule of deal.eligibilityRules) if (!evaluateRule(subscription, rule)) rejectionReasons.push(`Eligibility rule failed: ${rule.field}`);
    if (deal.introductoryPeriodMonths) warnings.push(`Introductory price expires after ${deal.introductoryPeriodMonths} months`);
    if (deal.activationFeeAgorot) warnings.push('Activation fee applies');
    if (subscription.dataAllowanceGb && deal.dataAllowanceGb && deal.dataAllowanceGb < subscription.dataAllowanceGb) warnings.push('Lower data allowance');
    if (subscription.cancellationFeeAgorot) warnings.push('Current cancellation fee is not included');
    if (subscription.extractionConfidence < .75) warnings.push('Current invoice extraction has low confidence');
    const cost12 = dealCost(deal, 12); const cost24 = dealCost(deal, 24); const current12 = currentMonthly * 12; const current24 = currentMonthly * 24;
    const savings12 = current12 - cost12; const savings24 = current24 - cost24;
    const featureRatio = subscription.includedFeatures.length ? subscription.includedFeatures.filter(f => deal.includedFeatures.map(x => x.toLowerCase()).includes(f.toLowerCase())).length / subscription.includedFeatures.length : 1;
    const allowanceFactor = subscription.dataAllowanceGb && deal.dataAllowanceGb ? Math.min(1, deal.dataAllowanceGb / subscription.dataAllowanceGb) : 1;
    const featureCompatibility = Math.round(100 * Math.min(featureRatio, allowanceFactor));
    const savings = Math.max(0, Math.min(100, Math.round((savings12 / Math.max(current12, 1)) * 100)));
    const freshness = deal.verificationStatus === 'verified' ? (deal.lastVerifiedAt && now.getTime() - deal.lastVerifiedAt.getTime() > 14 * 86400000 ? 60 : 100) : 25;
    if (freshness === 60) warnings.push('Deal has not been verified recently');
    const confidence = Math.round(subscription.extractionConfidence * 100);
    const scoreBreakdown = { savings, featureCompatibility, confidence, dealFreshness: freshness };
    const score = Math.round((savings * .5 + featureCompatibility * .25 + freshness * .15 + confidence * .1) * 100) / 100;
    if (!rejectionReasons.length) eligibilityReasons.push('Category, validity, line count, and structured rules match');
    return { dealId: deal.id, eligible: !rejectionReasons.length, eligibilityReasons, rejectionReasons, currentMonthlyCostAgorot: currentMonthly,
      proposedAverageMonthlyCostYearOneAgorot: Math.round(cost12 / 12), proposedAverageMonthlyCostYearTwoAgorot: Math.round((cost24 - cost12) / 12),
      estimatedSavingsMonthOneAgorot: currentMonthly - (deal.introductoryPriceAgorot ?? deal.recurringPriceAgorot) - (deal.equipmentFeeMonthlyAgorot ?? 0),
      estimatedSavingsYearOneAgorot: savings12, estimatedSavingsTwoYearsAgorot: savings24,
      switchingCostsAgorot: (deal.activationFeeAgorot ?? 0) + (deal.installationFeeAgorot ?? 0), score, scoreBreakdown, warnings, cost12MonthsAgorot: cost12, cost24MonthsAgorot: cost24 };
  }).filter(m => m.eligible).sort((a,b) => b.score - a.score);
}
