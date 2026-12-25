<script lang="ts">
  import type { MeasurementRow } from '../measurements/types';
  import { formatCm, dateLabel, explanation } from '../measurements/format';
  import { readingAge } from '../measurements/dates';
  import { onMount } from 'svelte';
  import type {Snippet} from 'svelte';
  type Summary=Omit<MeasurementRow,'depthM'|'suctionCoverCm'>;
  let { latest,forecast=false,children }: { latest:Summary;forecast?:boolean;children?:Snippet } = $props();
  const display=(m:Summary['usableCm'])=>forecast && m?'≈ '+formatCm({...m,estimated:false}):formatCm(m);
  let now = $state(new Date());
  onMount(() => {
    const timer = setInterval(() => now = new Date(), 60000);
    return () => clearInterval(timer);
  });
</script>
<section class={['card hero summary',{forecast}]} aria-label={forecast?'Geschätzte Wassersäule':'Manuelle Wassersäule'}>
  <p class="heading">{forecast?'Geschätzter Pegel':'Letzte manuelle Messung'}</p>
  <p>{dateLabel(latest.date)} · {latest.time} · {readingAge(latest.date,now)}</p>
  <div class={["value", {small: !latest.usableCm || (!forecast && latest.usableCm.estimated)}]}>{display(latest.usableCm)}</div>
  <strong>Nutzbare Wassersäule</strong>
  <p class="muted">Über der Saugstelle</p>
  {#if latest.reasonCode}<p>{explanation(latest.reasonCode)}</p>{/if}
  {#if latest.changeCm}
    <p class="delta">{latest.changeCm.min > 0 && !latest.changeCm.estimated ? '+' : ''}{display(latest.changeCm)} {forecast?'zur vorherigen Schätzung':'zur Vormessung'}</p>
  {/if}
  <div class="metrics">
    <div><p class="muted">Gesamte Wassersäule</p><strong>{display(latest.waterCm)}</strong></div>
    <div><p class="muted">Über Pumpenoberkante</p><strong>{display(latest.pumpCoverCm)}</strong></div>
  </div>
  {@render children?.()}
</section>
<style>
  .hero {--tone:var(--accent);background:color-mix(in srgb,var(--tone) 4%,var(--surface));border-top:3px solid var(--tone);display:flex;flex-direction:column;justify-content:center;overflow-wrap:anywhere}
  .forecast{--tone:var(--water)}
  .heading{color:var(--tone);font-weight:650}
  .value {font-size:clamp(2.4rem,4vw,4rem);font-weight:735;letter-spacing:-.055em;line-height:1.2;color:var(--tone);margin-top:1rem}
  .small {font-size:clamp(1.7rem,4vw,2.6rem)}
  .delta {color:var(--tone);margin-top:1rem;font-weight:600}
  .metrics {display:grid;grid-template-columns:1fr 1fr;gap:14px;border-top:1px solid var(--line);padding-top:20px;margin-top:20px}
</style>
