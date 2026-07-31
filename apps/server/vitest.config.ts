import { defineConfig } from 'vitest/config'; import path from 'node:path';
export default defineConfig({resolve:{alias:{'@subsave/shared':path.resolve(__dirname,'../../packages/shared/src/index.ts')}},test:{environment:'node',fileParallelism:false,testTimeout:30_000,hookTimeout:60_000}});
