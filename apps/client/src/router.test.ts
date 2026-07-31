import { describe,expect,it } from 'vitest';
describe('admin guard policy',()=>{it('requires the admin role',()=>{const canEnter=(role:string)=>role==='admin';expect(canEnter('user')).toBe(false);expect(canEnter('admin')).toBe(true);});});
