<script lang="ts">
  import { Waves } from 'lucide-svelte';
  import { signIn, confirmSignIn, resetPassword, confirmResetPassword } from 'aws-amplify/auth';
  import { checkSession } from './session';

  const headings = {
    login: 'Anmelden', first: 'Passwort festlegen',
    request: 'Code anfordern', reset: 'Passwort ändern'
  };
  let step = $state<keyof typeof headings>('login');
  let email = $state('');
  let password = $state('');
  let code = $state('');
  let busy = $state(false);
  let error = $state(false);
  let notice = $state('');

  function show(next: keyof typeof headings, message = '') {
    step = next;
    error = false;
    password = code = '';
    notice = message;
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy) return;
    busy = true;
    notice = '';
    error = false;
    const username = email.trim();
    try {
      if (step === 'request') {
        await resetPassword({ username });
        show('reset', 'Falls ein Konto vorhanden ist, erhältst du einen Code per E-Mail.');
      } else if (step === 'reset') {
        await confirmResetPassword({ username, confirmationCode: code.trim(), newPassword: password });
        show('login', 'Passwort geändert. Melde dich jetzt an.');
      } else {
        const result = step === 'first'
          ? await confirmSignIn({ challengeResponse: password })
          : await signIn({ username, password });
        if (result.isSignedIn) await checkSession();
        else if (result.nextStep.signInStep === 'CONFIRM_SIGN_IN_WITH_NEW_PASSWORD_REQUIRED')
          show('first', 'Wähle ein persönliches Passwort für dein Konto.');
        else if (result.nextStep.signInStep === 'RESET_PASSWORD') show('request');
        else error = true;
      }
    } catch {
      error = true;
    } finally {
      password = '';
      busy = false;
    }
  }
</script>

<form class="card" onsubmit={submit}>
  <div class="brand"><Waves size={26} /> Pegel</div>
  <h1>{headings[step]}</h1>
  {#if notice}<p class="muted" role="status">{notice}</p>{/if}
  {#if step === 'login' || step === 'request'}
    <label>E-Mail<input type="email" autocomplete="username" required bind:value={email} /></label>
  {/if}
  {#if step === 'reset'}
    <label>Bestätigungscode<input inputmode="numeric" autocomplete="one-time-code" required bind:value={code} /></label>
  {/if}
  {#if step !== 'request'}
    <label>{step === 'login' ? 'Passwort' : 'Neues Passwort'}
      <input type="password" autocomplete={step === 'login' ? 'current-password' : 'new-password'}
        required minlength={step === 'login' ? 1 : 12} bind:value={password} />
    </label>
    {#if step !== 'login'}<p class="muted">Mindestens 12 Zeichen mit Groß- und Kleinbuchstaben, Zahl und Sonderzeichen.</p>{/if}
  {/if}
  {#if error}<p role="alert">Das hat nicht geklappt. Prüfe deine Eingaben und die Verbindung und versuche es erneut.</p>{/if}
  <button type="submit" disabled={busy}>{busy ? 'Bitte warten …' : headings[step]}</button>
  <button type="button" disabled={busy} onclick={() => show(step === 'login' ? 'request' : 'login')}>
    {step === 'login' ? 'Passwort vergessen?' : 'Zurück zur Anmeldung'}
  </button>
</form>

<style>
  form { width:min(100%,25rem); display:grid; gap:1rem; box-shadow:0 12px 40px #0637370b; }
  .brand { display:flex; align-items:center; gap:.55rem; font-size:1.2rem; font-weight:700; color:var(--accent); }
  label { display:grid; gap:.4rem; font-weight:550; }
  input,button { border-radius:12px; min-height:48px; }
  input { min-width:0; width:100%; padding:.75rem; border:1px solid var(--muted); font-weight:400; }
  button { color:var(--accent); font-weight:600; }
  button[type=submit] { background:var(--accent); color:var(--surface); }
  button:disabled { opacity:.65; }
</style>
