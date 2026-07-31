import { MongoMemoryServer } from 'mongodb-memory-server';
const server = await MongoMemoryServer.create({ instance: { port: Number(process.env.MONGO_DEV_PORT ?? 27017) } });
console.log(`Ephemeral development MongoDB: ${server.getUri()}`);
const stop = async () => { await server.stop(); process.exit(0); };
process.on('SIGINT', stop); process.on('SIGTERM', stop);
await new Promise(() => {});
