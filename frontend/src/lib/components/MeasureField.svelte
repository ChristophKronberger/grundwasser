<script lang="ts">
  import type { MeasureInput } from '$lib/well-profile';
  let { label, name, input = $bindable(), error, required = false }: {
    label: string; name: string; input: MeasureInput; error?: string; required?: boolean;
  } = $props();
</script>

<fieldset class="measure">
  <legend>{label}{required ? ' *' : ''}</legend>
  <label for={name + '-mode'}>Genauigkeit</label>
  <select id={name + '-mode'} class="control" bind:value={input.mode}>
    <option value="unknown">Unbekannt</option>
    <option value="gemessen">Gemessen</option>
    <option value="geschaetzt">Geschätzt</option>
    <option value="range">Geschätzter Bereich</option>
  </select>
  {#if input.mode !== 'unknown'}
    <label for={name + '-value'}>{input.mode === 'range' ? 'Von (m)' : 'Wert (m)'}</label>
    <input id={name + '-value'} class="control" inputmode="decimal" bind:value={input.value}
      aria-invalid={!!error} aria-describedby={error ? name + '-error' : undefined} />
    {#if input.mode === 'range'}
      <label for={name + '-max'}>Bis (m)</label>
      <input id={name + '-max'} class="control" inputmode="decimal" bind:value={input.max}
        aria-invalid={!!error} aria-describedby={error ? name + '-error' : undefined} />
    {/if}
  {/if}
  {#if error}<p role="alert" id={name + '-error'}>{error}</p>{/if}
</fieldset>

<style>
  .measure { display:grid; gap:6px; border:1px solid var(--line); border-radius:12px; padding:12px; min-width:0; }
  legend {font-weight:650; padding:0 6px;}
  label {font-size:.875rem; color:var(--muted);}
  p {color:var(--text); font-weight:600;}
</style>
