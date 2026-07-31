import axios from 'axios';
function cookie(name:string){return document.cookie.split('; ').find(v=>v.startsWith(`${name}=`))?.split('=').slice(1).join('=');}
export const api=axios.create({baseURL:'/api',withCredentials:true,timeout:20_000});
api.interceptors.request.use(request=>{if(request.method&&!['get','head','options'].includes(request.method))request.headers['X-CSRF-Token']=decodeURIComponent(cookie('csrf_token')??'');return request;});
export function messageOf(error:unknown){return axios.isAxiosError(error)?String(error.response?.data?.error?.message??error.message):error instanceof Error?error.message:'Unexpected error';}
