<script lang="ts">
  import Loading from '$lib/components/Loading.svelte';
  import Estimate from '$lib/components/Estimate.svelte';
  import Measurements from '$lib/components/Measurements.svelte';
  import WellSummary from '$lib/components/WellSummary.svelte';
  import Well from '$lib/components/Well.svelte';
  import MeasurementPoints from '$lib/components/MeasurementPoints.svelte';
</script>
<svelte:head><title>Übersicht | Pegel</title></svelte:head>
<div class="stack">
  <h1>Mein Brunnen</h1>
  <div><a class="primary" href="/messungen/#neu">+ Messung</a></div>
  <Measurements>
    {#snippet loading()}
      <div class="cards">
        <Loading label="Messungen werden geladen …"/>
        <Loading kind="shaft" label="Brunnenquerschnitt wird geladen …"/>
        <Loading label="Schätzung wird berechnet …"/>
      </div>
    {/snippet}
    {#snippet children(rows)}
      {#if rows.length}
        <div class="cards">
          <WellSummary latest={rows[0]}/>
          <Well reading={rows[0]}/>
          {#if rows.length>=5}<Estimate {rows}/>{/if}
        </div>
        <MeasurementPoints {rows}/>
      {:else}
        <p class="card">Noch keine Messungen. Erfasse deinen ersten Abstich.</p>
      {/if}
    {/snippet}
  </Measurements>
</div>
<style>
  .cards{display:grid;gap:18px;grid-template-columns:minmax(0,1fr)}
  @media(min-width:1100px){.cards{grid-template-columns:repeat(3,minmax(0,1fr))}}
</style>
