import {test, expect, type Page} from '@playwright/test';
import {mockAuth,login} from './auth';
import {mockMeasurements,sample,measurementsUrl} from './measurements';

const save = (page:Page)=>page.getByRole('button',{name:'Messung speichern'}).click();
for (const width of [360,1280]) {
  test('Erstanlage, Nachtrag und Korrektur '+width,async({page})=>{
    await page.setViewportSize({width,height:800});
    await mockAuth(page);
    const db=await mockMeasurements(page);
    db.rows=[];
    await page.clock.setFixedTime(new Date('2032-06-08T12:35Z'));
    await page.goto('/');
    await login(page);
    await expect(page.getByText(/Noch keine/)).toBeVisible();
    await page.getByText('+ Messung').click();
    await expect(page.getByLabel('Datum')).toHaveValue('2032-06-08');
    await expect(page.getByLabel('Uhrzeit')).toHaveValue('14:35');
    await page.getByLabel('Abstich (m)').fill('6,25');
    await save(page);
    await expect(page.locator('article')).toContainText('6,25 m');
    await page.getByText('+ Messung').click();
    await page.getByLabel('Datum').fill('2032-06-01');
    await page.getByLabel('Abstich (m)').fill('6.20');
    await save(page);
    await expect(page.locator('article')).toHaveCount(2);
    await page.locator('article').last().getByRole('button').click();
    await expect(page.getByLabel('Datum')).toBeDisabled();
    await page.getByLabel('Uhrzeit').fill('12:15');
    await save(page);
    await expect(page.locator('article').last()).toContainText('12:15');
    await page.locator('nav a').first().click();
    await expect(page.locator('.hero')).toContainText('115 cm');
    await expect(page.locator('.hero')).toContainText('08.06.2032');
    expect(db.writes).toBe(3);
  });
}
test('Fehler und Konflikte erhalten den Entwurf',async({page})=>{
  await mockAuth(page);
  const db=await mockMeasurements(page);
  db.fail=true;
  await page.goto('/messungen/');
  await login(page);
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.getByText('+ Messung')).toHaveCount(0);
  db.fail=false;
  await page.getByText('Erneut laden').click();
  await page.getByText('+ Messung').click();
  await page.getByLabel('Datum').fill(db.rows[0].date);
  await page.getByLabel('Abstich (m)').fill('6,78');
  await save(page);
  await expect(page.getByRole('alert')).toContainText('bereits');
  await page.getByText('Abbrechen').click();
  await page.getByText('Korrigieren').first().click();
  await page.getByLabel('Abstich (m)').fill('6,78');
  const date = await page.getByLabel('Datum').inputValue();
  const time = await page.getByLabel('Uhrzeit').inputValue();
  db.reject=422;
  await save(page);
  await expect(page.getByLabel('Uhrzeit')).toHaveAttribute('aria-invalid','true');
  await expect(page.getByRole('alert')).toContainText('Uhrzeit');
  await expect(page.getByLabel('Datum')).toHaveValue(date);
  await expect(page.getByLabel('Uhrzeit')).toHaveValue(time);
  await expect(page.getByLabel('Abstich (m)')).toHaveValue('6,78');
  db.reject=412;
  await save(page);
  await expect(page.getByRole('alert')).toContainText('geändert');
  await expect(page.getByLabel('Abstich (m)')).toHaveValue('6,78');
  await page.getByText('Entwurf verwerfen und neu laden').click();
  await expect(page.locator('article')).toHaveCount(2);
});
test('Punkte, Grenzen und fehlende Saugstelle',async({page})=>{
  await mockAuth(page);
  const db=await mockMeasurements(page);
  db.rows=[
    {...sample('2032-06-10',10),usableCm:null, reasonCode:'MISSING_SUCTION'},
    sample('2032-06-09',0),
    {...sample('2032-06-01',10),usableCm:{min:0,max:20,estimated:true,interval:true}},
    sample('2031-01-01',40)
  ];
  await page.goto('/');
  await login(page);
  await expect(page.locator('.hero')).toContainText('unbekannt');
  await expect(page.getByRole('button',{name:'30 Tage'})).toHaveAttribute('aria-pressed','true');
  await expect(page.locator('.point')).toHaveCount(2);
  await expect(page.locator('.chart polyline')).toHaveCount(0);
  await page.locator('.range').press('Enter');
  await expect(page.locator('[aria-live=polite]')).toContainText('geschätzt 0 bis 20 cm');
  await page.getByText('7 Tage',{exact:true}).click();
  await expect(page.locator('.point')).toHaveCount(1);
  await expect(page.locator('[aria-live=polite]')).toContainText('0 cm');
  await page.getByText('Gesamt',{exact:true}).click();
  await expect(page.locator('.point')).toHaveCount(3);
  await expect(page.locator('.hero')).toContainText('10.06.2032');
});
test('Kein Entwurf nach Abmelden und Zurück',async({page})=>{
  await mockAuth(page);
  await page.goto('/messungen/');
  await login(page);
  await page.getByText('+ Messung').click();
  await page.getByLabel('Abstich (m)').fill('9,87654');
  expect(await page.evaluate(()=>JSON.stringify([localStorage,sessionStorage]))).not.toContain('9,87654');
  await page.locator('nav a').last().click();
  await page.getByText('Abmelden').click();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await page.goBack();
  await login(page);
  await page.getByText('+ Messung').click();
  await expect(page.getByLabel('Abstich (m)')).toHaveValue('');
});

test('FE-06 letzte Messung, Alter und Liste nach einem Ladefehler', async ({page}) => {
  await mockAuth(page);
  const db = await mockMeasurements(page);
  db.rows = [sample('2032-06-08',60), sample('2032-06-01',48)];
  db.fail = true;
  await page.clock.setFixedTime(new Date('2032-06-18T10:00Z'));
  await page.goto('/');
  await login(page);
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.locator('.hero')).toHaveCount(0);
  db.fail = false;
  await page.getByText('Erneut laden').click();
  for (const text of ['Letzte manuelle Messung','60 cm','08.06.2032','14:35','vor 10 Tagen','+12 cm']) {
    await expect(page.locator('.hero')).toContainText(text);
  }
  await page.getByRole('link',{name:'Messungen',exact:true}).click();
  const first = page.locator('article').first();
  for (const text of ['08.06.2032','6,8 m','60 cm','120 cm']) await expect(first).toContainText(text);
  await expect(page.locator('article').last()).toContainText('01.06.2032');
});

test('MP-10 verspätete Messantwort nach Abmeldung bleibt unsichtbar', async ({page}) => {
  await mockAuth(page);
  let release!: () => void;
  const waiting = new Promise<void>(resolve => { release = resolve; });
  let done!: () => void;
  const finished = new Promise<void>(resolve => { done = resolve; });
  await page.route(measurementsUrl, async route => {
    await waiting;
    await route.fulfill({ json:{rows:[{...sample('2032-05-04', 71),depthM:'9.876543'}]},
      headers:{etag:'"late"', 'access-control-allow-origin':'http://127.0.0.1:4173',
        'access-control-expose-headers':'etag'} }).catch(()=>{});
    done();
  });
  const requested = page.waitForRequest(measurementsUrl);
  await page.goto('/messungen/');
  await login(page);
  await requested;
  await page.getByRole('link',{name:'Einstellungen',exact:true}).click();
  await page.getByText('Abmelden').click();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  release();
  await finished;
  await expect(page.locator('article,main')).toHaveCount(0);
  expect(await page.evaluate(()=>JSON.stringify([localStorage,sessionStorage,location.href]))).not.toContain('9.876543');
});

test('PU-01/02 Tauchpumpe bleibt bei sinkendem Wasser am Schacht verankert', async ({page}) => {
  await page.setViewportSize({width:360,height:800});
  await mockAuth(page);
  const db = await mockMeasurements(page);
  db.rows = [sample('2032-06-08',60)];
  await page.goto('/');
  await login(page);
  const diagram = page.getByRole('img',{name:/Schematischer unterer Schacht/});
  const pump = diagram.locator('[data-part=pump]');
  await expect(pump).toBeVisible();
  const top = await pump.getAttribute('transform');
  const body = pump.locator('[data-part=housing]');
  const size = await body.getAttribute('transform');
  const motor = pump.locator("[data-part=motor]");
  await expect(motor).toBeVisible();
  const motorPosition = await motor.getAttribute("transform");
  await diagram.evaluate(el => el.scrollIntoView({block:"center",behavior:"instant"}));
  await diagram.screenshot({path:'test-results/pump.png'});
  db.rows = [sample('2032-06-08',0)];
  await page.reload();
  await expect(diagram).toHaveAccessibleName(/Wassersäule 60 cm/);
  await expect(pump).toHaveAttribute('transform',top!);
  await expect(body).toHaveAttribute('transform',size!);
  await expect(motor).toHaveAttribute("transform",motorPosition!);
  await expect(diagram.getByText('Ansaugung')).toBeVisible();
  await diagram.evaluate(el => el.scrollIntoView({block:"center",behavior:"instant"}));
  await diagram.screenshot({path:'test-results/pump-low.png'});
  db.rows[0].pumpCoverCm = null;
  await page.reload();
  await expect(diagram.getByText('Ansaugung')).toBeVisible();
  await expect(pump).toHaveCount(0);
});
