import { expect, type Page } from '@playwright/test';
import type { MeasurementRow, MeasurementWrite } from '../src/lib/measurements/types';
export const measurementsUrl = 'https://testapi.execute-api.eu-north-1.amazonaws.com/measurements';
const cm = (min:number) => ({min,max:min,estimated:false,interval:false});
export function sample(date:string, value:number): MeasurementRow {
  return {date,time:'14:35',depthM:'6.8',waterCm:cm(value+60),usableCm:cm(value),pumpCoverCm:cm(value-40),
    suctionCoverCm:cm(value),changeCm:cm(12),reasonCode:null};
}

export async function mockMeasurements(page:Page) {
  const mock = { rows:[sample('2032-12-21',72),sample('2032-12-16',60)], version:1,
    fail:false, reject:0, writes:0 };
  await page.route(measurementsUrl, async route=>{
    const request = route.request();
    const headers:Record<string,string> = {
      'access-control-allow-origin':'http://127.0.0.1:4173','access-control-allow-methods':'GET,PUT',
      'access-control-allow-headers':'authorization,content-type,if-match,if-none-match',
      'access-control-expose-headers':'etag','cache-control':'no-store'
    };
    if(request.method()==='OPTIONS') return route.fulfill({status:204,headers});
    expect(request.headers().authorization).toMatch(/^Bearer /);
    if(mock.fail) return route.fulfill({status:503,headers});
    if(mock.rows.length) headers.etag='"v'+mock.version+'"';
    if(request.method()==='GET') return route.fulfill({headers,json:{rows:mock.rows}});
    expect(request.method()).toBe('PUT');
    mock.writes++;
    const input:MeasurementWrite=request.postDataJSON();
    if(mock.rows.length) expect(request.headers()['if-match']).toBe(headers.etag);
    else expect(request.headers()['if-none-match']).toBe('*');
    if(mock.reject) return route.fulfill({status:mock.reject,headers,json:{field:'time',code:'INVALID_TIME'}});
    const old=mock.rows.find(r=>r.date===input.date);
    if(old && input.mode==='create') return route.fulfill({status:409,headers,json:{code:'DUPLICATE_DAY'}});
    expect(input.mode).toBe(old?'correct':'create');
    const row={...sample(input.date,Math.round(740-Number(input.depthM)*100)),time:input.time,depthM:input.depthM};
    mock.rows=[...mock.rows.filter(r=>r!==old),row].sort((a,b)=>b.date.localeCompare(a.date));
    mock.version++;
    return route.fulfill({status:204,headers});
  });
  return mock;
}
