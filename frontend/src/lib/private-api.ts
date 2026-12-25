import { fetchAuthSession } from 'aws-amplify/auth';

export async function privateRequest(path: '/well' | '/measurements' | '/stations', method: 'GET' | 'PUT', snapshot?: {etag: string} | null, body?: string, signal?: AbortSignal) {
  const url = import.meta.env.PUBLIC_WELL_API_URL ?? '';
  if (!/^https:\/\/[a-z0-9]+\.execute-api\.eu-north-1\.amazonaws\.com\/?$/.test(url)) {
    throw new Error('PROFILE_UNAVAILABLE');
  }
  const { tokens } = await fetchAuthSession();
  if (!tokens?.accessToken) throw new Error('ACCESS_DENIED');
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
