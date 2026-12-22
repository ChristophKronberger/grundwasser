<script lang="ts">
  import { dateLabel, measure, segments, sorted, type Reading } from '$lib/demo';
  import { ChevronLeft, ChevronRight } from 'lucide-svelte';
  let { rows }: { rows: Reading[] } = $props();
  let valid = $derived(sorted(rows).filter(r => r.water !== null));
  let selection = $state('');
  let index = $derived(Math.max(0, valid.findIndex(r=>r.date===selection) < 0 ? valid.length - 1 : valid.findIndex(r=>r.date===selection)));
  let selected = $derived(valid[index]);
  let minTime = $derived(Date.parse(rows[0]?.date ?? '2032-01-01'));
  let span = $derived(Math.max(86400000,Date.parse(rows.at(-1)?.date ?? '2032-01-01')-minTime));
  let low = $derived(Math.floor(Math.min(...valid.map(r=>r.water!),100)/20)*20);
  let high = $derived(Math.ceil(Math.max(...valid.map(r=>r.water!),low+20)/20)*20);
  const x = (r:Reading) => 44+(Date.parse(r.date)-minTime)/span*548;
  const y = (v:number) => 170-(v-low)/(high-low)*145;
</script>
<div class="chart">
  <svg viewBox="0 0 610 205" role="img" aria-label="Verlauf der Wassersäule in Zentimetern">
    {#each [low, low+(high-low)/3, low+2*(high-low)/3, high] as value}
      <line x1="44" x2="592" y1={y(value)} y2={y(value)} stroke="var(--line)"/>
      <text x="36" y={y(value)+4} text-anchor="end" fill="var(--muted)" font-size="12">{Math.round(value)}</text>
    {/each}
    {#each segments(rows) as segment}
      <polyline points={segment.map(r=>x(r)+','+y(r.water!)).join(' ')} fill="none" stroke="var(--water)" stroke-width="2.5" stroke-linejoin="round"/>
    {/each}
    {#each valid as r}
      <circle cx={x(r)} cy={y(r.water!)} r={selected?.date===r.date?5:3} fill="var(--water)"/>
    {/each}
    {#if rows.length}
      <text x="44" y="195" fill="var(--muted)" font-size="12">{dateLabel(rows[0].date)}</text>
      <text x="592" y="195" text-anchor="end" fill="var(--muted)" font-size="12">{dateLabel(rows.at(-1)!.date)}</text>
    {/if}
  </svg>
  {#if selected}
    <div class="flex items-center justify-between gap-2">
      <button class="control" aria-label="Vorherige Messung" disabled={index===0} onclick={()=>selection=valid[index-1].date}><ChevronLeft size={18}/></button>
      <div aria-live="polite" class="text-center"><p class="font-semibold">{measure(selected.water,'cm',selected.estimated)}</p><p class="muted">{dateLabel(selected.date)}</p></div>
      <button class="control" aria-label="Nächste Messung" disabled={index===valid.length-1} onclick={()=>selection=valid[index+1].date}><ChevronRight size={18}/></button>
    </div>
  {/if}
</div>
<style>
  svg { width:100%; height:auto; }
  @media(max-width:767px) { svg text { font-size: 22px; } }
  button:disabled { opacity:.45; cursor:default; }
</style>
