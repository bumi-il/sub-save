import { z } from 'zod';

export const categories = ['mobile','internet','television','streaming','insurance','gym','software','electricity','other'] as const;
export const categorySchema = z.enum(categories);
export type Category = z.infer<typeof categorySchema>;

const nullableNumber = z.number().finite().nonnegative().nullable();
export const extractionSchemaV1 = z.object({
  documentType: z.enum(['invoice','receipt','contract','plan_summary','unknown']),
  category: categorySchema.nullable(),
  providerName: z.string().trim().min(1).nullable(),
  planName: z.string().trim().min(1).nullable(),
  billingFrequency: z.enum(['monthly','annual','other']).nullable(),
  currency: z.string().trim().min(3).max(3).nullable(),
  recurringPrice: nullableNumber,
  numberOfLines: z.number().int().positive().nullable(),
  dataAllowanceGb: nullableNumber,
  internetSpeedMbps: nullableNumber,
  contractEndDate: z.string().datetime({ offset: true }).nullable(),
  discountEndDate: z.string().datetime({ offset: true }).nullable(),
  cancellationFee: nullableNumber,
  activationFee: nullableNumber,
  equipmentFeeMonthly: nullableNumber,
  includedFeatures: z.array(z.string().trim().min(1)).max(50),
  additionalFees: z.array(z.object({
    label: z.string().trim().min(1),
    amount: nullableNumber,
    frequency: z.enum(['one_time','monthly','annual','unknown'])
  })).max(50),
  fieldConfidence: z.record(z.number().min(0).max(1)),
  overallConfidence: z.number().min(0).max(1),
  warnings: z.array(z.string().trim().min(1)).max(30),
  evidence: z.array(z.object({
    field: z.string().trim().min(1), text: z.string().trim().min(1).max(500), page: z.number().int().positive().nullable().optional()
  })).max(50)
}).strict();

export type SubscriptionExtraction = z.infer<typeof extractionSchemaV1>;

export const eligibilityRuleSchema = z.object({
  field: z.string().min(1),
  operator: z.enum(['equals','not_equals','greater_than','greater_than_or_equal','less_than','less_than_or_equal','includes','in']),
  value: z.unknown()
});

export const dealInputSchema = z.object({
  category: categorySchema,
  providerName: z.string().trim().min(1), planName: z.string().trim().min(1), description: z.string().max(2000).optional(),
  currency: z.string().length(3).default('ILS'), recurringPriceAgorot: z.number().int().nonnegative(), billingFrequency: z.enum(['monthly','annual']),
  numberOfLinesMin: z.number().int().positive().optional(), numberOfLinesMax: z.number().int().positive().optional(),
  dataAllowanceGb: z.number().nonnegative().optional(), internetSpeedMbps: z.number().nonnegative().optional(),
  introductoryPriceAgorot: z.number().int().nonnegative().optional(), introductoryPeriodMonths: z.number().int().positive().max(60).optional(),
  regularPriceAfterIntroAgorot: z.number().int().nonnegative().optional(), activationFeeAgorot: z.number().int().nonnegative().default(0),
  installationFeeAgorot: z.number().int().nonnegative().default(0), equipmentFeeMonthlyAgorot: z.number().int().nonnegative().default(0),
  newCustomersOnly: z.boolean().default(false), eligibilityRules: z.array(eligibilityRuleSchema).default([]),
  includedFeatures: z.array(z.string()).default([]), exclusions: z.array(z.string()).default([]),
  sourceUrl: z.string().url().optional(), affiliateUrl: z.string().url().optional(), affiliateNetwork: z.string().optional(), affiliateCampaignId: z.string().optional(),
  validFrom: z.coerce.date().optional(), validUntil: z.coerce.date().optional(), verificationStatus: z.enum(['verified','unverified','expired']).default('unverified'),
  active: z.boolean().default(false)
}).superRefine((deal, ctx) => {
  if ((deal.introductoryPriceAgorot === undefined) !== (deal.introductoryPeriodMonths === undefined)) ctx.addIssue({ code: 'custom', message: 'Introductory price and period must be supplied together' });
  if (deal.numberOfLinesMin && deal.numberOfLinesMax && deal.numberOfLinesMin > deal.numberOfLinesMax) ctx.addIssue({ code: 'custom', message: 'Minimum lines cannot exceed maximum lines' });
});

export type DealInput = z.infer<typeof dealInputSchema>;
