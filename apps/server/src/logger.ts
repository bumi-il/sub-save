import pino from 'pino';
export const logger = pino({ level: process.env.LOG_LEVEL ?? 'info', redact: { paths: ['req.headers.authorization','req.headers.cookie','password','passwordHash','apiKey','documentData','prompt'], censor: '[REDACTED]' } });
export function safeError(error: unknown) { return error instanceof Error ? { name:error.name, message:error.message } : { message:'Unknown error' }; }
