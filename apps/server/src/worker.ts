import { processNextJob } from './services.js'; import { logger, safeError } from './logger.js';
let timer:NodeJS.Timeout|undefined;let running=false;
export function startWorker(){timer=setInterval(async()=>{if(running)return;running=true;try{while(await processNextJob()){} }catch(error){logger.error(safeError(error),'Worker polling failed');}finally{running=false;}},750);timer.unref();logger.info('Document worker started');}
export function stopWorker(){if(timer)clearInterval(timer);}
