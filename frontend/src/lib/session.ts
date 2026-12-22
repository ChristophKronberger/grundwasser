import { writable } from 'svelte/store';
import { Amplify } from 'aws-amplify';
import { fetchAuthSession, signOut } from 'aws-amplify/auth';

export const session = writable<'checking' | 'open' | 'login' | 'error' | 'config'>('checking');
// Amplify clears tokens for these permanent failures but can still throw.
const invalidSession = new Set([
  'NotAuthorizedException', 'TokenRevokedException', 'UserNotFoundException',
  'PasswordResetRequiredException', 'UserNotConfirmedException', 'RefreshTokenReuseException'
]);

let timer: number | undefined;
let revision = 0;
let leaving = false;

export async function checkSession() {
  if (leaving) return;
  const current = ++revision;
  clearTimeout(timer);
  try {
    const { tokens } = await fetchAuthSession();
    if (current !== revision) return;
    const remaining = Number(tokens?.accessToken.payload.exp) * 1000 - Date.now();
    if (!tokens || !(remaining > 0)) {
      session.set('login');
      return;
    }
    session.set('open');
    timer = window.setTimeout(() => {
      session.set('checking');
      void checkSession();
    }, remaining);
  } catch (error) {
    if (current !== revision) return;
    session.set(error instanceof Error && invalidSession.has(error.name) ? 'login' : 'error');
  }
}

export function startSession() {
  const userPoolId = import.meta.env.PUBLIC_POOL_ID;
  const userPoolClientId = import.meta.env.PUBLIC_CLIENT_ID;
  if (!/^eu-north-1_[a-zA-Z0-9]+$/.test(userPoolId ?? '') || !userPoolClientId) {
    session.set('config');
    return;
  }
  Amplify.configure({ Auth: { Cognito: { userPoolId, userPoolClientId } } });
  void checkSession();
  const resume = () => { if (!document.hidden) void checkSession(); };
  const restore = (event: PageTransitionEvent) => { if (event.persisted) resume(); };
  window.addEventListener('focus', resume);
  window.addEventListener('pageshow', restore);
  window.addEventListener('storage', resume);
  document.addEventListener('visibilitychange', resume);
  return () => {
    ++revision;
    clearTimeout(timer);
    window.removeEventListener('focus', resume);
    window.removeEventListener('pageshow', restore);
    window.removeEventListener('storage', resume);
    document.removeEventListener('visibilitychange', resume);
  };
}

export async function logout() {
  leaving = true;
  ++revision;
  clearTimeout(timer);
  session.set('checking');
  try {
    await signOut();
    session.set('login');
  } catch {
    session.set('error');
  } finally {
    leaving = false;
  }
}
