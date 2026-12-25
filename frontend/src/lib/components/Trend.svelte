<script lang="ts">
  import type {Snippet} from 'svelte';
  import {ChevronLeft, ChevronRight, ChevronDown} from 'lucide-svelte';
  import { connected, type Plot, type Point } from '../analysis/model';
  import { caption, position, ratio, scale, ticks, type Span } from '../analysis/chart';

  let {plot,layers,span,onPick,filters,zoomed=false}: {
    plot:Plot; layers?:Plot[]; span?:Span; zoomed?:boolean; onPick?:(at:number)=>void; filters?:Snippet
  }=$props();
  let width=$state(300);
  let picked=$state<number>();
  let origin:{x:number;y:number}|undefined;
  let dragging=false;
  let gap=$state<number>();
  let manual=$derived(plot.unit==='cm' && !plot.comparison);
  const tone=(p:Plot)=>p.comparison?'var(--water)':p.unit==='cm'?'var(--accent)':p.unit==='m'?'var(--station)':'var(--history)';
  let series=$derived((layers??[plot]).map(layer=>({...layer,points:layer.points.filter(p=>
    !span || (layer.unit==='cm' && !layer.comparison && !zoomed && p.value==null) ||
    ((p.next??p.at+1)>span.start && p.at<=span.end))})));
  let points=$derived(series.find(p=>p.title===plot.title)!.points);
  let index=$derived.by(()=>{
    const selected=points.findIndex(p=>p.at===picked);
    if(selected>=0)return selected;
    const valid=points.findLastIndex(p=>p.value!=null);
    return valid<0?points.length-1:valid;
  });
  let current=$derived(points[index]);
  let well=$derived(scale(series.filter(p=>p.unit==='cm').flatMap(p=>p.points),'cm'));
  let station=$derived(scale(series.filter(p=>p.unit!=='cm').flatMap(p=>p.points),'m'));
  let axis=$derived(well??station);
  let dual=$derived(!!well && !!station);
  let height=$derived(width>540?250:200);
  let left=$derived(dual?43:64);
  let inner=$derived(Math.max(1,width-left-(dual?64:12)));
  const x=(p:Point)=>left+ratio(position(p,span!),span!)*inner;
  function y(value:number,layer:Plot){
    const scale=layer.unit==='cm'?well!:station!;
    return 14+height*(scale.high-value)/(scale.high-scale.low);
  }
  let drawing=$derived.by(()=>series.slice().reverse().map(layer=>{
    const data=layer.points;
    const dots:Point[]=[];
    let path='';
    if(span && axis) for(let i=0;i<data.length;i++){
      const p=data[i];
      if(p.value==null)continue;
      const before=i>0 && connected(data[i-1],p);
      const after=i+1<data.length && connected(p,data[i+1]);
      if(!before && !after)dots.push(p);
      else path+=(before?'L':'M')+x(p)+' '+y(p.value,layer);
    }
    return {layer,path,dots};
  }));
  function select(i:number) {
    const p=points[i];
    if(!p)return;
    gap=undefined;
    picked=p.at;
    if(span)onPick?.(position(p,span));
  }
  function inspect(e:PointerEvent) {
    if(!span || !points.length)return;
    const px=e.clientX-(e.currentTarget as HTMLElement).getBoundingClientRect().left;
    const at=span.start+Math.max(0,Math.min(1,(px-left)/inner))*(span.end-span.start);
    let winner=-1,distance=Infinity;
    for(let i=0;i<points.length;i++){
      const point=points[i];
      const delta=Math.abs(px-x(point));
      if(!manual && point.next && point.at<=at && at<point.next){select(i);return;}
      if(delta<distance && (!manual||point.value!=null)){winner=i;distance=delta;}
    }
    if(!manual && distance>3){gap=at;onPick?.(at);return;}
    select(winner);
  }
  function start(e:PointerEvent) {
    if(!e.isPrimary || e.button!==0)return;
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
    origin={x:e.clientX,y:e.clientY};
  }
  function move(e:PointerEvent){
    if(!origin || !e.isPrimary)return;
    const dx=Math.abs(e.clientX-origin.x);
    const dy=Math.abs(e.clientY-origin.y);
    if(!dragging && dy>dx && dy>5){stop();return;}
    if(dx>4)dragging=true;
    if(dragging)inspect(e);
  }
  function stop(){
    origin=undefined;
    dragging=false;
  }
  $effect(()=>{
    void span;
    void plot.title;
    picked=undefined;
    gap=undefined;
  });
</script>

<section class={['card chart',{graph:!!layers}]} style:--ink={tone(plot)} aria-label={layers?'Pegelvergleich':plot.title}>
  <h2>{layers?'Pegelvergleich':plot.title}</h2>
  {@render filters?.()}
  {#if span && axis}
    <p class="period">{caption(span)}{points.some(p=>p.next && p.next-p.at===3600000)?' · MEZ':''}</p>
  {/if}
  {#if current}
    <div class="readout" aria-live="polite" aria-atomic="true">
      {#if gap!=null}
        <strong>Datenlücke</strong><span>{caption({start:gap,end:gap})}</span>
      {:else}
        <strong>{current.detail.split(' · ')[0]}</strong>
        <span>{current.label}</span>
        <p>{current.detail.split(' · ').slice(1).join(' · ')}</p>
      {/if}
    </div>
    {#if span && axis}
      {#if layers}<div class="units"><span>{well?'Brunnen · cm':'Station · m'}</span>{#if dual}<span>Station · m</span>{/if}</div>{/if}
      <div class="canvas" role="group" aria-label="Messwerte im Zeitverlauf" bind:clientWidth={width}
        onpointerdown={start} onpointermove={move}
        onpointerup={e=>{if(origin && e.isPrimary)inspect(e);stop();}}
        onlostpointercapture={stop} onpointercancel={stop}>
        <svg width="100%" height={height+48} role="img" aria-label={plot.title+' in '+plot.unit}>
          {#each axis.ticks as tick}
            <text x={left-12} y={18+height*(1-tick.fraction)} text-anchor="end">{tick.label}</text>
            <line x1={left} x2={left+inner} y1={14+height*(1-tick.fraction)}
              y2={14+height*(1-tick.fraction)} stroke="var(--line)"/>
          {/each}
          {#if dual && station}
            {#each station.ticks as tick}
              <text x={left+inner+6} y={18+height*(1-tick.fraction)}>{tick.label}</text>
            {/each}
          {/if}
          {#each ticks(span,inner) as tick}
            <text x={left+tick.fraction*inner} y={height+39}
              text-anchor={tick.fraction===0?'start':tick.fraction===1?'end':'middle'}>{tick.label}</text>
          {/each}
          {#if gap!=null || current.value!=null}
            <line class="guide" x1={gap!=null?left+ratio(gap,span)*inner:x(current)}
              x2={gap!=null?left+ratio(gap,span)*inner:x(current)} y1="5" y2={height+20}/>
          {/if}
          {#each drawing as item}
            <g style:color={tone(item.layer)} data-series={item.layer.title}>
              {#if item.path}
                <path d={item.path} fill="none" stroke="currentColor" stroke-width="2.25"
                  stroke-dasharray={item.layer.unit==='m'?'7 5':item.layer.unit==='m ü.A.'?'2 4':undefined}
                  stroke-linejoin="round" stroke-linecap="round"/>
              {/if}
              {#each item.dots as p}
                {#if p.high!=null}
                  <g stroke="currentColor" stroke-width="2.5">
                    <line x1={x(p)} x2={x(p)} y1={y(p.value!,item.layer)} y2={y(p.high,item.layer)}/>
                    {#each [p.value!,p.high] as h}
                      <line x1={x(p)-5} x2={x(p)+5} y1={y(h,item.layer)} y2={y(h,item.layer)}/>
                    {/each}
                  </g>
                {/if}
                <circle class={['point',{range:p.high!=null}]} role="button" tabindex="-1"
                  onkeydown={e=>{if(e.key==='Enter' && item.layer.title===plot.title)select(points.indexOf(p));}} cx={x(p)} cy={y(p.value!,item.layer)}
                  r="4.5" stroke="currentColor" stroke-width="2.5" fill={p.estimated?'var(--surface)':'currentColor'} aria-label={p.label+' '+p.detail}/>
              {/each}
            </g>
          {/each}
          {#if gap==null && current.value!=null}
            <circle class="marker" cx={x(current)} cy={y(current.value,plot)} r="8" fill="none" stroke="currentColor" stroke-width="2.5"/>
          {/if}
        </svg>
      </div>
    {/if}
    <div class="controls">
      <button class="control" disabled={!index} aria-label="Vorherige Messung" onclick={()=>select(index-1)}><ChevronLeft size={20}/></button>
      <div class="picker">
        <span aria-hidden="true">{gap==null?(index+1)+' von '+points.length:'Datenlücke'}<ChevronDown size={16}/></span>
        <select class="control" aria-label={'Wert · '+plot.title} value={gap==null?index:-1}
        onchange={e=>select(Number(e.currentTarget.value))}>
        {#if gap!=null}<option value={-1} disabled>Datenlücke</option>{/if}
        {#each points as p,i}<option value={i}>{i+1} / {points.length} · {p.label}</option>{/each}
        </select>
      </div>
      <button class="control" disabled={index===points.length-1} aria-label="Nächste Messung" onclick={()=>select(index+1)}><ChevronRight size={20}/></button>
    </div>
    {#if manual && points.some(p=>p.estimated)}
      <p class="muted hint">Hohle Punkte und Spannen zeigen Schätzungen.</p>
    {/if}
  {:else}
    <p class="muted">Keine Messwerte im Ausschnitt.</p>
  {/if}
</section>
<style>
  .chart{--ink:var(--accent);font-variant-numeric:tabular-nums;min-width:0}
  .units{display:flex;justify-content:space-between;font-size:.8rem;color:var(--muted)}
  h2{margin-bottom:6px}
  .period,.hint{color:var(--muted);font-size:.875rem;margin:6px 0}
  .readout{display:flex;align-items:baseline;gap:2px 14px;flex-wrap:wrap;margin:14px 0}
  strong{font-size:clamp(1.5rem,3vw,2rem);line-height:1.3;color:var(--ink);letter-spacing:-.03em}
  span,.readout p{font-size:.875rem}
  .readout p{width:100%;color:var(--muted);overflow-wrap:anywhere}
  .canvas{width:100%;color:var(--ink);cursor:crosshair;touch-action:pan-y;user-select:none}
  svg{display:block}
  text{font-size:12px;fill:var(--muted)}
  .guide{stroke:currentColor;stroke-width:1.5;stroke-dasharray:4 4}
  .controls{display:grid;grid-template-columns:44px minmax(0,1fr) 44px;gap:8px;margin:12px auto 0;max-width:390px}
  .picker{position:relative;display:grid;place-items:center;min-height:44px;border:1px solid var(--line);border-radius:10px}
  .picker span{display:flex;align-items:center;gap:6px;font-weight:600}
  .picker:focus-within{outline:3px solid var(--focus);outline-offset:3px}
  select{position:absolute;inset:-1px;width:calc(100% + 2px);height:calc(100% + 2px);opacity:0;cursor:pointer}
  button{display:grid;place-items:center;padding:0}
  button:disabled{opacity:.5}
  .hint{margin-top:12px}
</style>
