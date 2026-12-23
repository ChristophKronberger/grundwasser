<script lang="ts">
  import { flushSync, onMount } from 'svelte';
  import { logout } from '$lib/session';
  import MeasureField from '$lib/components/MeasureField.svelte';
  import { readProfile, saveProfile, measureInput, parseMeasure, formatMeasure, ProfileError,
    type Snapshot, type Phase, type Action } from '$lib/well-profile';

  let snapshot = $state<Snapshot>(null);
  let status = $state<'loading' | 'ready' | 'unavailable'>('loading');
  let action = $state<Action | null>(null);
  let saving = $state(false);
  let conflict = $state(false);
  let message = $state('');
  let field = $state('');
  let fieldError = $state('');
  let draft = $state(newDraft());
  let active = true;
  let controller: AbortController | undefined;

  function newDraft(phase?: Phase) {
    return {
      gueltigAb: phase?.gueltigAb ?? '', grund: phase?.grund ?? '', bauart: phase?.bauart ?? '',
      material: phase?.material ?? '', messpunktBeschreibung: phase?.messpunktBeschreibung ?? '',
      tiefe: measureInput(phase?.tiefe), pumpenoberkante: measureInput(phase?.pumpenoberkante),
      ansaugkante: measureInput(phase?.ansaugkante), innendurchmesser: measureInput(phase?.innendurchmesser)
    };
  }

  function start(next: Action, phase?: Phase) {
    action = next;
    draft = newDraft(phase);
    if (next === 'add') { draft.gueltigAb = ''; draft.grund = ''; }
    conflict = false;
    message = '';
    field = '';
    fieldError = '';
  }

  function reset() {
    controller?.abort();
    snapshot = null;
    action = null;
    draft = newDraft();
    message = '';
    field = '';
    fieldError = '';
    conflict = false;
    saving = false;
    status = 'loading';
  }

  async function load() {
    reset();
    const request = new AbortController();
    controller = request;
    try {
      const loaded = await readProfile(request.signal);
      if (!active || request.signal.aborted) return;
      snapshot = loaded;
      status = 'ready';
      if (!loaded) start('create');
    } catch (error) {
      if (!active || request.signal.aborted) return;
      status = 'unavailable';
      message = error instanceof ProfileError && error.code === 'ACCESS_DENIED'
        ? 'Kein Zugriff auf das private Brunnenprofil.' : 'Das Brunnenprofil konnte nicht geladen werden.';
    }
  }

  onMount(() => {
    void load();
    const hide = () => flushSync(reset);
    const show = (event: PageTransitionEvent) => { if (event.persisted) void load(); };
    window.addEventListener('pagehide', hide);
    window.addEventListener('pageshow', show);
    return () => {
      active = false;
      reset();
      window.removeEventListener('pagehide', hide);
      window.removeEventListener('pageshow', show);
    };
  });

  function validate(): Phase {
    for (const key of ['gueltigAb', 'grund', 'bauart', 'messpunktBeschreibung'] as const) {
      if (!draft[key].trim()) throw new ProfileError('MISSING_FIELD', key);
    }
    const tiefe = parseMeasure(draft.tiefe, 'tiefe', true, true)!;
    return {
      gueltigAb: draft.gueltigAb, grund: draft.grund, bauart: draft.bauart,
      material: draft.material || undefined, messpunktBeschreibung: draft.messpunktBeschreibung,
      tiefe, pumpenoberkante: parseMeasure(draft.pumpenoberkante, 'pumpenoberkante'),
      ansaugkante: parseMeasure(draft.ansaugkante, 'ansaugkante'),
      innendurchmesser: parseMeasure(draft.innendurchmesser, 'innendurchmesser', false, true)
    };
  }

  const fieldMessages: Record<string, string> = {
    MISSING_FIELD: 'Bitte eine Angabe machen.',
    INVALID_NUMBER: 'Bitte eine Zahl in Metern eingeben.',
    INVALID_RANGE: 'Der untere Wert darf den oberen Wert nicht überschreiten.',
    INVALID_POSITIVE: 'Der Wert muss größer als null sein.',
    INVALID_ORDER: 'Diese Position liegt außerhalb der zulässigen Tiefe.',
    INVALID_DATE: 'Bitte ein gültiges Datum eingeben.',
    INVALID_TYPE: 'Bitte die Eingabe prüfen.',
    INCOMPLETE_RANGE: 'Bitte beide Bereichsgrenzen eingeben.'
  };

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (!action || saving || conflict) return;
    field = ''; fieldError = ''; message = '';
    const request = new AbortController();
    controller = request;
    try {
      const phase = validate();
      saving = true;
      await saveProfile(snapshot, action, phase, request.signal);
      if (active && !request.signal.aborted) await load();
    } catch (error) {
      if (!active || request.signal.aborted) return;
      if (error instanceof ProfileError && ['CONFLICT', 'DUPLICATE_DATE'].includes(error.code)) {
        conflict = true;
        message = error.code === 'DUPLICATE_DATE'
          ? 'Für dieses Startdatum gibt es bereits eine Bauphase.'
          : 'Das Profil wurde inzwischen geändert.';
      } else if (error instanceof ProfileError && error.field) {
        field = error.field.split('.')[0];
        fieldError = fieldMessages[error.code] ?? 'Bitte die Eingabe prüfen.';
      } else {
        message = 'Speichern fehlgeschlagen. Bitte erneut versuchen.';
      }
    } finally {
      if (active && !request.signal.aborted) saving = false;
    }
  }
  const phaseFields = {gueltigAb:'Gültig ab', grund:'Grund', bauart:'Bauart', material:'Material', messpunktBeschreibung:'Messpunktbeschreibung'};
  const phaseNames = Object.keys(phaseFields) as (keyof typeof phaseFields)[];
  const labels = { tiefe: 'Tiefe', pumpenoberkante: 'Pumpenoberkante', ansaugkante: 'Oberkante der Saugstelle',
    innendurchmesser: 'Innendurchmesser' };
  const measureNames = Object.keys(labels) as (keyof typeof labels)[];
</script>

<svelte:head><title>Mein Brunnen | Pegel</title></svelte:head>
<div class="stack">
  <div><a class="muted" href="/einstellungen/">← Einstellungen</a><h1>Mein Brunnen</h1></div>
  {#if status === 'loading'}
    <p role="status">Brunnenprofil wird geladen …</p>
  {:else if status === 'unavailable'}
    <section class="card"><p role="alert">{message}</p><button class="control mt-4" onclick={load}>Erneut versuchen</button></section>
  {:else}
    {#if snapshot}
      <section class="card">
        <h2>Bauphasen</h2>
        {#if !snapshot.profile.aktuellGueltigAb}<p class="muted mb-4">Heute ist noch keine Bauphase gültig.</p>{/if}
        <div class="stack">
          {#each snapshot.profile.zustaende as phase (phase.gueltigAb)}
            <article class="phase">
              <h3>Ab {phase.gueltigAb}</h3>
              {#if phase.gueltigAb === snapshot.profile.aktuellGueltigAb}<p class="current">Aktuell gültig</p>{/if}
              <p>{phase.bauart} {phase.material ?? ''}</p>
              <p class="muted">{phase.messpunktBeschreibung}</p>
              <p class="muted">{phase.grund}</p>
              <dl>{#each Object.entries(labels) as [key, label]}
                <dt>{label}</dt><dd>{formatMeasure(phase[key as keyof typeof labels])}</dd>
              {/each}</dl>
              <button class="control" disabled={saving || conflict} onclick={() => start('correct', phase)}>Angaben korrigieren</button>
            </article>
          {/each}
        </div>
        <button class="control mt-4" disabled={saving || conflict}
          onclick={() => start('add', snapshot?.profile.zustaende.find(p => p.gueltigAb === snapshot?.profile.aktuellGueltigAb) ?? snapshot?.profile.zustaende.at(-1))}>Bauphase hinzufügen</button>
      </section>
    {/if}
    {#if action}
      <section class="card">
        <h2>{action === 'create' ? 'Brunnenprofil anlegen' : action === 'add' ? 'Bauphase hinzufügen' : 'Angaben korrigieren'}</h2>
        <form class="stack" onsubmit={save}>
          <fieldset disabled={saving || conflict} class="stack">
            {#each phaseNames as name}
              <div class="input">
                <label for={name}>{phaseFields[name]}{name === 'material' ? '' : ' *'}</label>
                <input class="control" id={name} type={name === 'gueltigAb' ? 'date' : 'text'}
                  bind:value={draft[name]} readonly={name === 'gueltigAb' && action === 'correct'}
                  aria-invalid={field === name} aria-describedby={field === name ? 'field-' + name : undefined} />
                {#if field === name}<p role="alert" id={'field-' + name}>{fieldError}</p>{/if}
              </div>
            {/each}
            <div class="measures">
              {#each measureNames as name}
                <MeasureField label={labels[name]} {name} bind:input={draft[name]} required={name === 'tiefe'} error={field === name ? fieldError : undefined} />
              {/each}
            </div>
          </fieldset>
          {#if message}<p role="alert">{message}</p>{/if}
          {#if conflict}
            <button type="button" class="control" onclick={load}>Profil neu laden und Entwurf verwerfen</button>
          {:else}
            <div class="actions">
              <button class="control primary" type="submit" disabled={saving}>{saving ? 'Speichert …' : 'Speichern'}</button>
              {#if snapshot}<button class="control" type="button" disabled={saving} onclick={() => { action = null; draft = newDraft(); }}>Abbrechen</button>{/if}
            </div>
          {/if}
        </form>
      </section>
    {/if}
  {/if}
  <button class="control justify-self-start" onclick={logout}>Abmelden</button>
</div>

<style>
  .phase { border-top: 1px solid var(--line); padding-top: 14px; }
  h3 { font-weight: 700; font-size: 1.1rem; }
  .current { color: var(--accent); font-weight: 650; }
  dl { display:grid; grid-template-columns: 1fr auto; gap: 6px 12px; margin: 12px 0; }
  dt { color: var(--muted); } dd { font-weight: 600; }
  .input {display:grid; gap:5px;}
  label {font-weight:600}
  .measures {display:grid; gap:12px;}
  .actions {display:flex; gap:10px; flex-wrap:wrap;}
  .primary {background:var(--accent); color:var(--surface); font-weight:650;}
  button:disabled {opacity:.55;}
  @media(min-width:1000px) {.measures {grid-template-columns:1fr 1fr;}}
</style>
