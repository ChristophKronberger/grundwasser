<script lang="ts">
  import type { MeasurementRow, Measure } from '../measurements/types';
  import { formatCm } from '../measurements/format';
  const point = (value: Measure) => value && !value.interval ? value.min : null;
  let { reading: row }: { reading: MeasurementRow } = $props();
  let reading = $derived({water:point(row.waterCm),pump:point(row.pumpCoverCm),intake:point(row.suctionCoverCm)});
  let max = $derived(Math.max(180, reading.water ?? 0, (reading.water ?? 0) - (reading.pump ?? 0), (reading.water ?? 0) - (reading.intake ?? 0)));
  const y = (height: number) => 245 - height / max * 175;
</script>
<div class="card">
  <h2>Brunnenquerschnitt</h2>
  <svg viewBox="0 0 300 270" role="img" aria-label={'Schematischer unterer Schacht, Wassersäule ' + formatCm(row.waterCm)}>
    <rect x="44" y="12" width="104" height="233" rx="4" fill="var(--bg)" stroke="var(--line)" stroke-width="8"/>
    {#each [45, 85, 125, 165, 205] as row}<path d="M40 {row}h8 M144 {row}h8" stroke="var(--muted)" stroke-width="2"/>{/each}
    {#if reading.water !== null}
      <rect x="48" y={y(reading.water)} width="96" height={245-y(reading.water)} fill="var(--water-fill)"/>
      <path d="M48 {y(reading.water)}h96" stroke="var(--water)" stroke-width="3"/>
      <path d="M148 {y(reading.water)}h18" stroke="var(--water)"/>
      <text x="172" y={y(reading.water)+4} fill="var(--water)" font-size="12">{formatCm(row.waterCm)}</text>
      {#each [{value:reading.pump,label:'Pumpe'}, {value:reading.intake,label:'Ansaugung'}] as mark}
        {#if mark.value !== null}
          <path d="M64 {y(reading.water-mark.value)}h102" stroke="var(--muted)" stroke-dasharray="4 3"/>
          <text x="172" y={y(reading.water-mark.value)+4} font-size="12" fill="var(--text)">{mark.label}</text>
        {/if}
      {/each}
    {/if}
    <path d="M44 245h104" stroke="var(--muted)" stroke-width="5"/>
    <text x="172" y="249" fill="var(--muted)" font-size="12">Sohle</text>
  </svg>
  <p class="muted">Unterer Schacht · schematisch · nur Einzelwerte</p>
</div>
