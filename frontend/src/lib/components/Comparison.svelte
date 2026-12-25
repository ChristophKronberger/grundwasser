<script lang="ts">
  import type {Plot,Point} from '../analysis/model';
  import type {Span} from '../analysis/chart';
  import Trend from './Trend.svelte';
  let {own,stations,estimated,span,onPick,zoomed,busy}:{
    own:Point[];stations:Plot[];estimated?:Point[];span:Span;onPick:(at:number)=>void;zoomed:boolean;busy:boolean
  }=$props();
  let selected=$state('');
  let plots=$derived<Plot[]>([
    ...(own.length?[{title:'Lichtlot',unit:'cm',points:own}]:[]),
    ...(estimated?[{title:'Schätzung',unit:'cm',points:estimated,comparison:true}]:[]),
    ...stations
  ]);
  let visible=$derived(plots.filter(p=>p.points.some(v=>(v.next??v.at+1)>span.start && v.at<=span.end)));
  let active=$derived(visible.find(p=>p.title===selected)??visible.find(p=>p.comparison)??visible.find(p=>p.unit!=='cm')??visible[0]??plots[0]);
</script>
{#if active}
  <Trend plot={active} layers={plots} {span} {onPick} {zoomed}>
    {#snippet filters()}
      <div class="legend" aria-label="Messreihe zum Ablesen wählen">
        {#each plots as p}
          <button class="control" disabled={!visible.includes(p)} aria-pressed={p===active}
            style:--tone={p.comparison?'var(--water)':p.unit==='cm'?'var(--accent)':p.unit==='m'?'var(--station)':'var(--history)'}
            onclick={()=>selected=p.title}>
            <span aria-hidden="true">{p.comparison?'━':p.unit==='cm'?'●':p.unit==='m'?'┅':'┈'}</span>
            {p.title} · {p.unit}
          </button>
        {/each}
        {#if busy}<small role="status">Schätzung wird geladen …</small>{/if}
      </div>
    {/snippet}
  </Trend>
{/if}
<style>
  .legend{display:flex;flex-wrap:wrap;gap:6px;align-items:center}
  button{font-size:.875rem;padding:6px 9px;color:var(--tone)}
  button[aria-pressed=true]{color:var(--tone);border-color:var(--tone);background:color-mix(in srgb,var(--tone) 8%,var(--surface))}
  button:disabled{opacity:.55}
  span{font-weight:bold}
</style>
