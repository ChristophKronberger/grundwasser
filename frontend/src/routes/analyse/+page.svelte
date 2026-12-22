<script lang="ts">
  import ToggleGroup from '$lib/components/ui/ToggleGroup.svelte';
  import Trend from '$lib/components/Trend.svelte';
  import { readings, selectRange, type Range } from '$lib/demo';
  let range: Range = $state('year');
  const options = [{value:'30', label:'30 Tage'}, {value:'year',label:'1 Jahr'}, {value:'all',label:'Gesamt'}] as const;
</script>
<svelte:head><title>Analyse | Pegel</title></svelte:head>
<div class="stack"><div><h1>Analyse</h1><p class="muted">Wassersäule im Zeitverlauf</p></div>
<section class="card">
  <h2>Historischer Verlauf</h2>
  <ToggleGroup value={range} {options} onChange={(value)=>{if(options.some(o=>o.value===value)) range=value as Range;}}/>
  <Trend rows={selectRange(readings,range)}/>
</section></div>
