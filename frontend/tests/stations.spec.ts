import {test, expect} from '@playwright/test';
import {mockAuth, login} from './auth';

test.use({viewport:{width:360,height:800}});
test('MS-01/02/03 echte Null, Wiener Sommerzeit, Lücken und Herkunft', async ({page}) => {
  const {stations} = await mockAuth(page);
  await page.goto('/messstellen/');
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  expect(stations.requests).toBe(0);
  await login(page);
  const cards = page.locator('article');
  await expect(cards).toHaveCount(3);
  for (const text of ['0,00 m','13:00','13:10','Neuere Stunden ohne Messwert']) {
    await expect(cards.nth(1)).toContainText(text);
  }
  await expect(cards.last()).toContainText('Kein Messwert');
  await expect(page.getByText('CC BY 4.0')).toBeVisible();
  await expect(page.getByText(/Beispielstation/)).toHaveCount(0);
  await page.screenshot({path:'test-results/stations.png',fullPage:true});
});

test('MS-04 Fehler, Wiederholung, leere Auswahl', async ({page}) => {
  const {stations} = await mockAuth(page);
  stations.fail = true;
  await page.goto('/messstellen/');
  await login(page);
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.locator('article')).toHaveCount(0);
  stations.fail = false;
  stations.rows = [];
  await page.getByText('Erneut laden').click();
  await expect(page.getByText('Keine Messstellen ausgewählt.')).toBeVisible();
});

test('MS-04 verspätete Daten nach Abmeldung verwerfen', async ({page}) => {
  const {stations} = await mockAuth(page);
  let release!: () => void;
  stations.delay = new Promise(resolve => { release = resolve; });
  await page.goto('/messstellen/');
  await login(page);
  await expect(page.getByText('Messstellen werden geladen …')).toBeVisible();
  await expect.poll(() => stations.requests).toBe(1);
  await page.getByRole('link',{name:'Einstellungen'}).click();
  await page.getByText('Abmelden').click();
  release();
  await page.goBack();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await expect(page.getByText('Station 000001')).toHaveCount(0);
});
