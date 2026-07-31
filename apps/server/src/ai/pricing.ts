export const modelPricingUsdPerMillionTokens: Record<string,{input:number;cachedInput:number;output:number}> = {
  'gpt-5.6-luna': { input:.2, cachedInput:.02, output:1.2 },
  'gpt-4.1-mini': { input:.4, cachedInput:.1, output:1.6 },
  'gpt-4.1': { input:2, cachedInput:.5, output:8 }
};
export function estimateCost(model:string,input=0,output=0,cached=0){const p=modelPricingUsdPerMillionTokens[model]??{input:1,cachedInput:.25,output:4};return ((input-cached)*p.input+cached*p.cachedInput+output*p.output)/1_000_000;}
