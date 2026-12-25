<script lang="ts">
  import type { MeasurementRow } from '../measurements/types';
  import { selectRange, defaultPeriod, type Period } from '../measurements/range';
  import { manual } from '../analysis/model';
  import { extentOf } from '../analysis/chart';
  import Trend from './Trend.svelte';

  let {rows}:{rows:MeasurementRow[]}=$props();
  const options = [['7','7 Tage'],['30','30 Tage'],['year','1 Jahr'],['all','Gesamt']] as const;
  let period=$state<Period>(defaultPeriod);
  let windowRows=$derived(selectRange(rows,period));
  let points=$derived(windowRows.length?manual(windowRows,{
    from:windowRows[0].date,to:windowRows[windowRows.length-1].date
  }).filter(p=>p.value!=null):[]);
  let span=$derived(extentOf(points));
</script>
{#snippet filters()}
  <div class="periods">
    {#each options as option}
      <button class="control" aria-pressed={option[0]===period}
        onclick={()=>period=option[0]}>{option[1]}</button>
    {/each}
  </div>
{/snippet}
{#if span}
  <Trend plot={{title:'Nutzbare Wassersäule',unit:'cm',points}} {span} {filters}/>
{:else}
  <section class="card">
    <h2>Nutzbare Wassersäule</h2>
    {@render filters()}
    <p>Für diesen Zeitraum ist keine nutzbare Wassersäule bekannt.</p>
  </section>
{/if}
<style>
  .periods{display:flex;flex-wrap:wrap;gap:5px;margin:12px 0}
  .periods button{padding:5px clamp(6px,1vw,12px);font-size:.875rem}
</style>
