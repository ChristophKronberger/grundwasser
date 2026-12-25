import {test,expect,type Page} from '@playwright/test';
import {mockAuth,login} from './auth';
import {stationsUrl} from './stations';
import {mockMeasurements} from './measurements';

async function setup(page:Page) {
  await mockAuth(page);
  const own=await mockMeasurements(page);
  const mock={fail:false,empty:false,noCsv:false,calls:0,delay:Promise.resolve()};
  const edge={first:'2032-12-01T00:00',last:'2032-12-21T00:00'};
  await page.route(stationsUrl+'/**',async route=>{
    const req=route.request();
    if(req.method()==='OPTIONS')return route.fulfill({status:204});
    expect(req.headers().authorization).toMatch(/^Bearer /);
    const url=new URL(req.url());
    const station={id:'000001'};
    if(url.pathname.endsWith('coverage'))
      return route.fulfill({json:{stations:mock.empty?[]:[{...station,HOUR:edge,MONTH:mock.noCsv?undefined:{first:'2032-09-01',last:'2032-10-01'}}]}});
    if(url.pathname.endsWith('history'))return route.fulfill({json:{stations:[{...station,months:[
      {month:'2032-09',quality:'SOURCE',value:102},{month:'2032-10',quality:'SOURCE',value:103}]}]}});
    mock.calls++;
    await mock.delay;
    const points=[1,2,4].map(d=>({resolution:'HOUR',time:'2032-12-0'+d+'T12:00',value:d,hours:1,quality:'OBSERVED'}))
      .filter(p=>p.time.slice(0,10)>=url.searchParams.get('from')! && p.time.slice(0,10)<=url.searchParams.get('to')!);
    return route.fulfill({status:mock.fail?503:200,json:{stations:[{...station,points}]}});
  });
  return {mock,own};
}
async function open(page:Page){await page.goto('/analyse/');await login(page);}
test.use({hasTouch:true});
for(const width of [360,1280])test('AN-01–06 Vergleich '+width,async({page})=>{
  await page.setViewportSize({width,height:800});
  await setup(page);await open(page);
  const series=page.getByRole('region',{name:'Pegelvergleich'});
  await expect(series).toContainText('unvollständig');
  await expect(series.locator('[data-series^=OÖ] path')).toHaveAttribute('d',/^M[^M]*L[^M]*$/);
  await series.getByRole('button',{name:/eHYD/}).click();
  await expect(page.getByText('103 m ü.A.',{exact:false})).toBeVisible();
  const well=page.getByRole('region',{name:'Pegelvergleich'});
  await well.getByRole('button',{name:/Lichtlot/}).click();
  await well.locator('.canvas').tap({position:{x:70,y:50}});
  await expect(well).toContainText('60 cm');
  await well.getByLabel('Nächste Messung').focus();
  await page.keyboard.press('Enter');
  await expect(well).toContainText('72 cm');
  expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
  await page.screenshot({path:'test-results/analysis-'+width+'.png',fullPage:true});
  await page.getByRole('radio',{name:'30 Tage'}).tap();
  await expect(series).toContainText('Stundenmittel');
  await expect(page.getByText('103 m ü.A.',{exact:false})).toHaveCount(0);
});
test('AN-07 ohne Daten kein Beispieldatum',async({page})=>{
  const {mock,own}=await setup(page);mock.empty=true;own.rows=[];
  await open(page);
  await expect(page.getByText('Keine manuellen Messungen im Zeitraum.')).toBeVisible();
  await expect(page.getByText(/Keine Werte im Zeitraum/)).toHaveCount(2);
  await expect(page.locator('.chart')).toHaveCount(0);
  await expect(page.locator('main')).not.toContainText('2032');
});
test('AN-07 Teilfehler und Wiederholung',async({page})=>{
  const {mock}=await setup(page);mock.fail=true;await open(page);
  await expect(page.getByRole('alert')).toContainText('OÖ');
  await page.getByRole('button',{name:/Lichtlot/}).click();
  await expect(page.getByText(/72 cm/)).toBeVisible();
  mock.fail=false;
  await page.getByText('Erneut laden').click();
  await expect(page.getByRole('region',{name:'Pegelvergleich'})).toBeVisible();
});
test('AN-08 verspätete Antwort nach Abmeldung',async({page})=>{
  const {mock}=await setup(page);
  let release!:()=>void;
  mock.delay=new Promise(resolve=>{release=resolve;});
  await open(page);await expect.poll(()=>mock.calls).toBeGreaterThan(0);
  await page.getByRole('link',{name:'Einstellungen'}).click();
  await page.getByText('Abmelden').click();release();
  await page.goBack();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await expect(page.locator('.chart')).toHaveCount(0);
});
test('AN-08 Zeitraumwechsel verwirft laufende Anfrage auch ohne CSV',async({page})=>{
  const {mock}=await setup(page);
  mock.noCsv=true;
  let release!:()=>void;
  mock.delay=new Promise(resolve=>{release=resolve;});
  await open(page);
  await expect.poll(()=>mock.calls).toBeGreaterThan(0);
  mock.delay=Promise.resolve();
  await page.getByRole('radio',{name:'30 Tage'}).click();
  const series=page.getByRole('region',{name:'Pegelvergleich'});
  await expect(series).toContainText('Stundenmittel');
  release();
  await expect(page.getByText('eHYD · Monatsmittel · Keine Werte im Zeitraum.')).toBeVisible();
  await expect(series).not.toContainText('Tagesmittel');
});
test('DG-08 delayed data keeps the axis fixed and allows focus on measurements',async({page})=>{
  const {mock}=await setup(page);
  let release!:()=>void;
  mock.delay=new Promise(resolve=>{release=resolve;});
  await open(page);
  const own=page.getByRole('region',{name:'Pegelvergleich'});
  await expect.poll(()=>mock.calls).toBeGreaterThan(0);
  const loading=page.locator('.loading.graph');
  await expect(loading).toBeVisible();
  const box=await loading.boundingBox();
  release();
  await expect(own).toBeVisible();
  expect((await own.boundingBox())!.height).toBeCloseTo(box!.height,0);
  await expect(own.locator('.canvas svg')).toHaveCount(1);
  await expect(own.locator('[data-series]')).toHaveCount(3);
  const first=own.locator('[data-series=Lichtlot] circle').first();
  const x=await first.getAttribute('cx');
  await own.getByRole('button',{name:/Lichtlot/}).click();
  expect(await first.getAttribute('cx')).toBe(x);
  await page.getByRole('radio',{name:'Gesamt'}).click();
  await page.getByRole('button',{name:'Auf Messzeitraum zoomen'}).click();
  await expect(own.locator('.period')).toHaveText('16.12.2032 – 21.12.2032');
  await page.getByRole('button',{name:'Zurücksetzen'}).click();
  await expect(own.locator('.period')).toContainText('01.09.2032');
});
