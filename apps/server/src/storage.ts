import { mkdir, readFile, unlink } from 'node:fs/promises'; import path from 'node:path'; import { randomUUID } from 'node:crypto';
import { config } from './config.js';
export interface FileStorage { put(buffer:Buffer):Promise<string>; read(key:string):Promise<Buffer>; delete(key:string):Promise<void>; }
export class LocalFileStorage implements FileStorage {
  private root=path.resolve(config.LOCAL_UPLOAD_DIRECTORY);
  async put(buffer:Buffer){await mkdir(this.root,{recursive:true});const key=randomUUID();await import('node:fs/promises').then(fs=>fs.writeFile(path.join(this.root,key),buffer,{flag:'wx'}));return key;}
  private resolve(key:string){if(!/^[0-9a-f-]{36}$/i.test(key)) throw new Error('Invalid storage key');const target=path.resolve(this.root,key);if(path.dirname(target)!==this.root)throw new Error('Invalid storage path');return target;}
  read(key:string){return readFile(this.resolve(key));} async delete(key:string){try{await unlink(this.resolve(key));}catch(e){if((e as NodeJS.ErrnoException).code!=='ENOENT')throw e;}}
}
export const storage=new LocalFileStorage();
