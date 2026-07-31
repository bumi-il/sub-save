import { describe, expect, it } from 'vitest';
import { extractionSchemaV1 } from './schemas.js';
import { needsReview } from './confidence.js';

const valid = extractionSchemaV1.parse({ documentType:'invoice',category:'mobile',providerName:'Alpha',planName:null,billingFrequency:'monthly',currency:'ILS',recurringPrice:79.9,numberOfLines:1,dataAllowanceGb:300,internetSpeedMbps:null,contractEndDate:null,discountEndDate:null,cancellationFee:null,activationFee:null,equipmentFeeMonthly:null,includedFeatures:[],additionalFees:[],fieldConfidence:{providerName:.9},overallConfidence:.9,warnings:[],evidence:[] });
describe('AI validation and confidence', () => {
  it('validates a strict extraction', () => expect(extractionSchemaV1.safeParse(valid).success).toBe(true));
  it('rejects invented extra fields', () => expect(extractionSchemaV1.safeParse({...valid, surprise:true}).success).toBe(false));
  it('requires review at low confidence or missing critical fields', () => { expect(needsReview({...valid,overallConfidence:.5})).toBe(true); expect(needsReview(valid)).toBe(false); });
});
