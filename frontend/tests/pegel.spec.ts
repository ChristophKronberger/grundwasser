import { stationsUrl } from './stations';
import { measurementsUrl } from './measurements';
import { test, expect } from '@playwright/test';
import { mockAuth, login } from "./auth";
test.beforeEach(async ({page}) => {
  await mockAuth(page);
  await page.goto("/");
  await login(page);
  await expect(page.locator("nav")).toBeVisible();
});
const routes = ['/', '/messungen/', '/messstellen/', '/analyse/', '/einstellungen/'];
for (const viewport of [{width:360,height:800},{width:1280,height:800}]) {
  for (const colorScheme of ['light','dark'] as const) {
    test(`Navigation ${viewport.width} ${colorScheme}`, async ({page})=>{
      await page.setViewportSize(viewport);
      await page.emulateMedia({colorScheme});
      await page.goto('/');
      await page.screenshot({path: 'test-results/overview-'+viewport.width+'-'+colorScheme+'.png',fullPage:true});
      const external: string[]=[];
      const errors:string[]=[];
      page.on('request',r=>{if(!r.url().startsWith(stationsUrl) && r.url()!==measurementsUrl && !r.url().startsWith('http://127.0.0.1:4173/'))external.push(r.url())});
      page.on('pageerror',e=>errors.push(e.message));
      for(const path of routes){
        await page.goto(path);
        await expect(page.getByText(path==='/messstellen/'?'Öffentliche Messdaten':path==='/analyse/'?'Brunnen und Messstellen':'Privater Bereich')).toBeVisible();
        await expect(page.locator('h1')).toBeVisible();
        await expect(page.locator('nav [aria-current=page]')).toHaveCount(1);
        await expect(page.locator('nav [aria-current=page]')).toHaveAttribute('href',path);
        expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(viewport.width);
        for(const link of await page.locator('nav a').all()){
          const box=await link.boundingBox();
          expect(box!.width).toBeGreaterThanOrEqual(44);
          expect(box!.height).toBeGreaterThanOrEqual(44);
        }
        await page.locator('nav a').first().focus();
        await expect(page.locator('nav a').first()).toBeFocused();
        await page.keyboard.press('Enter');
        await expect(page).toHaveURL('http://127.0.0.1:4173/');
        await page.goto(path);
        await page.reload();
        await expect(page.locator('h1')).toBeVisible();
        const layout = await page.evaluate(()=>{
          const nav = document.querySelector('nav')!.getBoundingClientRect();
          window.scrollTo(0,document.documentElement.scrollHeight);
          const last = document.querySelector('main')!.lastElementChild!.getBoundingClientRect();
          return {navTop:nav.top, navBottom:nav.bottom, lastBottom:last.bottom, height:innerHeight};
        });
        if(viewport.width===360){
          expect(layout.navBottom).toBe(viewport.height);
          expect(layout.lastBottom).toBeLessThanOrEqual(layout.navTop+1);
        }
      }
      expect(external).toEqual([]);
      expect(errors).toEqual([]);
    });
  }
}
test('Kennzahlen, Verlauf und Zeiträume', async ({page})=>{
  await page.goto('/');
  await expect(page.getByText('132 cm',{exact:true}).first()).toBeVisible();
  await expect(page.getByText('+12 cm zur Vormessung')).toBeVisible();
  await expect(page.getByText('32 cm',{exact:true})).toBeVisible();
  await expect(page.getByText('72 cm',{exact:true}).first()).toBeVisible();
  await page.getByRole('button',{name:'Vorherige Messung'}).click();
  await expect(page.locator('[aria-live=polite]')).toContainText('60 cm');
  await page.goto('/analyse/');
  await page.getByRole('radio',{name:'30 Tage'}).click();
  await expect(page.locator('section.chart svg circle')).toHaveCount(3);
  const recent=await page.locator('circle').count();
  await page.getByRole('radio',{name:'Gesamt'}).click();
  expect(await page.locator('circle').count()).toBe(recent);
  await page.getByRole('radio',{name:'1 Jahr'}).focus();
  await page.keyboard.press('Space');
  await expect(page.getByRole('radio',{name:'1 Jahr'})).toHaveAttribute('data-state','on');
});
test('Systemdarstellung wechselt ohne Neuladen',async({page})=>{
  await page.emulateMedia({colorScheme:'light'});
  await page.goto('/einstellungen/');
  await expect(page.getByText('Hell · Systemeinstellung')).toBeVisible();
  await page.emulateMedia({colorScheme:'dark'});
  await expect(page.getByText('Dunkel · Systemeinstellung')).toBeVisible();
});
test('Textkontrast in beiden Farbschemata', async({page})=>{
  for(const scheme of ['light','dark'] as const){
    await page.emulateMedia({colorScheme:scheme});
    await page.goto('/');
    const ratios=await page.evaluate(()=>{
      const probe=document.createElement('span');
      document.body.append(probe);
      const luminance=(name:string)=>{
        probe.style.color='var('+name+')';
        const rgb=getComputedStyle(probe).color;
        const channels=rgb.match(/[0-9.]+/g)!.slice(0,3).map(x=>Number(x)/255).map(x=>x<=.04045?x/12.92:((x+.055)/1.055)**2.4);
        return channels[0]*.2126+channels[1]*.7152+channels[2]*.0722;
      };
      return [['--text','--surface'],['--muted','--surface'],['--muted','--bg'],['--accent','--tint'],['--accent','--surface'],['--water','--surface']].map(([a,b])=>{
        const values=[luminance(a),luminance(b)].sort((a,b)=>a-b);
        return (values[1]+.05)/(values[0]+.05);
      });
    });
    for(const ratio of ratios)expect(ratio).toBeGreaterThanOrEqual(4.5);
  }
});
test.describe('Touchbedienung',()=>{
  test.use({viewport:{width:360,height:800},hasTouch:true,isMobile:true});
  test('Privaten Messwert nachlesen und getrennte Analyse öffnen',async({page})=>{
    await page.goto('/');
    await page.getByRole('button',{name:'Vorherige Messung'}).tap();
    await expect(page.locator('[aria-live=polite]')).toContainText('60 cm');
    await expect(page.locator('[aria-live=polite]')).toContainText('16.12.2032');
    await page.getByRole('link',{name:'Analyse',exact:true}).first().tap();
    await page.getByRole('radio',{name:'30 Tage'}).tap();
    await page.getByRole('button',{name:'Vorherige Messung'}).tap();
    await expect(page.locator('[aria-live=polite]')).toContainText('60 cm');
    await page.getByRole('link',{name:'Messungen',exact:true}).tap();
    const entries=page.locator('article');
    await expect(entries.first()).toContainText('21.12.2032');
    await expect(entries.nth(1)).toContainText('16.12.2032');
    await expect(entries.nth(1)).toContainText('60 cm');
    await expect(entries.nth(1)).toContainText('6,8 m');
    await page.getByRole('link',{name:'Messstellen',exact:true}).tap();
    await expect(page.locator('article').first()).toContainText('312,48 m');
    await expect(page.locator('article').first()).toContainText('21.12.2032');
  });
});
