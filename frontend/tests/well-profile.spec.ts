import { measurementsUrl } from './measurements';
import { test, expect, type Page } from '@playwright/test';
import { mockAuth, login, endpoint } from './auth';
import type { Phase } from '../src/lib/well-profile';

const api = 'https://testapi.execute-api.eu-north-1.amazonaws.com/well';
const marker = 'SYNTHETIC-PROFILE-MARKER';

async function setup(page: Page) {
  const mock = { phases: [] as Phase[], revision: 0, fail: false, conflict: false, reads: 0 };
  await mockAuth(page);
  await page.route(api, async route => {
    const request = route.request();
    const headers = { 'Access-Control-Allow-Origin': 'http://127.0.0.1:4173',
      'Access-Control-Allow-Methods': 'GET,PUT', 'Access-Control-Allow-Headers': 'authorization,content-type,if-match,if-none-match',
      'Access-Control-Expose-Headers': 'etag', 'Cache-Control': 'no-store', etag: '"v' + mock.revision + '"' };
    if (request.method() === 'OPTIONS') return route.fulfill({ status:204, headers });
    expect(request.headers().authorization).toMatch(/^Bearer /);
    if (mock.fail) return route.fulfill({ status:503, headers, json:{code:'PROFILE_UNAVAILABLE'} });
    if (request.method() === 'GET') {
      mock.reads++;
      if (mock.phases.length === 0) return route.fulfill({ status:404, headers, json:{code:'PROFILE_NOT_FOUND'} });
      return route.fulfill({ headers, json:{ zustaende:mock.phases, aktuellGueltigAb:mock.phases[0].gueltigAb } });
    }
    const edit = request.postDataJSON() as {action:string; phase:Phase};
    if (mock.conflict) return route.fulfill({ status:412, headers, json:{code:'CONFLICT'} });
    if (edit.action === 'create') {
      expect(request.headers()['if-none-match']).toBe('*');
    } else {
      expect(request.headers()['if-match']).toBe('"v' + mock.revision + '"');
    }
    if (edit.action === 'correct') mock.phases = mock.phases.map(p => p.gueltigAb === edit.phase.gueltigAb ? edit.phase : p);
    else mock.phases.push(edit.phase);
    mock.phases.sort((a,b) => a.gueltigAb.localeCompare(b.gueltigAb));
    mock.revision++;
    return route.fulfill({ status:204, headers });
  });
  return mock;
}

async function phase(page: Page, date: string, value: string) {
  await page.getByLabel('Gültig ab').fill(date);
  await page.getByLabel('Grund').fill(marker);
  await page.getByLabel('Bauart').fill('Schachtbrunnen');
  await page.getByLabel('Messpunktbeschreibung').fill('Testmesspunkt');
  await page.locator('#tiefe-mode').selectOption('gemessen');
  await page.locator('#tiefe-value').fill(value);
}

for (const viewport of [{width:360,height:800},{width:1280,height:800}]) {
  test('BP-01–05 Erstanlage, früherer Nachtrag und Korrektur ' + viewport.width, async ({page}) => {
    await page.setViewportSize(viewport);
    const mock = await setup(page);
    const unexpected: string[] = [];
    page.on('request', request => {
      if (![measurementsUrl, api, endpoint, 'http://127.0.0.1:4173/'].some(url => request.url().startsWith(url))) unexpected.push(request.url());
    });
    await page.goto('/einstellungen/');
    await login(page);
    await expect(page.getByRole('link',{name:'Mein Brunnen öffnen'})).toBeVisible();
    expect(mock.reads).toBe(0);
    await page.getByRole('link',{name:'Mein Brunnen öffnen'}).click();
    await expect(page.getByText('Privates Brunnenprofil',{exact:true})).toBeVisible();
    await expect(page.getByText('Demo · Beispieldaten')).toHaveCount(0);
    await expect(page.getByRole('heading',{name:'Brunnenprofil anlegen'})).toBeVisible();
    await phase(page, '2032-03-01', '8,0');
    await page.getByRole('button',{name:'Speichern',exact:true}).click();
    await expect(page.getByText('Ab 2032-03-01')).toBeVisible();
    expect(mock.phases[0].tiefe).toEqual({qualitaet:'gemessen',wert:8});
    await page.reload();
    await expect(page.getByText('Unbekannt').first()).toBeVisible();
    await page.getByRole('button',{name:'Bauphase hinzufügen'}).click();
    await phase(page, '2030-01-01', '7,0');
    await page.locator('#tiefe-mode').selectOption('geschaetzt');
    await page.getByRole('button',{name:'Speichern',exact:true}).click();
    await expect(page.getByText('Ab 2030-01-01')).toBeVisible();
    expect(mock.phases.map(p => p.gueltigAb)).toEqual(['2030-01-01','2032-03-01']);
    await page.getByRole('button',{name:'Angaben korrigieren'}).first().click();
    await expect(page.getByLabel('Gültig ab')).toHaveAttribute('readonly','');
    await page.locator('#tiefe-value').fill('7,5');
    await page.getByRole('button',{name:'Speichern',exact:true}).click();
    await expect(page.getByText('ca. 7,5 m')).toBeVisible();
    expect(mock.phases[1].tiefe).toEqual({qualitaet:'gemessen',wert:8});
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(viewport.width);
    expect(unexpected).toEqual([]);
  });
}

test('BP-03/06/08/09 Feldfehler, Konflikt, Ausfall und Logout', async ({page}) => {
  const mock = await setup(page);
  mock.fail = true;
  await page.goto('/einstellungen/');
  await login(page);
  await page.getByRole('link',{name:'Mein Brunnen öffnen'}).click();
  await expect(page.getByRole('alert')).toContainText('nicht geladen');
  await expect(page.getByRole('button',{name:'Speichern',exact:true})).toHaveCount(0);
  mock.fail = false;
  await page.getByRole('button',{name:'Erneut versuchen'}).click();
  await phase(page,'2030-01-01','7');
  await page.locator('#tiefe-mode').selectOption('range');
  await page.locator('#tiefe-max').fill('6');
  await page.getByRole('button',{name:'Speichern',exact:true}).click();
  await expect(page.getByRole('alert')).toContainText('untere Wert');
  await expect(page.getByLabel('Grund')).toHaveValue(marker);
  await page.locator('#tiefe-max').fill('8');
  mock.fail = true;
  await page.getByRole('button',{name:'Speichern',exact:true}).click();
  await expect(page.getByRole('alert')).toContainText('Speichern fehlgeschlagen');
  await expect(page.getByLabel('Grund')).toHaveValue(marker);
  mock.fail = false;
  mock.conflict = true;
  const before = mock.reads;
  await page.getByRole('button',{name:'Speichern',exact:true}).click();
  await expect(page.getByRole('alert')).toContainText('inzwischen geändert');
  expect(mock.reads).toBe(before);
  mock.conflict = false;
  await page.getByRole('button',{name:'Profil neu laden und Entwurf verwerfen'}).click();
  await expect(page.getByLabel('Grund')).toHaveValue('');
  await page.getByLabel('Grund').fill(marker);
  await page.getByRole('button',{name:'Abmelden'}).click();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  expect(await page.evaluate(marker => JSON.stringify(localStorage).includes(marker) || JSON.stringify(sessionStorage).includes(marker),marker)).toBe(false);
  await page.goBack();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await page.goForward();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  await expect(page.getByLabel('Grund')).toHaveCount(0);
});

test('BP-08 späte Profilantwort nach Logout', async ({page}) => {
  await mockAuth(page);
  let release!: () => void;
  let received!: () => void;
  const waiting = new Promise<void>(resolve => { release = resolve; });
  const requested = new Promise<void>(resolve => { received = resolve; });
  await page.route(api, async route => {
    received();
    await waiting;
    await route.fulfill({ json:{ aktuellGueltigAb:'2030-01-01', zustaende:[{
      gueltigAb:'2030-01-01', grund:marker, bauart:'Schacht', messpunktBeschreibung:'Test',
      tiefe:{qualitaet:'gemessen',wert:8}
    }]}, headers: { etag:'"late"', 'access-control-allow-origin':'http://127.0.0.1:4173',
      'access-control-expose-headers':'etag' } }).catch(() => {});
  });
  await page.goto('/einstellungen/brunnen/');
  await login(page);
  await requested;
  await page.getByRole('button',{name:'Abmelden'}).click();
  await expect(page.getByLabel('E-Mail')).toBeVisible();
  release();
  await expect(page.getByText(marker)).toHaveCount(0);
  await expect(page.getByRole('heading',{name:'Mein Brunnen'})).toHaveCount(0);
});
