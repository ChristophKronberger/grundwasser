<script lang="ts">
  import {session} from '$lib/session';
  import Measurements from '$lib/components/Measurements.svelte';
  import MeasurementForm from '$lib/components/MeasurementForm.svelte';
  import type { MeasurementRow } from '$lib/measurements/types';
  import { dateLabel, formatCm, explanation } from '$lib/measurements/format';
  import { page } from '$app/state';
  import { replaceState } from '$app/navigation';

  let edit = $state<MeasurementRow | null>(null);
  let adding = $state(page.url.hash === '#neu');
  function close() {
    edit = null;
    adding = false;
    if (page.url.hash) replaceState('/messungen/', {});
  }
</script>
<svelte:window onpagehide={() => { edit = null; adding = false; }} />
<svelte:head><title>Messungen | Pegel</title></svelte:head>
<div class="stack">
  <h1>Messungen</h1>
  <Measurements>
    {#snippet children(rows, data)}
      {#if $session==='open' && (edit || adding)}
        <MeasurementForm initial={edit} cancel={close}
          reload={() => {close(); void data.load();}}
          save={async input => { await data.save(input); close(); }} />
      {:else}
        {#if $session==='open'}<div><button class="primary" onclick={() => adding=true}>+ Messung</button></div>{/if}
        {#each rows as row (row.date)}
          <article class="card">
            <div class="flex items-center justify-between flex-wrap gap-2">
              <strong>{dateLabel(row.date)} · {row.time}</strong>
              {#if $session==='open'}<button class="control" onclick={() => {edit=row; window.scrollTo(0,0);}}>Korrigieren</button>{/if}
            </div>
            <p class="muted">Lichtlot · Abstich {row.depthM.replace('.',',')} m</p>
            <p class="mt-3">Nutzbar <strong>{formatCm(row.usableCm)}</strong></p>
            <p>Gesamte Wassersäule {formatCm(row.waterCm)}</p>
            {#if row.reasonCode}<p class="muted">{explanation(row.reasonCode)}</p>{/if}
          </article>
        {:else}
          <p>Noch keine Messungen.{#if $session==='open'} Erfasse deinen ersten Abstich.{/if}</p>
        {/each}
      {/if}
    {/snippet}
  </Measurements>
</div>
