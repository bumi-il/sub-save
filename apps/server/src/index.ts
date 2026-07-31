import mongoose from 'mongoose'; import { config } from './config.js'; import { logger, safeError } from './logger.js'; import { createApp } from './app.js'; import { startWorker, stopWorker } from './worker.js';
let server:ReturnType<ReturnType<typeof createApp>['listen']>|undefined;
async function main(){await mongoose.connect(config.MONGODB_URI);server=createApp().listen(config.PORT,()=>logger.info({port:config.PORT},'API listening'));if(config.AI_PROCESSING_ENABLED)startWorker();}
async function shutdown(signal:string){logger.info({signal},'Graceful shutdown');stopWorker();server?.close();await mongoose.disconnect();process.exit(0);}
process.on('SIGTERM',()=>void shutdown('SIGTERM'));process.on('SIGINT',()=>void shutdown('SIGINT'));
main().catch(error=>{logger.fatal(safeError(error),'Startup failed');process.exit(1);});
