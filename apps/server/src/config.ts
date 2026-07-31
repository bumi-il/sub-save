import { z } from 'zod';

const schema = z.object({
  NODE_ENV: z.enum(['development','test','production']).default('development'),
  PORT: z.coerce.number().int().positive().default(3000),
  CLIENT_URL: z.string().url().default('http://localhost:5173'),
  MONGODB_URI: z.string().min(1).default('mongodb://localhost:27017/subscription_savings'),
  AUTH_SECRET: z.string().min(32).default('development-only-secret-change-me-123456789'),
  COOKIE_DOMAIN: z.string().optional(),
  OPENAI_API_KEY: z.string().optional(), OPENAI_EXTRACTION_MODEL: z.string().default('gpt-5.6-luna'),
  MAX_UPLOAD_SIZE_MB: z.coerce.number().positive().max(25).default(10),
  LOCAL_UPLOAD_DIRECTORY: z.string().default('./data/uploads'),
  AI_EXTRACTION_CONFIDENCE_THRESHOLD: z.coerce.number().min(0).max(1).default(.75),
  AI_PROCESSING_ENABLED: z.string().default('true').transform(v => v === 'true'),
  AI_PROVIDER: z.enum(['mock','openai']).default('mock'),
  MOCK_AI_SCENARIO: z.enum(['success','low_confidence','invalid','timeout','rate_limit','failure']).default('success'),
  DEAL_VERIFICATION_MAX_AGE_DAYS: z.coerce.number().positive().default(14),
  DOCUMENT_RETENTION_DAYS: z.coerce.number().int().nonnegative().default(30)
});
const parsed = schema.safeParse(process.env);
if (!parsed.success) throw new Error(`Invalid configuration: ${parsed.error.issues.map(i => `${i.path.join('.')}: ${i.message}`).join(', ')}`);
if (parsed.data.NODE_ENV === 'production' && parsed.data.AUTH_SECRET.startsWith('development-')) throw new Error('AUTH_SECRET must be configured in production');
if (parsed.data.AI_PROVIDER === 'openai' && !parsed.data.OPENAI_API_KEY) throw new Error('OPENAI_API_KEY is required when AI_PROVIDER=openai');
export const config = parsed.data;
