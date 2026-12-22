<script lang="ts">
  import { stations, measure, timestampLabel } from '$lib/demo';
  import { MapPin } from 'lucide-svelte';
</script>
<svelte:head><title>Messstellen | Pegel</title></svelte:head>
<div class="stack"><div><h1>Messstellen</h1><p class="muted">Öffentliche Grundwasserreihen · Beispielansicht</p></div>
<div class="grid-layout">
  {#each stations as station}
    <article class="card"><h2 class="flex gap-2 items-center"><MapPin size={20}/>{station.name}</h2><p class="text-3xl font-semibold">{measure(station.value,station.unit)}</p><p class="muted mt-2">{timestampLabel(station.timestamp)}</p></article>
  {/each}
</div></div>
