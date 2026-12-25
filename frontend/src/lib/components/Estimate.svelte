<script lang="ts">
  import {stationData} from '../private-api';
  import {readProfile} from '../well-profile';
  import type {MeasurementRow} from '../measurements/types';
  import {bounds,extent,type Coverage} from '../analysis/model';
  import {estimate,estimatedSummary} from '../analysis/estimate';
  import {loader} from '../analysis/load';
  import type {Snippet} from 'svelte';
  import type {Phase} from '../well-profile';
  import WellSummary from './WellSummary.svelte';
  import Loading from './Loading.svelte';
  let phase=$state<Phase>();
  let busy=$state(true);

  let {rows,children,enabled=true,coverage,load=loader()}:{
    rows:MeasurementRow[];children?:Snippet<[ReturnType<typeof estimate>,boolean]>;enabled?:boolean;
    coverage?:Coverage[];load?:ReturnType<typeof loader>
  }=$props();
  let model=$state<ReturnType<typeof estimate>>();
  let station=$state('');
  let message=$state('');
  $effect(()=>{
    const active=new AbortController();
    const readings=rows, edges=coverage, fetchSeries=load;
    model=undefined;
    message='';
    phase=undefined;
    busy=enabled;
    if(!enabled)return;
    async function run(){
      const signal=active.signal;
      const publicRows=readings.every(r=>typeof r.currentPhase==='boolean');
      const [snapshot,stations]=await Promise.all([
        publicRows?null:readProfile(signal),edges??stationData<Coverage>('coverage',signal)
      ]);
      const since=publicRows?readings.filter(r=>r.currentPhase).map(r=>r.date).sort()[0]:snapshot?.profile.aktuellGueltigAb;
      if(signal.aborted)return;
      if(!since || readings.filter(r=>r.date>=since).length<5)return;
      if(signal.aborted || stations.length!==1)return;
      const period=bounds(extent(stations,'series'),'year');
      if(!period)return;
      if(!children && period.from<since)period.from=since;
      const result=await fetchSeries('series',stations,'year',period,signal);
      if(signal.aborted)return;
      if(result.failed)throw new Error("series");
      if(result.plots.length!==1)return;
      phase=snapshot?.profile.zustaende.find(p=>p.gueltigAb===since);
      station=stations[0].id;
      if(result.plots[0].title!=='OÖ · '+station)return;
      model=estimate(readings,result.plots[0].points,since);
    }
    void run().then(()=>{
      if(!active.signal.aborted)message='Schätzung benötigt eine Station und fünf passende Messtage der aktuellen Bauphase im letzten Stationsjahr.';
    }).catch(()=>{if(!active.signal.aborted)message='Schätzung derzeit nicht verfügbar.';}).finally(()=>{if(!active.signal.aborted)busy=false;});
    return ()=>active.abort();
  });
</script>
{#if children}
  {@render children(model,busy)}
  {#if model}
    <details class="muted"><summary>{model.count} Vergleichstage · Abweichung im Median {model.typical.toLocaleString('de-AT')} cm, maximal {model.worst} cm</summary>
      Die Schätzung addiert zum Stationsstand in cm die mittlere Differenz (Median) aus positiven, exakten Lichtlotwerten und vollständigen oder veröffentlichten Tageswerten derselben Tage im letzten Stationsjahr der aktuellen Bauphase. Die absoluten Abweichungen stammen aus diesen Vergleichstagen.
    </details>
  {:else if message}<p class="muted">{message}</p>{/if}
{:else if model}
  <WellSummary latest={estimatedSummary(model,phase,rows)} forecast>
    <p class="muted source">Land OÖ · Station {station}</p>
    <a href="/analyse/">Mit {model.count} Messungen vergleichen →</a>
  </WellSummary>
{:else if busy}
  <Loading label="Schätzung wird berechnet …"/>
{:else}
  <p class="card summary muted">{message}</p>
{/if}
<style>
  .source{margin-top:12px}
  summary,a{cursor:pointer;text-decoration:underline}
  a{color:var(--water)}
</style>
