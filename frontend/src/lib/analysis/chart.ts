import {day, extent, type Coverage, type Point, type Window} from './model';
import {dateLabel} from '../measurements/format';

export type Span={start:number;end:number};
export function extentOf(points:Point[],period?:Window):Span|undefined {
  let start=Infinity,end=-Infinity;
  for(const p of points) {
    if(p.value==null) continue;
    start=Math.min(start,p.at);
    end=Math.max(end,(p.next??(p.at+1))-1);
  }
  if(period) {
    start=Math.max(start,Date.parse(period.from));
    end=Math.min(end,Date.parse(period.to)+day-1);
  }
  return start<=end?{start,end}:undefined;
}
// Only metadata sets the shared axis. Arriving batches cannot move the points.
export function sharedSpan(own:Point[],edges:Coverage[],period:Window) {
  const limits=[...own];
  for(const edge of edges) {
    for(const kind of ['DAY','HOUR','MONTH'] as const){
      const bounds=edge[kind];
      if(!bounds)continue;
      const first=Date.parse(bounds.first.slice(0,10));
      const last=kind==='MONTH'?extent([edge],'history',period.to)[1]:bounds.last.slice(0,10);
      const next=Date.parse(last)+day;
      if(first<=Date.parse(period.to) && next>Date.parse(period.from))
        limits.push({at:first,next,value:0,label:'',detail:''});
    }
  }
  return extentOf(limits,period);
}
export function magnify(span:Span,at:number):Span {
  const size=(span.end-span.start)/2;
  const start=Math.max(span.start,Math.min(span.end-size,at-size/2));
  return {start,end:start+size};
}
export function position(p:Point,span:Span) {
  const left=Math.max(span.start,p.at);
  const right=Math.min(span.end,p.next==null?p.at:p.next-1);
  return (left+right)/2;
}
export function ratio(at:number,span:Span) {
  return span.start===span.end ? .5 : (at-span.start)/(span.end-span.start);
}

export function scale(points:Point[],unit:string) {
  let min=Infinity,max=-Infinity;
  for(const p of points)if(p.value!=null) {
    min=Math.min(min,p.value);
    max=Math.max(max,p.high??p.value);
  }
  if(!Number.isFinite(min))return;
  const target=(max-min)/4 || (unit==='cm'?1:.001);
  const base=10**Math.floor(Math.log10(target));
  const step=[1,2,2.5,5,10].find(v=>v*base>=target-1e-12)!*base;
  const bottom=Math.floor(min/step+1e-9);
  const top=Math.ceil(max/step-1e-9);
  const extra=Math.max(0,4-(top-bottom));
  const first=bottom-Math.floor(extra/2);
  const count=top-bottom+extra;
  const precision=Math.max(0,Math.ceil(-Math.log10(step)));
  const digits=precision+(Math.abs(step*10**precision-Math.round(step*10**precision))>1e-8?1:0);
  const format=new Intl.NumberFormat('de-AT',{useGrouping:false,minimumFractionDigits:digits,maximumFractionDigits:digits});
  return {
    low:first*step,high:(first+count)*step,
    ticks:Array.from({length:count+1},(_,i)=>({label:format.format((first+i)*step),fraction:i/count}))
  };
}
const stamp=(time:number)=>new Date(time).toISOString();
export function caption({start,end}:Span) {
  const dates=[start,end].map(t=>dateLabel(stamp(t).slice(0,10)));
  return dates[0]===dates[1]?dates[0]:dates.join(' – ');
}
export function ticks(span:Span,width:number) {
  const duration=span.end-span.start;
  const count=duration===0?1:Math.max(3,Math.min(5,Math.floor(width/85)+1));
  const short=duration<2*day && duration>0;
  const months=duration>150*day;
  const years=duration>5*365*day;
  const labels=Array.from({length:count},(_,i)=>{
    const fraction=count===1 ? .5 : i/(count-1);
    const date=stamp(span.start+duration*fraction);
    const label=short?(stamp(span.start).slice(0,10)!==stamp(span.end).slice(0,10)?date.slice(8,10)+'. '+date.slice(11,16):date.slice(11,16)):years?date.slice(0,4):months?date.slice(5,7)+'/'+date.slice(0,4):date.slice(8,10)+'.'+date.slice(5,7)+'.';
    return {fraction,label};
  });
  return labels;
}
