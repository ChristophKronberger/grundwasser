import type { MeasurementRow } from '../measurements/types';
import type { Point } from './model';

export function median(values:number[]) {
  const sorted=[...values].sort((a,b)=>a-b);
  return (sorted[Math.floor((sorted.length-1)/2)]+sorted[Math.floor(sorted.length/2)])/2;
}

export function estimate(rows:MeasurementRow[], daily:Point[], since:string) {
  const actual=new Map<number,number>();
  for(const {date,usableCm:m} of rows) {
    if(date>=since && m && !m.interval && !m.estimated && m.min>0)
      actual.set(Date.parse(date),m.min);
  }
  const days=daily.filter(p=>p.at>=Date.parse(since) && p.complete && Number.isFinite(p.value));
  const offsets=days.flatMap(p=>actual.has(p.at)?[actual.get(p.at)!-100*p.value!]:[]);
  if(offsets.length<5)return;
  const offset=median(offsets);
  const errors:number[]=[];
  const points=days.map(p=>{
    const value=Math.max(0,Math.round(p.value!*100+offset));
    const measured=actual.get(p.at);
    let detail='≈ '+value+' cm · '+p.detail+' · Schätzung';
    if(measured!=null){
      const difference=measured-value;
      errors.push(Math.abs(difference));
      detail+=' · Gemessen '+measured+' cm ('+(difference>0?'+':'')+difference+' cm)';
    }
    return {...p,value,actual:measured,detail};
  });
  return {points,latest:points.at(-1)!,count:offsets.length,typical:median(errors),worst:Math.max(...errors)};
}

import type { Phase, Measure as Dimension } from '../well-profile';
import type { Measure } from '../measurements/types';

export function estimatedSummary(model:NonNullable<ReturnType<typeof estimate>>,phase?:Phase,rows:MeasurementRow[]=[]){
  const {latest,points}=model;
  const previous=points.at(-2);
  const cm=(min:number,max=min):Measure=>({min,max,estimated:true,interval:min!==max});
  const reference=rows.find(r=>r.currentPhase && r.usableCm && !r.usableCm.estimated && r.usableCm.min>0);
  function cover(dimension?:Dimension,base?:Measure):Measure {
    if(!phase && base && reference?.usableCm && latest.value>0){
      const shift=latest.value-reference.usableCm.min;
      return cm(base.min+shift,base.max+shift);
    }
    const intake=phase?.ansaugkante;
    if(!dimension || !intake || !('wert' in intake) || latest.value===0)return null;
    const relative=(depth:number)=>Math.round((depth-intake.wert)*100)+latest.value;
    return 'wert' in dimension?cm(relative(dimension.wert)):cm(relative(dimension.min),relative(dimension.max));
  }
  return {
    date:new Date(latest.at).toISOString().slice(0,10),time:'Tageswert',reasonCode:null,
    usableCm:cm(latest.value),waterCm:cover(phase?.tiefe,reference?.waterCm),pumpCoverCm:cover(phase?.pumpenoberkante,reference?.pumpCoverCm),
    changeCm:previous?cm(latest.value-previous.value):null
  };
}
