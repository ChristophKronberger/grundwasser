import {test,expect} from '@playwright/test';
import {mockAuth,login} from './auth';
import {mockMeasurements,sample} from './measurements';
import {stationsUrl} from './stations';

test('WS-02–04 dated estimate and paired chart on mobile',async({page})=>{
  await page.setViewportSize({width:360,height:800});
  await mockAuth(page);
  const own=await mockMeasurements(page);
  const dates=[1,2,3,4,5,6].map(i=>'2022-01-0'+i);
  own.rows=dates.slice(0,5).map((d,i)=>sample(d,50+i)).reverse();
  await page.route('**/well',route=>route.fulfill({headers:{etag:'"v1"','access-control-expose-headers':'etag'},
    json:{aktuellGueltigAb:dates[0],zustaende:[{gueltigAb:dates[0],tiefe:{wert:10},pumpenoberkante:{wert:9},ansaugkante:{wert:9.5}}]}}));
  let release!:()=>void;
  const delay=new Promise<void>(resolve=>{release=resolve;});
  let fail=false;
  await page.route(stationsUrl+'/**',async route=>{
    await delay;
    const url=new URL(route.request().url());
    const station={id:'000001',DAY:{first:dates[0],last:dates[5]},points:dates.map((time,i)=>({
      time,quality:'SOURCE',resolution:'DAY',hours:0,value:100+i/100
    })).filter(p=>p.time>=url.searchParams.get('from')! && p.time<=url.searchParams.get('to')!)};
    return route.fulfill({status:fail?503:200,json:{stations:[station]}});
  });
  await page.goto('/');await login(page);
  const placeholder=page.locator('.cards .loading').last();
  await expect(page.getByText('Letzte manuelle Messung')).toBeVisible();
  await expect(placeholder).toBeVisible();
  const box=await placeholder.boundingBox();
  release();
  await expect(page.getByLabel('Geschätzte Wassersäule')).toContainText('≈ 55 cm');
  expect((await page.locator('.forecast').boundingBox())!.height).toBeCloseTo(box!.height,0);
  await expect(page.locator('.cards > .card')).toHaveText([/Letzte manuelle Messung/,/Brunnenquerschnitt/,/Geschätzter Pegel/]);
  await expect(page.locator('.forecast .metrics')).toContainText('≈ 105 cm');
  await expect(page.locator('.forecast .metrics')).toContainText('≈ 5 cm');
  await page.getByText('Mit 5 Messungen vergleichen').click();
  const chart=page.getByRole('region',{name:'Pegelvergleich'});
  await expect(chart.locator('[data-series=Lichtlot] circle')).toHaveCount(5);
  await expect(chart.locator('.canvas svg path')).toHaveCount(2);
  await chart.getByRole('button',{name:/Schätzung/}).click();
  await chart.getByLabel('Vorherige Messung').click();
  await expect(chart).toContainText('Gemessen 54 cm');
  expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
  fail=true;
  await page.goto('/');
  await expect(page.getByText('Schätzung derzeit nicht verfügbar.')).toBeVisible();
  await expect(page.getByText('Letzte manuelle Messung')).toBeVisible();
});

test('PUB-01 public estimate uses published readings without accessing profile',async({page})=>{
  await mockAuth(page,false);
  const api=stationsUrl.replace('/stations','');
  const dates=[1,2,3,4,5,6].map(d=>'2023-02-0'+d);
  const rows=dates.map((d,i)=>({...sample(d,30+i),currentPhase:true})).reverse();
  const id='000002';
  const unexpected:string[]=[];
  await page.route(api+'/**',async route=>{
    const path=new URL(route.request().url()).pathname;
    if(path==='/public/measurements')return route.fulfill({json:{rows}});
    if(path==='/public/stations/coverage')return route.fulfill({json:{stations:[{id,DAY:{first:dates[0],last:dates[5]}}]}});
    if(path==='/public/stations/series')return route.fulfill({json:{stations:[{id,points:dates.map((time,i)=>({
      time,quality:'SOURCE',resolution:'DAY',hours:0,value:100+i/100
    }))}]}});
    unexpected.push(path);
    await route.fulfill({status:403});
  });
  await page.goto('/');
  await expect(page.locator('.forecast')).toContainText('≈ 35 cm');
  await expect(page.locator('.forecast')).toContainText('≈ 95 cm');
  await page.getByText('Mit 6 Messungen vergleichen').click();
  await expect(page.locator('[data-series="Schätzung"] path')).toBeVisible();
  expect(unexpected).toEqual([]);
});
