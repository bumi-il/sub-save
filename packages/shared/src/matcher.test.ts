import { describe, expect, it } from 'vitest';
import { dealCost, evaluateRule, matchDeals, monthlyPrice, toAgorot } from './matcher.js';
import type { DealForMatch, SubscriptionForMatch } from './matcher.js';

const subscription: SubscriptionForMatch = { category:'mobile', providerName:'Legacy Mobile', billingFrequency:'monthly', recurringPriceAgorot:7990, effectiveMonthlyPriceAgorot:7990, numberOfLines:1, dataAllowanceGb:300, includedFeatures:[], extractionConfidence:.9 };
const deal: DealForMatch = { id:'deal', category:'mobile', providerName:'Nova Telecom', planName:'Nova 500', currency:'ILS', recurringPriceAgorot:3990, billingFrequency:'monthly', introductoryPriceAgorot:3990, introductoryPeriodMonths:12, regularPriceAfterIntroAgorot:5990, activationFeeAgorot:1990, installationFeeAgorot:0, equipmentFeeMonthlyAgorot:0, numberOfLinesMin:1, numberOfLinesMax:1, dataAllowanceGb:500, newCustomersOnly:false, eligibilityRules:[], includedFeatures:[], exclusions:[], verificationStatus:'verified', active:true };

describe('money and matching', () => {
  it('normalizes money and annual prices', () => { expect(toAgorot(79.9)).toBe(7990); expect(monthlyPrice(12000,'annual')).toBe(1000); });
  it('calculates introductory costs without floating errors', () => { expect(dealCost(deal,12)).toBe(49870); expect(dealCost(deal,24)).toBe(121750); });
  it('calculates expected savings', () => { const m=matchDeals(subscription,[deal])[0]!; expect(m.estimatedSavingsYearOneAgorot).toBe(46010); expect(m.estimatedSavingsTwoYearsAgorot).toBe(70010); });
  it('evaluates structured rules', () => { expect(evaluateRule(subscription,{field:'numberOfLines',operator:'greater_than_or_equal',value:1})).toBe(true); });
  it('rejects an existing customer from new-customer deals', () => { expect(matchDeals({...subscription,providerName:'Nova Telecom'},[{...deal,newCustomersOnly:true}])).toHaveLength(0); });
  it('rejects incompatible line counts', () => { expect(matchDeals({...subscription,numberOfLines:3},[deal])).toHaveLength(0); });
});
