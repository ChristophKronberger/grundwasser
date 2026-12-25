<script lang="ts">
  import { onMount,flushSync } from 'svelte';
  import ToggleGroup from '$lib/components/ui/ToggleGroup.svelte';
  import Trend from '$lib/components/Trend.svelte';
  import { stationData } from '$lib/private-api';
  import { createMeasurements } from '$lib/measurements/store';
  import { bounds,extent,manual,type Range,type Coverage } from '$lib/analysis/model';
  import { loader,type Result,type Source } from '$lib/analysis/load';

  const readings=createMeasurements();
  const options=[{value:'30', label:'30 Tage'}, {value:'year',label:'1 Jahr'}, {value:'all',label:'Gesamt'}] as const;
  const sources=['series','history'] as const;
  const names={series:'OÖ · Grundwasserstand',history:'eHYD · Monatsmittel'};
  const empty=():Result=>({loading:false,plots:[],failed:false});
  let range:Range=$state('year');
  let coverage=$state<Coverage[]>([]);
  let status=$state<'loading'|'ready'|'error'>('loading');
  let results=$state<Record<Source,Result>>({series:empty(),history:empty()});
  let retry=$state({series:0,history:0});
  let period=$derived(bounds([...$readings.rows.map(r=>r.date),...extent(coverage,'series'),...extent(coverage,'history')],range));
  let own=$derived(period?manual($readings.rows,period):[]);
  let load=loader();
  let controller:AbortController|undefined;
  async function getCoverage(){
    controller?.abort();
    const active=controller=new AbortController();
    status='loading';
    try {
      const rows=await stationData<Coverage>('coverage',active.signal);
      if(active.signal.aborted)return;
      coverage=rows;
      status='ready';
    } catch { if(!active.signal.aborted)status='error'; }
  }
  for(const source of sources) {
    $effect(()=>{
      void retry[source];
      if(status!=='ready'||!period){results[source]=empty();return;}
      const active=new AbortController();
      results[source]={...empty(),loading:true};
      void load(source,coverage,range,period,active.signal).then(result=>{
        if(!active.signal.aborted)results[source]=result;
      }).catch(()=>{if(!active.signal.aborted)results[source]={...empty(),failed:true};});
      return ()=>active.abort();
    });
  }
  onMount(()=>{
    const start=()=>{void readings.load();void getCoverage();};
    function clear(){
      controller?.abort();
      readings.clear();
      coverage=[];
      status='loading';
      results={series:empty(),history:empty()};
      load=loader();
    }
    const hide=()=>flushSync(clear);
    const restore=(event:PageTransitionEvent)=>{if(event.persisted)start();};
    window.addEventListener('pagehide',hide);
    window.addEventListener('pageshow',restore);
    start();
    return ()=>{
      clear();
      window.removeEventListener('pagehide',hide);
      window.removeEventListener('pageshow',restore);
    };
  });
</script>
<svelte:head><title>Analyse | Pegel</title></svelte:head>
<div class="stack">
  <div><h1>Analyse</h1><p class="muted">Gemeinsamer Zeitraum · getrennte Höhenskalen</p></div>
  <ToggleGroup value={range} {options} onChange={(v)=>{if(options.some(o=>o.value===v))range=v as Range;}}/>
  {#if $readings.status==='loading'}
    <p role="status">Messungen werden geladen …</p>
  {:else if $readings.status!=='ready'}
    <p role="alert">Messungen konnten nicht geladen werden. <button class="control" onclick={()=>readings.load()}>Erneut laden</button></p>
  {:else if !own.length || !period}
    <p class="card">Keine manuellen Messungen im Zeitraum.</p>
  {:else}
    <Trend plot={{title:'Nutzbare Wassersäule',unit:'cm',points:own}} {period}/>
  {/if}
  {#if status==='loading'}
    <p role="status">Messstellen werden geladen …</p>
  {:else if status==='error'}
    <p role="alert">Messstellen konnten nicht geladen werden. <button class="control" onclick={getCoverage}>Erneut laden</button></p>
  {:else}
    {#each sources as source}
      {#if results[source].loading}
        <p role="status">{names[source]} wird geladen …</p>
      {:else}
        {#if results[source].failed}
          <p role="alert">{names[source]} konnte nicht vollständig geladen werden.
            <button class="control" onclick={()=>retry[source]++}>Erneut laden</button></p>
        {:else if !results[source].plots.length}
          <p class="muted">{names[source]} · Keine Werte im Zeitraum.</p>
        {/if}
        {#if period}
          {#each results[source].plots as plot (plot.title)}<Trend {plot} {period}/>{/each}
        {/if}
      {/if}
    {/each}
    {#if results.series.plots.length}
      <p class="muted">Land Oberösterreich · Hydrographischer Dienst ·
        <a href="https://www.data.gv.at/katalog/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d">Grundwasserstand</a> ·
        <a href="https://creativecommons.org/licenses/by/4.0/deed.de">CC BY 4.0</a><br/>
        Ungeprüfte Werte. Stunden in Wiener Ortszeit, Tagesmittel aus belegten Stunden in fester MEZ.</p>
    {/if}
    {#if results.history.plots.length}<p class="muted">Hydrographie Österreich · eHYD · veröffentlichte Monatsmittel zur privaten Nutzung.</p>{/if}
  {/if}
</div>
<style>
  .stack{grid-template-columns:minmax(0,1fr)}
  a{text-decoration:underline}
</style>
