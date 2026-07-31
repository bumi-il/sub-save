import type { NextFunction, Request, Response } from 'express';
import jwt from 'jsonwebtoken'; import { randomBytes, timingSafeEqual } from 'node:crypto';
import { config } from './config.js';

export type AuthUser = { id:string; role:'user'|'admin'; email:string };
declare global { namespace Express { interface Request { auth?:AuthUser; requestId:string } } }
const cookieOptions = () => ({ httpOnly:true, secure:config.NODE_ENV==='production', sameSite:'lax' as const, maxAge:15*60*1000, domain:config.COOKIE_DOMAIN, path:'/' });
export function issueAuth(res:Response,user:AuthUser) { const token=jwt.sign(user,config.AUTH_SECRET,{expiresIn:'15m',issuer:'subsave'}); const csrf=randomBytes(24).toString('base64url'); res.cookie('access_token',token,cookieOptions()); res.cookie('csrf_token',csrf,{...cookieOptions(),httpOnly:false}); }
export function clearAuth(res:Response) { res.clearCookie('access_token',cookieOptions()); res.clearCookie('csrf_token',{...cookieOptions(),httpOnly:false}); }
export function authenticate(req:Request,res:Response,next:NextFunction) { try { const token=req.cookies?.access_token as string|undefined; if(!token) return res.status(401).json({error:{code:'UNAUTHENTICATED',message:'Authentication required',requestId:req.requestId}}); req.auth=jwt.verify(token,config.AUTH_SECRET,{issuer:'subsave'}) as AuthUser; next(); } catch { res.status(401).json({error:{code:'UNAUTHENTICATED',message:'Authentication required',requestId:req.requestId}}); } }
export function requireAdmin(req:Request,res:Response,next:NextFunction) { if(req.auth?.role!=='admin') return res.status(403).json({error:{code:'FORBIDDEN',message:'Administrator access required',requestId:req.requestId}}); next(); }
export function verifyCsrf(req:Request,res:Response,next:NextFunction) { if(['GET','HEAD','OPTIONS'].includes(req.method)) return next(); if(req.path.startsWith('/auth/login')||req.path.startsWith('/auth/register')) return next(); const cookie=String(req.cookies?.csrf_token??''); const header=String(req.header('x-csrf-token')??''); if(!cookie||!header||cookie.length!==header.length||!timingSafeEqual(Buffer.from(cookie),Buffer.from(header))) return res.status(403).json({error:{code:'CSRF_INVALID',message:'Invalid CSRF token',requestId:req.requestId}}); next(); }
