import { expect, type Page } from '@playwright/test';

export const stationsUrl = 'https://testapi.execute-api.eu-north-1.amazonaws.com/stations';
export async function mockStations(page: Page) {
  const mock = {
    requests: 0, fail: false, delay: Promise.resolve(),
    rows: [
      {id:'000001', value:312.48, time:'2032-12-21T16:00+01:00', updated:'2032-12-21T15:15:00Z', gap:false},
      {id:'000002', value:0, time:'2032-07-01T12:00+01:00', updated:'2032-07-01T11:10:00Z', gap:true},
      {id:'000003', gap:true}
    ]
  };
  await page.route(stationsUrl, async route => {
    const headers = {
      'access-control-allow-origin':'http://127.0.0.1:4173',
      'access-control-allow-methods':'GET', 'access-control-allow-headers':'authorization'
    };
    if (route.request().method()==='OPTIONS') return route.fulfill({status:204, headers});
    expect(route.request().method()).toBe('GET');
    expect(route.request().headers().authorization).toMatch(/^Bearer /);
    mock.requests++;
    await mock.delay;
    return route.fulfill({headers, status:mock.fail ? 503 : 200, json:{stations:mock.rows}});
  });
  await page.route(stationsUrl+'/**', route=>route.fulfill({json:{stations:[]}}));
  return mock;
}
