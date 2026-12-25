import { fetchAuthSession } from 'aws-amplify/auth';

type RequestArgs = [method: 'GET' | 'PUT', snapshot?: {etag: string} | null, body?: string, signal?: AbortSignal];

async function send(path:string,...[method,snapshot,body,signal]:RequestArgs) {
  const url = import.meta.env.PUBLIC_WELL_API_URL ?? '';
  if (!/^https:\/\/[a-z0-9]+\.execute-api\.eu-north-1\.amazonaws\.com\/?$/.test(url)) {
    throw new Error('PROFILE_UNAVAILABLE');
  }
  const { tokens } = await fetchAuthSession();
  if (!tokens?.accessToken) {
    if(method!=='GET'|| !['/measurements','/stations','/stations/coverage','/stations/series'].includes(path.split('?')[0]))
      throw new Error('ACCESS_DENIED');
    return fetch(url.replace(/\/$/,'')+'/public'+path,{
      method,signal,cache:'no-store',credentials:'omit',redirect:'error'
    });
  }
  const headers: Record<string, string> = { Authorization: 'Bearer ' + tokens.accessToken.toString() };
  if (method === 'PUT') {
    headers['Content-Type'] = 'application/json';
    if (snapshot) headers['If-Match'] = snapshot.etag;
    else headers['If-None-Match'] = '*';
  }
  return fetch(url.replace(/\/$/, '') + path, {
    method, headers, body, signal, cache: 'no-store', credentials: 'omit', redirect: 'error'
  });
}

export function privateRequest(path: '/well' | '/measurements' | '/stations', ...args: RequestArgs) {
  return send(path,...args);
}

export async function stationData<T>(route:'coverage'|'series'|'history',signal:AbortSignal,window?:{from:string;to:string}):Promise<T[]> {
  const params = window ? '?' + new URLSearchParams({from:window.from,to:window.to}) : '';
  const response = await send('/stations/'+route+params,'GET',null,undefined,signal);
  if (!response.ok) throw new Error('Stationen nicht verfügbar');
  const data = await response.json();
  if (!Array.isArray(data.stations)) throw new Error('Ungültige Stationsdaten');
  return data.stations;
}
