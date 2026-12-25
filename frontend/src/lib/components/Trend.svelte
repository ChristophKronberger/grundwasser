<script lang="ts">
  import { connected, day, type Plot, type Window } from '../analysis/model';
  import { dateLabel } from '../measurements/format';
  let {plot,period}: {plot:Plot;period:Window}=$props();
  const format=new Intl.NumberFormat('de-AT',{maximumFractionDigits:3});
  let width=$state(300);
  let index=$state(0);
  let points=$derived(plot.points);
  let start=$derived(Date.parse(period.from));
  let end=$derived(Date.parse(period.to)+day);
  let limits=$derived.by(()=>{
    let low=Infinity,high=-Infinity;
    for(const p of points) if(p.value!=null) {
      low=Math.min(low,p.value);
      high=Math.max(high,p.high??p.value);
    }
    const pad=low===high?(plot.unit==='cm'?1:0.01):0;
    return {low:low-pad,high:high+pad};
  });
  const left=65;
  const x=(at:number)=>left+Math.max(0,(at-start)/(end-start))*(width-left-9);
  const y=(v:number)=>16+120*(limits.high-v)/(limits.high-limits.low);
  let selected=$derived(points[index]);
  let curve=$derived.by(()=>{
    let path='';
    points.forEach((p,i)=>{
      if(p.value!=null && i && connected(points[i-1],p))
        path+='M'+x(points[i-1].at)+' '+y(points[i-1].value!)+'L'+x(p.at)+' '+y(p.value);
    });
    return path;
  });
  function pick(e:MouseEvent) {
    const pos=e.clientX-(e.currentTarget as HTMLElement).getBoundingClientRect().left;
    let distance=Infinity;
    points.forEach((p,i)=>{
      const d=Math.abs(x(p.at)-pos);
      if(p.value!=null && d<distance){index=i;distance=d;}
    });
  }
  $effect(()=>{
    const list=points;
    index=Math.max(0,list.findLastIndex(p=>p.value!=null));
  });
</script>
<section class={['card chart',{publicChart:plot.unit!=='cm'}]} aria-label={plot.title}>
  <h2>{plot.title} <small>{plot.unit}</small></h2>
  {#if Number.isFinite(limits.low)}
    <button class="canvas" aria-label={'Datenpunkt wählen · '+plot.title} bind:clientWidth={width}
      onclick={pick} tabindex="-1">
      <svg width="100%" height="152" aria-hidden="true">
        {#each [limits.high,(limits.high+limits.low)/2,limits.low] as tick}
          <text x="0" y={y(tick)+4} fill="var(--muted)" font-size="11">{format.format(tick)}</text>
          <line x1={left} x2={width-8} y1={y(tick)} y2={y(tick)} stroke="var(--line)"/>
        {/each}
        <path d={curve} stroke="currentColor" stroke-width="2" fill="none"/>
        {#each points as p,i}
          {#if p.value!=null}
            {#if p.high!=null}
              <line x1={x(p.at)} x2={x(p.at)} y1={y(p.high)} y2={y(p.value)} stroke="currentColor" stroke-width="3"/>
              <circle cx={x(p.at)} cy={y(p.high)} r="3" fill="currentColor"/>
            {/if}
            <circle cx={x(p.at)} cy={y(p.value)} r={points.length>100?2:4} fill="currentColor"/>
            {#if index===i}
              <circle cx={x(p.at)} cy={y(p.value)} r="7" stroke="currentColor" stroke-width="2" fill="none"/>
            {/if}
          {/if}
        {/each}
      </svg>
    </button>
    <div class="dates muted"><span>{dateLabel(period.from)}</span><span>{dateLabel(period.to)}</span></div>
  {/if}
  {#if selected}
    <div class="controls">
      <button class="control" disabled={!index} aria-label="Vorherige Messung" onclick={()=>index--}>‹</button>
      <select class="control" aria-label={'Wert · '+plot.title} bind:value={index}>
        {#each points as point,i}<option value={i}>{point.label}</option>{/each}
      </select>
      <button class="control" disabled={index>=points.length-1} aria-label="Nächste Messung" onclick={()=>index++}>›</button>
    </div>
    <p aria-live="polite">{selected.detail}</p>
  {/if}
</section>
<style>
  .chart{min-width:0;--ink:var(--accent)}
  .publicChart{--ink:var(--water)}
  h2{display:flex;align-items:baseline;gap:.45rem;flex-wrap:wrap}
  small{color:var(--muted);font-weight:500}
  .canvas{display:block;width:100%;color:var(--ink);cursor:crosshair}
  .dates{margin-left:60px;display:flex;justify-content:space-between;font-size:.75rem}
  .controls{display:grid;grid-template-columns:44px minmax(0,1fr) 44px;gap:6px;margin:1rem 0 .6rem}
  select{width:100%;font-size:.875rem;padding:4px}
  button:disabled{opacity:.5}
  p{font-variant-numeric:tabular-nums;color:var(--ink);font-weight:600;overflow-wrap:anywhere}
</style>
