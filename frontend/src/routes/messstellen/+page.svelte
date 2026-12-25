<script lang="ts">
  import { onMount } from 'svelte';
  import { MapPin } from 'lucide-svelte';
  import { privateRequest } from '$lib/private-api';

  type Station = { id: string; gap: boolean } & (
    { value: number; time: string; updated: string } | { value?: undefined }
  );
  const number = new Intl.NumberFormat('de-AT', { minimumFractionDigits: 2, maximumFractionDigits: 3 });
  const timestamp = new Intl.DateTimeFormat('de-AT', {
    day:'2-digit', month:'2-digit', year:'numeric', hour:'2-digit', minute:'2-digit', timeZone:'Europe/Vienna'
  });
  let rows = $state<Station[]>([]);
  let loadState = $state<'loading' | 'ready' | 'error'>('loading');
  const controller = new AbortController();

  function valid(row: Station) {
    return row && typeof row.id === 'string' && /^\d{6}$/.test(row.id) && typeof row.gap === 'boolean'
      && (row.value === undefined || (Number.isFinite(row.value)
        && Number.isFinite(Date.parse(row.time)) && Number.isFinite(Date.parse(row.updated))));
  }

  async function load() {
    loadState = 'loading';
    try {
      const response = await privateRequest('/stations', 'GET', null, undefined, controller.signal);
      if (!response.ok) throw new Error();
      const { stations } = await response.json();
      if (!Array.isArray(stations) || !stations.every(valid)
          || new Set(stations.map(row => row.id)).size !== stations.length) throw new Error();
      if (controller.signal.aborted) return;
      rows = stations;
      loadState = 'ready';
    } catch {
      if (!controller.signal.aborted) loadState = 'error';
    }
  }

  onMount(() => {
    void load();
    return () => controller.abort();
  });
</script>

<svelte:head><title>Messstellen | Pegel</title></svelte:head>
<div class="stack">
  <div>
    <h1>Messstellen</h1>
    <p class="muted">Grundwasser in Oberösterreich · Wiener Ortszeit</p>
  </div>
  {#if loadState === 'loading'}
    <p role="status">Messstellen werden geladen …</p>
  {:else if loadState === 'error'}
    <div class="card">
      <p role="alert">Messstellen konnten nicht geladen werden.</p>
      <button class="control mt-3" onclick={load}>Erneut laden</button>
    </div>
  {:else if !rows.length}
    <p class="card">Keine Messstellen ausgewählt.</p>
  {:else}
    <div class="stations">
      {#each rows as row (row.id)}
        <article class="card">
          <h2 class="flex gap-2 items-center"><MapPin size={20}/>Station {row.id}</h2>
          {#if row.value !== undefined}
            <p class="muted">Letzter verfügbarer Stundenwert</p>
            <p class="level">{number.format(row.value)} m</p>
            <time datetime={row.time}>{timestamp.format(new Date(row.time))} Uhr</time>
            {#if row.gap}<p class="gap">Neuere Stunden ohne Messwert</p>{/if}
            <p class="muted mt-3">Abgerufen am {timestamp.format(new Date(row.updated))} Uhr</p>
          {:else}
            <p>Kein Messwert in den letzten 48 gespeicherten Stunden.</p>
          {/if}
        </article>
      {/each}
    </div>
  {/if}
  <footer class="muted">
    <p>Ungeprüfte Daten, zu Stundenmitteln zusammengefasst. Der Höhenbezug ist ungeklärt.</p>
    <p>Quelle: Land Oberösterreich, Hydrographischer Dienst ·
      <a href="https://www.data.gv.at/katalog/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d" rel="noreferrer">Grundwasserstand</a> ·
      <a href="https://creativecommons.org/licenses/by/4.0/deed.de" rel="noreferrer">CC BY 4.0</a></p>
  </footer>
</div>

<style>
  .stations {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,18rem),1fr));gap:18px}
  .level {font-size:2rem;font-weight:700;color:var(--water);font-variant-numeric:tabular-nums}
  .gap {margin-top:.7rem;font-weight:600}
  footer p + p {margin-top:.5rem}
  footer a {text-decoration:underline;text-underline-offset:3px}
</style>
