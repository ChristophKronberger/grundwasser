<script lang="ts">
  import { flushSync, onMount, type Snippet } from 'svelte';
  import { createMeasurements } from '../measurements/store';
  import type { MeasurementRow } from '../measurements/types';
  const data = createMeasurements();
  let { children,loading }: { loading?:Snippet;  children: Snippet<[MeasurementRow[], typeof data]> } = $props();
  onMount(() => {
    const hide = () => flushSync(data.clear);
    const restore = (e: PageTransitionEvent) => { if (e.persisted) void data.load(); };
    window.addEventListener('pagehide', hide);
    window.addEventListener('pageshow', restore);
    void data.load();
    return () => {
      data.clear();
      window.removeEventListener('pagehide', hide);
      window.removeEventListener('pageshow', restore);
    };
  });
</script>
{#if $data.status === 'ready'}
  {@render children($data.rows, data)}
{:else if $data.status === 'loading'}
  {#if loading}{@render loading()}{:else}<p role="status">Messungen werden geladen …</p>{/if}
{:else}
  <section class="card stack">
    <p role="alert">{$data.status === 'saved-stale' ? 'Gespeichert. Die aktualisierte Liste konnte nicht geladen werden.' : 'Messungen konnten nicht geladen werden.'}</p>
    <button class="control" onclick={() => data.load($data.status === 'saved-stale')}>Erneut laden</button>
  </section>
{/if}
