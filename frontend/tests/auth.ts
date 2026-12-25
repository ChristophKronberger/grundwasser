import { mockStations } from './stations';
import { expect, type Page } from '@playwright/test';

import { mockMeasurements } from './measurements';
export const endpoint = 'https://cognito-idp.eu-north-1.amazonaws.com/';
export async function mockAuth(page: Page,operator=true) {
  if(operator)await page.addInitScript(()=>sessionStorage.setItem('pegel-mode','operator'));
  await mockMeasurements(page);
  const stations = await mockStations(page);
  const mock = { stations, first: false, reject: false, failure: "NotAuthorizedException", calls: [] as string[] };
  await page.route(endpoint + '**', async route => {
    const action = route.request().headers()['x-amz-target']?.split('.').pop() ?? '';
    mock.calls.push(action);
    if (mock.reject) return route.fulfill({ status:400, json:{ __type:mock.failure } });
    if (action === 'ForgotPassword') return route.fulfill({json:{CodeDeliveryDetails:{DeliveryMedium:'EMAIL'}}});
    if (action === 'ConfirmForgotPassword' || action === 'RevokeToken') return route.fulfill({json:{}});
    if (action === 'InitiateAuth' && mock.first) return route.fulfill({json:{
      ChallengeName:'NEW_PASSWORD_REQUIRED', Session:'test', ChallengeParameters:{requiredAttributes:'[]'}
    }});
    const iat = Math.floor(await page.evaluate(() => Date.now()) / 1000);
    const payload = {iat, exp:iat+3600, sub:'test', username:'test'};
    const token = 'e30.' + Buffer.from(JSON.stringify(payload)).toString('base64url') + '.test';
    return route.fulfill({json:{AuthenticationResult:{AccessToken:token,IdToken:token,RefreshToken:'test'}}});
  });
  return mock;
}

export async function login(page: Page) {
  await page.getByLabel('E-Mail').fill('test@example.invalid');
  await page.getByLabel('Passwort',{exact:true}).fill('Synthetic!Example1');
  await page.getByRole('button',{name:'Anmelden'}).click();
}
