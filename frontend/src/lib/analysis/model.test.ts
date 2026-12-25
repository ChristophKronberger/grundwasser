import {it,expect,vi,afterEach} from 'vitest';
import {bounds,windows,connected,monthly,publicPoints,manual,type Raw} from './model';
import {loader} from './load';
import type {MeasurementRow} from '../measurements/types';
vi.mock('aws-amplify/auth',()=>({fetchAuthSession:async()=>({tokens:{accessToken:'test'}})}));
afterEach(()=>{vi.unstubAllGlobals();vi.unstubAllEnvs();});
it('ordnet eigene Nullwerte, Schätzbereiche und fehlende Saugstellen zu',()=>{
  const base={date:'2020-02-29',time:'10:00',depthM:'1.2',reasonCode:'MISSING_SUCTION'} as MeasurementRow;
  const rows=manual([{...base,usableCm:{min:0,max:10,interval:true,estimated:true}},base],bounds([base.date],'year')!);
  expect(rows[0]).toMatchObject({value:0,high:10});
  expect(rows[1].value).toBeUndefined();
  expect(rows[1].detail).toContain('Saugstelle');
});
it('bestimmt Kalendertage und getrennte Monatsfenster',()=>{
  expect(bounds([],'all')).toBeUndefined();
  expect(bounds(['2020-02-29'],'year')?.from).toBe('2019-03-01');
  expect(bounds(['2020-03-01'],'30')?.from).toBe('2020-02-01');
  const w={from:'2010-01-01',to:'2020-01-31'};
  expect(windows([{id:'1',MONTH:{first:w.from,last:w.to}}],'history',w)).toEqual([
    {from:'2010-01',to:'2019-12'},{from:'2020-01',to:'2020-01'}]);
});
it('zeigt Wiener Sommerzeit und mittelt nur belegte MEZ-Stunden',()=>{
  const a:Raw={time:'2020-07-01T12:00',value:0,hours:1,resolution:'HOUR',quality:'OBSERVED'};
  const rows=[a,{...a,time:'2020-07-01T14:00',value:4}];
  const hours=publicPoints(rows,'30');
  expect(hours[0].label).toContain('13:00');
  expect(connected(hours[0],hours[1])).toBe(false);
  const mean=publicPoints(rows,'year')[0];
  expect(mean.value).toBe(2);
  expect(mean.detail).toContain('2/24');
  expect(publicPoints([...rows,{...a,resolution:'DAY',value:7}],'year')[0].value).toBe(7);
});
it('unterbricht bei expliziten und fehlenden Monaten',()=>{
  const points=monthly(['SOURCE','SOURCE','GAP','MISSING','SOURCE'].map((quality,i)=>({
    month:'2020-0'+(i+1),quality,value:quality==='SOURCE'?0:undefined})));
  expect(connected(points[0],points[1])).toBe(true);
  expect(connected(points[1],points[2])).toBe(false);
  expect(points[2].detail).not.toBe(points[3].detail);
});
it('verwendet Zugriffstoken und Abbruchsignal und wiederholt fehlgeschlagene Abfragen',async()=>{
  vi.stubEnv('PUBLIC_WELL_API_URL','https://testapi.execute-api.eu-north-1.amazonaws.com');
  const fetch=vi.fn().mockResolvedValueOnce({ok:false}).mockResolvedValue({ok:true,json:async()=>({stations:[]})});
  vi.stubGlobal('fetch',fetch);
  const ctl=new AbortController();
  const load=loader();
  const run=()=>load('series',[{id:'1',HOUR:{first:'2020-01-01',last:'2020-01-02'}}],'30',
    {from:'2020-01-01',to:'2020-01-02'},ctl.signal);
  expect((await run()).failed).toBe(true);
  expect((await run()).failed).toBe(false);
  const [url,opts]=fetch.mock.calls[0];
  expect(url).toMatch(/series\?from=2020-01-01&to=2020-01-02$/);
  expect(opts.headers.Authorization).toBe('Bearer test');
  expect(opts.signal).toBe(ctl.signal);
  ctl.abort();await run();expect(fetch).toHaveBeenCalledTimes(2);
});
it('lädt 600 Monatsmittel in fünf Fenstern und nutzt sie beim erneuten Aufruf wieder',async()=>{
  vi.stubEnv('PUBLIC_WELL_API_URL','https://testapi.execute-api.eu-north-1.amazonaws.com');
  const fetch=vi.fn(async (url:string)=>{
    const from=new URL(url).searchParams.get('from');
    const months=Array.from({length:120},(_,i)=>{
      const date=new Date(from+'-01');
      date.setUTCMonth(date.getUTCMonth()+i);
      return {month:date.toISOString().slice(0,7),value:i,quality:'SOURCE'};
    });
    return {ok:true,json:async()=>({stations:[{id:'000001',months}]})};
  });
  vi.stubGlobal('fetch',fetch);
  const load=loader();
  const run=()=>load('history',[{id:'000001',MONTH:{first:'1970-01-01',last:'2019-12-01'}}],
    'all',{from:'1970-01-01',to:'2019-12-31'},new AbortController().signal);
  const result=await run();
  expect(result.plots[0].points).toHaveLength(600);
  expect((await run()).plots[0].points.at(-1)?.label).toBe('12.2019');
  expect(fetch).toHaveBeenCalledTimes(5);
});
it('DG-09 bounds concurrency and reuses annual windows across filters',async()=>{
  vi.stubEnv('PUBLIC_WELL_API_URL','https://testapi.execute-api.eu-north-1.amazonaws.com');
  let active=0,peak=0;
  const fetch=vi.fn(async ()=>{
    peak=Math.max(peak,++active);
    await Promise.resolve();
    active--;
    return {ok:true,json:async()=>({stations:[]})};
  });
  vi.stubGlobal('fetch',fetch);
  const load=loader();
  const edges=[{id:'1',DAY:{first:'2020-01-01',last:'2020-12-31'}}];
  for(const range of ['year','all'] as const)
    await load('series',edges,range,{from:range==='year'?'2020-01-01':'1990-01-01',to:'2020-12-31'},new AbortController().signal);
  expect(peak).toBe(4);
  expect(fetch).toHaveBeenCalledTimes(12);
});
