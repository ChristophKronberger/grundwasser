<script lang="ts">
  import { readings, sorted, measure, dateLabel } from '$lib/demo';
</script>
<svelte:head><title>Messungen | Pegel</title></svelte:head>
<div class="stack">
  <div><h1>Messungen</h1><p class="muted">Historische Lichtlotmessungen</p></div>
  <section class="card">
    {#each sorted(readings).reverse() as row}
      <article class="entry">
        <div><strong>{dateLabel(row.date)}</strong><p class="muted">{row.time} Uhr</p></div>
        <div><p class="muted">Abstich</p><strong>{measure(row.depth,'m')}</strong></div>
        <div><p class="muted">Wassersäule</p><strong>{measure(row.water,'cm',row.estimated)}</strong></div>
      </article>
    {/each}
  </section>
</div>
<style>
  .entry { display:grid; grid-template-columns:1.1fr .8fr 1fr; gap:10px; padding:16px 0; border-bottom:1px solid var(--line); font-size:.9rem; }
  .entry:last-child { border:0; }
  .entry .muted { font-size:.78rem; }
</style>
