import { viennaNow } from '../measurements/dates';
import { dateLabel, formatCm, explanation } from '../measurements/format';
import type { MeasurementRow } from '../measurements/types';

export type Range = '30'|'year'|'all';
export type Window = {from:string;to:string};
type Edge = {first:string;last:string};
export type Coverage = {id:string; DAY?:Edge; HOUR?:Edge; MONTH?:Edge};
export type Raw = {time:string; resolution:'HOUR'|'DAY'; value?:number; hours:number; quality:string};
export type Month = {month:string;value?:number;quality:string;status?:string};
export type Point = {at:number; complete?:boolean; actual?:number; estimated?:boolean; next?:number; value?:number; high?:number; label:string; detail:string};
export type Plot = {comparison?:boolean;title:string;unit:string;points:Point[]};
export const day = 86400000;
const iso = (d:Date) => d.toISOString().slice(0,10);
const shift = (date:string,n:number) => iso(new Date(Date.parse(date)+n*day));
function monthEnd(date:string) {
  const d = new Date(date.slice(0,7)+'-01');
  d.setUTCMonth(d.getUTCMonth()+1,0);
  return iso(d);
}
export function extent(edges:Coverage[],source:'history'|'series',today=viennaNow(new Date()).date) {
  const dates:string[]=[];
  for(const row of edges) {
    if(source==='history' && row.MONTH) {
      const end=monthEnd(row.MONTH.last);
      dates.push(row.MONTH.first.slice(0,10),end>today?today:end);
    }
    if(source==='series') for(const edge of [row.DAY,row.HOUR])
      if(edge) dates.push(edge.first.slice(0,10),edge.last.slice(0,10));
  }
  return dates;
}
export function bounds(dates:string[],range:Range):Window|undefined {
  if(!dates.length)return;
  const ordered=[...dates].sort();
  const to=ordered.at(-1)!;
  let from=ordered[0];
  if(range==='30') from=shift(to,-29);
  if(range==='year'){
    const d=new Date(to);
    const month=d.getUTCMonth();
    d.setUTCFullYear(d.getUTCFullYear()-1);
    if(d.getUTCMonth()!==month)d.setUTCDate(0);
    from=shift(iso(d),1);
  }
  return {from,to};
}
export function windows(edges:Coverage[],source:'history'|'series',range:Window) {
  const periods=edges.map(e=>bounds(extent([e],source),'all')).filter(w=>!!w);
  const result:Window[]=[];
  if(!periods.length)return result;
  if(source==='series'){
    // Anchor at the newest day so overlapping ranges reuse the same requests.
    const first=periods.map(p=>p.from).sort()[0];
    const last=periods.map(p=>p.to).sort().at(-1)!;
    let to=last<range.to?last:range.to;
    while(to>=range.from && to>=first){
      const start=shift(to,-30);
      const from=[start,first,range.from].sort().at(-1)!;
      if(periods.some(p=>p.from<=to && p.to>=from))result.unshift({from,to});
      to=shift(from,-1);
    }
    return result;
  }
  let cursor=range.from.slice(0,7)+'-01';
  while(cursor<=range.to) {
    const next=new Date(cursor);
    next.setUTCMonth(next.getUTCMonth()+120);
    const end=iso(new Date(next.getTime()-day));
    const to=end<range.to?end:range.to;
    if(periods.some(p=>p.from<=to && p.to>=cursor))
      result.push({from:cursor.slice(0,7),to:to.slice(0,7)});
    cursor=iso(next);
  }
  return result;
}
export function manual(rows:MeasurementRow[],w:Window):Point[] {
  return rows.filter(r=>r.date>=w.from && r.date<=w.to).sort((a,b)=>a.date.localeCompare(b.date)).map(r=>({
    at:Date.parse(r.date+'T'+r.time+'Z'),value:r.usableCm?.min,estimated:r.usableCm?.estimated,high:r.usableCm?.interval?r.usableCm.max:undefined,
    label:dateLabel(r.date)+' · '+r.time,
    detail:formatCm(r.usableCm)+' · Abstich '+r.depthM.replace('.',',')+' m '+explanation(r.reasonCode)
  }));
}
const metres = new Intl.NumberFormat('de-AT',{maximumFractionDigits:3});
export function monthly(rows:Month[]):Point[] {
  return rows.map(r=>{
    const at=Date.parse(r.month+'-01');
    return {at,next:Date.parse(monthEnd(r.month))+day,value:r.value,
      label:r.month.split('-').reverse().join('.'),
      detail:r.value==null ? (r.quality==='GAP'?'Gemeldete Lücke':'Keine Daten') :
        metres.format(r.value)+' m ü.A. · Monatsmittel '+(r.status??'')};
  });
}
export function publicPoints(rows:Raw[],range:Range):Point[] {
  const groups=new Map<string,Raw[]>();
  for(const row of rows) {
    const key=row.time.slice(0,10);
    const list=groups.get(key)??[];
    list.push(row);
    groups.set(key,list);
  }
  const points:Point[]=[];
  for(const [date,group] of groups) {
    const daily=group.find(r=>r.resolution==='DAY');
    if(range==='30' && !daily) {
      for(const row of group) {
        const local=viennaNow(new Date(row.time+'+01:00'));
        const at=Date.parse(row.time+'Z'); // uniform MEZ calendar axis
        points.push({at,next:at+day/24,value:row.value,label:dateLabel(local.date)+' · '+local.time+' Wien',
          detail:row.value==null?'Datenlücke':metres.format(row.value)+' m · Stundenmittel'});
      }
    } else {
      const valid=group.flatMap(r=>r.value==null?[]:[r.value]);
      const hours=daily?daily.hours:valid.length;
      const value=daily?daily.value:hours?valid.reduce((a,b)=>a+b,0)/hours:undefined;
      const at=Date.parse(date);
      points.push({at,next:at+day,value,complete:daily?.quality==="SOURCE" || hours===24,label:dateLabel(date),
        detail:value==null?'Datenlücke':daily?.quality==='SOURCE'?metres.format(value)+' m · Tageswert Hydro OÖ':metres.format(value)+' m · Tagesmittel MEZ'+(hours<24?' · unvollständig ('+hours+'/24 h)':'')});
    }
  }
  return points.sort((a,b)=>a.at-b.at);
}
export function connected(a:Point,b:Point) {
  if(a.value==null || b.value==null || a.next!==b.at || b.next==null)return false;
  const hourly=(p:Point,next:number)=>next-p.at===day/24;
  return hourly(a,a.next)===hourly(b,b.next);
}
