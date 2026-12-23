<script lang="ts">
  import Measurements from '$lib/components/Measurements.svelte';
  import WellSummary from '$lib/components/WellSummary.svelte';
  import Well from '$lib/components/Well.svelte';
  import MeasurementPoints from '$lib/components/MeasurementPoints.svelte';
</script>
<svelte:head><title>Übersicht | Pegel</title></svelte:head>
<div class="stack">
  <h1>Mein Brunnen</h1>
  <Measurements>
    {#snippet children(rows)}
      <div><a class="primary" href="/messungen/#neu">+ Messung</a></div>
      {#if rows.length}
        <div class="grid-layout">
          <WellSummary latest={rows[0]}/>
          <Well reading={rows[0]}/>
        </div>
        <MeasurementPoints {rows}/>
      {:else}
        <p class="card">Noch keine Messungen. Erfasse deinen ersten Abstich.</p>
      {/if}
    {/snippet}
  </Measurements>
</div>
