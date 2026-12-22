<script lang="ts">
  import { readings, summary, selectRange } from '$lib/demo';
  import WellSummary from '$lib/components/WellSummary.svelte';
  import Well from '$lib/components/Well.svelte';
  import Trend from '$lib/components/Trend.svelte';
  import { ArrowRight } from 'lucide-svelte';
  const { latest, change } = summary(readings);
</script>
<svelte:head><title>Übersicht | Pegel</title></svelte:head>
<div class="stack">
  <div><h1>Mein Brunnen</h1><p class="muted">Letzter dokumentierter Wasserstand</p></div>
  {#if latest}
    <div class="grid-layout">
      <WellSummary {latest} {change}/>
      <Well reading={latest}/>
    </div>
  {/if}
  <section class="card"><div class="flex items-center justify-between gap-2"><h2>Verlauf · 30 Tage</h2><a class="flex items-center gap-1 min-h-11" href="/analyse/">Analyse <ArrowRight size={16}/></a></div><Trend rows={selectRange(readings,'30')}/></section>
</div>
