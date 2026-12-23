<script lang="ts">
  import type { MeasurementRow } from '../measurements/types';
  import { formatCm, dateLabel, explanation } from '../measurements/format';
  import { readingAge } from '../measurements/dates';
  import { onMount } from 'svelte';
  let { latest }: { latest: MeasurementRow } = $props();
  let now = $state(new Date());
  onMount(() => {
    const timer = setInterval(() => now = new Date(), 60000);
    return () => clearInterval(timer);
  });
</script>
<section class="card hero">
  <p class="muted">Letzte manuelle Messung</p>
  <p>{dateLabel(latest.date)} · {latest.time} · {readingAge(latest.date,now)}</p>
  <div class={["value", {small: !latest.usableCm || latest.usableCm.estimated}]}>{formatCm(latest.usableCm)}</div>
  <strong>Nutzbare Wassersäule</strong>
  <p class="muted">Über der Saugstelle</p>
  {#if latest.reasonCode}<p>{explanation(latest.reasonCode)}</p>{/if}
  {#if latest.changeCm}
    <p class="delta">{latest.changeCm.min > 0 && !latest.changeCm.estimated ? '+' : ''}{formatCm(latest.changeCm)} zur Vormessung</p>
  {/if}
  <div class="metrics">
    <div><p class="muted">Gesamte Wassersäule</p><strong>{formatCm(latest.waterCm)}</strong></div>
    <div><p class="muted">Über Pumpenoberkante</p><strong>{formatCm(latest.pumpCoverCm)}</strong></div>
  </div>
</section>
<style>
  .hero {display:flex;flex-direction:column;justify-content:center;overflow-wrap:anywhere}
  .value {font-size:clamp(3rem,7vw,5.6rem);font-weight:735;letter-spacing:-.055em;line-height:1.2;color:var(--accent);margin-top:1rem}
  .small {font-size:clamp(1.7rem,4vw,2.6rem)}
  .delta {color:var(--accent);margin-top:1rem;font-weight:600}
  .metrics {display:grid;grid-template-columns:1fr 1fr;gap:14px;border-top:1px solid var(--line);padding-top:20px;margin-top:20px}
</style>
