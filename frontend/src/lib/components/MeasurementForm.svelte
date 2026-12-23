<script lang="ts">
  import type { MeasurementRow, MeasurementWrite } from '../measurements/types';
  import { MeasurementError } from '../measurements/api';
  import { parseDepthM } from '../measurements/input';
  import { viennaNow } from '../measurements/dates';
  import { untrack } from 'svelte';

  let { initial, save, cancel, reload }: {
    initial: MeasurementRow | null;
    save: (input: MeasurementWrite) => Promise<void>;
    cancel: () => void;
    reload: () => void;
  } = $props();
  const seed = untrack(() => initial ?? { ...viennaNow(new Date()), depthM:'' });
  let date = $state(seed.date);
  let time = $state(seed.time);
  let depth = $state(seed.depthM.replace('.',','));
  let busy = $state(false);
  let message = $state('');
  let field = $state('');
  let conflict = $state(false);

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy || conflict) return;
    field = message = '';
    const depthM = parseDepthM(depth);
    if (!depthM) {
      field = 'depthM';
      message = 'Bitte gib den Abstich in Metern ein, z. B. 6,25.';
      return;
    }
    busy = true;
    try {
      await save({ mode:initial ? 'correct' : 'create', date, time, depthM });
    } catch (error) {
      message = 'Speichern fehlgeschlagen. Prüfe deine Verbindung und versuche es erneut.';
      if (error instanceof MeasurementError) {
        field = error.field ?? '';
        if (error.status === 412 || error.status === 409) {
          conflict = true;
          message = error.code === 'DUPLICATE_DAY'
            ? 'Für diesen Tag gibt es bereits eine Messung. Wähle in der Liste „Korrigieren“.'
            : 'Der Bestand hat sich geändert. Beim Neuladen wird dein Entwurf verworfen.';
        } else if (error.status === 422) {
          message = field === 'time' ? 'Diese Uhrzeit ist am Messtag in Wien ungültig oder mehrdeutig.'
            : 'Bitte prüfe deine Eingabe.';
        }
      }
    } finally { busy = false; }
  }
</script>

<form class="card stack" onsubmit={submit} autocomplete="off">
  {#snippet hint(name:string)}
    {#if field === name && message && !conflict}
      <span class="hint" id={name+'-error'} role="alert">{message}</span>
    {/if}
  {/snippet}
  <h2>{initial ? 'Messung korrigieren' : 'Neue Messung'}</h2>
  <div class="when">
    <label>Datum<input required class="control" type="date" disabled={!!initial || busy} bind:value={date} aria-describedby={field==='date' && !conflict ? 'date-error' : undefined} aria-invalid={field==='date'} />{@render hint('date')}</label>
    <label>Uhrzeit<input required class="control" type="time" disabled={busy} bind:value={time} aria-describedby={field==='time' && !conflict ? 'time-error' : undefined} aria-invalid={field==='time'} />{@render hint('time')}</label>
  </div>
  <label>Abstich (m)<input required class="control" inputmode="decimal" placeholder="z. B. 6,25" disabled={busy} bind:value={depth} aria-describedby={field==='depthM' && !conflict ? 'depthM-error' : undefined} aria-invalid={field==='depthM'}/>{@render hint('depthM')}</label>
  <p class="muted">Lichtlot · Abstand vom Messpunkt zur Wasseroberfläche · Ortszeit Wien</p>
  {#if message && (conflict || !field)}<p role="alert">{message}</p>{/if}
  <div class="flex flex-wrap gap-2">
    {#if conflict}
      <button type="button" class="primary" onclick={reload}>Entwurf verwerfen und neu laden</button>
    {:else}
      <button class="primary" disabled={busy}>{busy ? 'Speichert …' : 'Messung speichern'}</button>
    {/if}
    <button type="button" class="control" disabled={busy} onclick={cancel}>Abbrechen</button>
  </div>
</form>

<style>
  .hint {font-size:.875rem; font-weight:500}
  .when {display:grid; grid-template-columns:repeat(auto-fit,minmax(min(100%,150px),1fr)); gap:1rem}
  label {display:grid; gap:.35rem; font-weight:600; min-width:0}
  input {min-width:0; width:100%; font-size:1rem}
  [aria-invalid=true] {border-color:currentColor; border-width:2px}
</style>
