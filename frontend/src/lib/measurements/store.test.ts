import { afterEach, expect, it, vi } from 'vitest';
import { get } from 'svelte/store';
import { createMeasurements } from './store';

vi.mock('aws-amplify/auth', () => ({ fetchAuthSession: async () => ({ tokens:{accessToken:'test'} }) }));
const api = 'https://testapi.execute-api.eu-north-1.amazonaws.com';
function setup() {
  vi.stubEnv('PUBLIC_WELL_API_URL',api);
  const fetch = vi.fn();
  vi.stubGlobal('fetch',fetch);
  return {fetch, store:createMeasurements()};
}
const input = {mode:'create',date:'2032-01-01',time:'12:00',depthM:'6.25'} as const;
afterEach(() => {vi.unstubAllEnvs();vi.unstubAllGlobals();});

it('loads empty series and retries only GET after a confirmed write',async()=>{
  const {store,fetch}=setup();
  fetch.mockResolvedValueOnce(Response.json({rows:[]}))
    .mockResolvedValueOnce(new Response(null,{status:204}))
    .mockRejectedValueOnce(new Error()).mockResolvedValueOnce(Response.json({rows:[]}));
  await store.load();
  expect(get(store)).toEqual({status:'ready',rows:[]});
  expect(fetch.mock.calls[0][0]).toBe(api+'/measurements');
  expect(fetch.mock.calls[0][1].headers.Authorization).toBe('Bearer test');
  await store.save(input);
  expect(fetch.mock.calls[1][1].headers['If-None-Match']).toBe('*');
  expect(get(store).status).toBe('saved-stale');
  await store.load();
  expect(fetch.mock.calls.map(c=>c[1].method)).toEqual(['GET','PUT','GET','GET']);
});
it('keeps the original snapshot when a write conflicts',async()=>{
  const {store,fetch}=setup();
  fetch.mockResolvedValueOnce(Response.json({rows:[input]},{headers:{etag:'"v1"'}}))
    .mockResolvedValueOnce(new Response(null,{status:412}));
  await store.load();
  await expect(store.save(input)).rejects.toMatchObject({status:412});
  expect(fetch.mock.calls[1][1].headers['If-Match']).toBe('"v1"');
  expect(get(store).rows).toEqual([input]);
});
it('distinguishes an outage and ignores responses after logout',async()=>{
  const {store,fetch}=setup();
  fetch.mockRejectedValueOnce(new Error()).mockResolvedValueOnce(Response.json({rows:[input]},{headers:{etag:'"v2"'}}));
  await store.load();
  expect(get(store).status).toBe('failed');
  const pending=store.load();
  store.clear();
  await pending;
  expect(get(store).rows).toEqual([]);
});
