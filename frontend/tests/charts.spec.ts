import { test, expect } from '@playwright/test';
import { mockAuth, login } from './auth';
import { mockMeasurements, sample } from './measurements';
import { stationsUrl } from './stations';


const series=Array.from({length:720},(_,i)=>({
  time:new Date(Date.UTC(2031,4,1,i)).toISOString().slice(0,16),
  resolution:'HOUR',hours:1,quality:'OBSERVED',
  value:i===390?312.047:312.043+Math.round(2*Math.sin(i/43))/1000
})).filter((_,i)=>i<210||i===250||i>300);
test.use({hasTouch:true});
for(const width of [360,1280])for(const colorScheme of ['light','dark'] as const) {
  test('DG mobile comparison '+width+' '+colorScheme,async({page})=>{
    await page.setViewportSize({width,height:800});
    await page.emulateMedia({colorScheme});
    await mockAuth(page);
    const db=await mockMeasurements(page);
    db.rows=[sample('2031-05-09',54),{...sample('2031-05-07',50),
      usableCm:{min:47,max:53,estimated:true,interval:true}},sample('2031-05-04',78)];
    let calls=0;
    await page.route(stationsUrl+'/**',async route=>{
      const url=new URL(route.request().url());
      calls++;
      const station=url.pathname.endsWith('coverage')?
        {HOUR:{first:series[0].time,last:series.at(-1)!.time}}:
        {points:series.filter(p=>p.time.slice(0,10)>=url.searchParams.get('from')! && p.time.slice(0,10)<=url.searchParams.get('to')!)};
      await route.fulfill({json:{stations:[{id:'000001',...station}]}});
    });
    await page.goto('/');await login(page);
    const overview=page.locator('section').filter({has:page.getByRole('button',{name:'7 Tage'})}).last();
    const shot=async(name:string)=>page.screenshot({path:'test-results'+'/'+name+'-'+width+'-'+colorScheme+'.png',fullPage:true});
    await expect(overview).toContainText('54 cm');
    await shot('well');
    await overview.scrollIntoViewIfNeeded();
    await overview.screenshot({path:'test-results/detail-'+width+'-'+colorScheme+'.png'});
    const dots=await overview.locator('.point').evaluateAll(nodes=>nodes.map(el=>el.getBoundingClientRect().x));
    expect(dots.at(-1)!-dots[0]).toBeGreaterThan((await overview.boundingBox())!.width/2);
    await page.getByRole('link',{name:'Analyse',exact:true}).first().click();
    await page.getByRole('radio',{name:'30 Tage'}).click();
    const station=page.getByRole('region',{name:'Pegelvergleich'});
    await expect(station).toContainText('Stundenmittel');
    await shot('series');
    const canvas=station.locator('.canvas');
    await canvas.scrollIntoViewIfNeeded();
    const chart=await canvas.boundingBox();
    if(!chart)throw Error('Missing chart');
    const coord=(hour:number)=>chart.x+43+(chart.width-107)*hour/720;
    const y=chart.y+80;
    await page.mouse.move(coord(80),y);
    await page.mouse.down();
    await page.mouse.move(coord(275),y,{steps:6});
    await page.mouse.up();
    await expect(station.locator('.readout')).toContainText('Datenlücke');
    await canvas.tap({position:{x:coord(390.5)-chart.x,y:100}});
    await expect(station.locator('.readout')).toContainText('312,047');
    await station.screenshot({path:'test-results/curve-'+width+'-'+colorScheme+'.png'});
    for(const ctrl of await station.locator('button,select').all()) {
      const rect=await ctrl.boundingBox();
      expect(rect!.width).toBeGreaterThanOrEqual(44);
      expect(rect!.height).toBeGreaterThanOrEqual(44);
    }
    const labels=await canvas.locator('text').evaluateAll(nodes=>nodes.map(el=>el.getBoundingClientRect().toJSON()));
    for(let i=0;i<labels.length;i++)for(const other of labels.slice(i+1)){
      const rect=labels[i];
      expect(rect.right<=other.left || rect.left>=other.right || rect.top>=other.bottom || rect.bottom<=other.top).toBe(true);
    }
    await expect(station.locator('.readout strong')).toHaveCSS('font-size',/^(2[4-9]|3[0-9])(\.\d+)?px$/);
    await expect(station.locator('[data-series^=OÖ] circle')).toHaveCount(1);
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
    const count=calls;
    await page.getByRole('button',{name:'Vergrößern'}).click();
    const periods=await page.locator('.period').allTextContents();
    expect(new Set(periods.map(p=>p.split(' · ')[0])).size).toBe(1);
    expect(periods.join('')).not.toContain('01.05.2031');
    await page.getByRole('button',{name:'Zurücksetzen'}).click();
    await expect(station.locator('.period')).toContainText('01.05.2031');
    expect(calls).toBe(count);
    await page.getByRole('button',{name:'Vergrößern'}).click();
    await page.getByRole('radio',{name:'1 Jahr'}).click();
    await expect(page.getByRole('button',{name:'Zurücksetzen'})).toHaveCount(0);
  });
}
