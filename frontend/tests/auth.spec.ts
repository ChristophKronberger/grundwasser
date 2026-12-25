import { stationsUrl } from './stations';
import { measurementsUrl } from './measurements';
import {test, expect} from '@playwright/test';
import {mockAuth, login, endpoint} from './auth';

test.use({viewport:{width:360,height:800},hasTouch:true,isMobile:true});
test('AUTH-01/02/04 Fehler, Erstpasswort und Direktlink', async ({page})=>{
  const auth = await mockAuth(page);
  await page.goto('/analyse/');
  await expect(page.getByText(/registrieren/i)).toHaveCount(0);
  auth.reject=true;
  await login(page);
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.locator('nav')).toHaveCount(0);
  auth.reject=false;
  auth.first=true;
  await login(page);
  await page.getByLabel('Neues Passwort').fill('Example!Synthetic1');
  await page.getByRole('button',{name:'Passwort festlegen'}).tap();
  await expect(page.locator('nav [aria-current]')).toHaveAttribute('href','/analyse/');
});
test('AUTH-03 Passwort vergessen',async ({page})=>{
  const auth=await mockAuth(page);
  await page.clock.install();
  await page.goto('/');
  await page.getByText('Passwort vergessen?').tap();
  await page.getByLabel('E-Mail').fill('test@example.invalid');
  await page.getByText('Code anfordern',{exact:true}).last().tap();
  await page.getByLabel('Bestätigungscode').fill('123456');
  await page.getByLabel('Neues Passwort').fill('Example!Synthetic1');
  await page.getByRole('button',{name:'Passwort ändern'}).tap();
  await expect(page.getByRole('status')).toContainText('geändert');
  expect(auth.calls).toEqual(['ForgotPassword','ConfirmForgotPassword']);
});
test('AUTH-05/06 Ablauf, Abmeldung und Zurück',async ({page})=>{
  const auth=await mockAuth(page);
  await page.clock.install();
  await page.goto('/');
  await login(page);
  await expect(page.locator('nav')).toBeVisible();
  await page.goto('/einstellungen/');
  await page.reload();
  await page.getByText('Abmelden').tap();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await page.goBack();
  await page.reload();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await login(page);
  await expect(page.locator('nav')).toBeVisible();
  auth.reject=true;
  await page.clock.fastForward(3601000);
  await expect(page.getByLabel('E-Mail')).toBeVisible();
});
for(const path of ['/','/analyse/','/messstellen/','/messungen/','/einstellungen/']){
  test('FE-01/02 '+path,async({page})=>{
    const unexpected:string[]=[];
    page.on('request',r=>{
      if(r.url()!==stationsUrl && r.url()!==stationsUrl+'/coverage' && r.url()!==measurementsUrl && !r.url().startsWith(endpoint) && !r.url().startsWith('http://127.0.0.1:4173/')) unexpected.push(r.url());
    });
    await mockAuth(page);
    await page.goto(path);
    await expect(page.getByLabel('E-Mail')).toBeVisible();
    await expect(page.locator('nav,main')).toHaveCount(0);
    await login(page);
    await expect(page.locator('nav [aria-current]')).toHaveAttribute('href',path);
    expect(unexpected).toEqual([]);
  });
}

test('AUTH-07 ohne Konfiguration kein Gastzugang', async ({page})=>{
  await page.route('**/*.js', async route=>{
    const response=await route.fetch();
    const body=(await response.text()).replaceAll('eu-north-1_Example','');
    await route.fulfill({response,body});
  });
  await page.goto('/');
  await expect(page.getByRole('alert')).toContainText('nicht eingerichtet');
  await expect(page.locator('nav,main')).toHaveCount(0);
});

for (const failure of ['UserNotFoundException', 'TokenRevokedException', 'PasswordResetRequiredException',
  'UserNotConfirmedException', 'RefreshTokenReuseException', 'LimitExceededException']) {
  test('AUTH-06 Sitzung nach ' + failure, async ({page}) => {
    const auth = await mockAuth(page);
    await page.clock.install();
    await page.goto('/analyse/');
    await login(page);
    await expect(page.locator('nav')).toBeVisible();
    auth.failure = failure;
    auth.reject = true;
    await page.clock.fastForward(3601000);
    if (failure === 'LimitExceededException') {
      await expect(page.getByRole('button', {name:'Erneut versuchen'})).toBeVisible();
    } else {
      await expect(page.getByLabel('E-Mail')).toBeVisible();
      await page.reload();
      await expect(page.getByLabel('E-Mail')).toBeVisible();
    }
    await expect(page.locator('nav,main')).toHaveCount(0);
  });
}

test('PUB-01–03 Gast liest ohne Token, Profil und Schreiben verlangen Anmeldung',async({page})=>{
  await mockAuth(page,false);
  const api=measurementsUrl.replace('/measurements','');
  const requests:string[]=[];
  await page.route(api+'/**',async route=>{
    const req=route.request();
    const path=new URL(req.url()).pathname;
    requests.push(path);
    expect(req.method()).toBe('GET');
    expect(req.headers().authorization).toBeUndefined();
    const rows=[{date:'2030-01-03',depthM:'4.52',time:'09:45',currentPhase:true,usableCm:null}];
    await route.fulfill({json:path.endsWith('measurements')?{rows}:{stations:[]}});
  });
  await page.goto('/');
  await expect(page.getByText('Letzte manuelle Messung')).toBeVisible();
  await expect(page.getByText('+ Messung')).toHaveCount(0);
  await page.goto('/messungen/#neu');
  await expect(page.locator('article')).toContainText('4,52 m');
  await expect(page.locator('article')).toContainText('09:45');
  await expect(page.locator('form')).toHaveCount(0);
  await expect(page.getByText('Korrigieren')).toHaveCount(0);
  await page.goto('/analyse/');
  await expect(page.getByText(/OÖ · Grundwasserstand · Keine/)).toBeVisible();
  await page.goto('/messstellen/');
  await expect.poll(()=>requests.includes('/public/stations')).toBe(true);
  await page.getByRole('button',{name:'Anmelden'}).click();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await page.getByText('Öffentliche Ansicht').click();
  await expect(page.getByText('Letzte manuelle Messung')).toBeVisible();
  await page.goto('/einstellungen/brunnen/');
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  expect(requests.every(path=>['/public/stations','/public/stations/coverage','/public/measurements'].includes(path))).toBe(true);
});
