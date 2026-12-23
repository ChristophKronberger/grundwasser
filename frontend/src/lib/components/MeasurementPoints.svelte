<script lang="ts">
  import type { MeasurementRow } from '../measurements/types';
  import { formatCm, dateLabel } from '../measurements/format';
  import { selectRange, defaultPeriod, type Period } from '../measurements/range';

  let { rows }: { rows: MeasurementRow[] } = $props();
  const options = [['7','7 Tage'],['30','30 Tage'],['year','1 Jahr'],['all','Gesamt']] as const;
  let period = $state<Period>(defaultPeriod);
  let picked = $state('');
  let windowRows = $derived(selectRange(rows,period));
  let points = $derived(windowRows.flatMap(row => row.usableCm ? [{...row, m:row.usableCm}] : []));
  let index = $derived(picked ? points.findIndex(row => row.date === picked) : points.length-1);
  let current = $derived(points[index]);
  let top = $derived(Math.max(1,...points.map(row => row.usableCm!.max)));
  const y = (v:number) => 92 - 84*v/top;
  function x(date:string) {
    const start = Date.parse(windowRows[0].date);
    const span = Date.parse(windowRows[windowRows.length-1].date)-start;
    return span ? 5 + 90*(Date.parse(date)-start)/span : 50;
  }
</script>

<section class="card">
  <h2>Nutzbare Wassersäule</h2>
  <div class="flex flex-wrap gap-2">
    {#each options as option}
      <button class="control" aria-pressed={option[0]===period}
        onclick={()=>{period=option[0];picked='';}}>{option[1]}</button>
    {/each}
  </div>
  {#if current}
    <p class="muted mt-4">{top.toLocaleString('de-AT')} cm</p>
    <div class="chart">
      {#each points as row (row.date)}
        <button class={["point", {estimated:row.m.estimated, range:row.m.interval}]}
          style:left={x(row.date)+'%'} style:top={y(row.m.max)+'%'}
          style:height={(y(row.m.min)-y(row.m.max))+'%'}
          aria-pressed={current.date===row.date}
          aria-label={dateLabel(row.date)+' · '+formatCm(row.m)} onclick={()=>picked=row.date}>
        </button>
      {/each}
    </div>
    <div class="flex justify-between muted"><span>{dateLabel(windowRows[0].date)}</span><span>{dateLabel(windowRows[windowRows.length-1].date)}</span></div>
    <div class="detail">
      <button class="control" disabled={index<=0} aria-label="Vorherige Messung" onclick={()=>picked=points[index-1].date}>←</button>
      <div aria-live="polite">
        <strong>{formatCm(current.usableCm)}</strong>
        <p>{dateLabel(current.date)} · {current.time}</p>
        <p class="muted">Abstich {current.depthM.replace('.',',')} m</p>
      </div>
      <button class="control" disabled={index===points.length-1} aria-label="Nächste Messung" onclick={()=>picked=points[index+1].date}>→</button>
    </div>
    <p class="muted">Punkte zeigen Einzelmessungen. Hohle Punkte und Spannen sind geschätzt.</p>
  {:else}
    <p class="mt-4">Für diesen Zeitraum ist keine nutzbare Wassersäule bekannt.</p>
  {/if}
</section>
<style>
  .chart {position:relative;height:210px;margin:0 12px;background:repeating-linear-gradient(0deg,transparent 0 24%,var(--line) 24% 24.5%);border-bottom:1px solid var(--line)}
  .point {position:absolute;width:0;border-left:3px solid var(--water);color:var(--water)}
  .point::before,.range::after {content:"";position:absolute;left:-1.5px;width:11px;height:11px;border:2px solid currentColor;background:currentColor;border-radius:50%;transform:translate(-50%,-50%)}
  .point::before {top:0}
  .range::after {top:100%}
  .estimated::before,.range::after {background:var(--surface)}
  .point[aria-pressed=true],.point:focus-visible {z-index:1;color:var(--accent);box-shadow:0 0 0 10px var(--tint)}
  .point:not(.range)::after {content:"";position:absolute;inset:-20px}
  .detail {display:flex;align-items:center;justify-content:space-between;gap:6px;margin:20px auto;text-align:center;max-width:380px}
</style>
