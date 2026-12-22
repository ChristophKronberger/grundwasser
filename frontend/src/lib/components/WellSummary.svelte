<script lang="ts">
  import { measure, dateLabel, type Reading } from "$lib/demo";
  import { ArrowUpRight } from "lucide-svelte";
  let { latest, change }: { latest: Reading; change: number | null } = $props();
</script>
      <section class="card hero">
        <p class="muted">Wassersäule</p>
        <div class="value">{measure(latest.water,'cm',latest.estimated)}</div>
        <p class="muted">{dateLabel(latest.date)} · {latest.time} Uhr</p>
        <p class="delta"><ArrowUpRight size={18}/>{change===null?'Keine vergleichbare Vormessung':(change>=0?'+':'')+change+' cm zur Vormessung'}</p>
        <div class="metrics">
          <div><p class="muted">Über Pumpenoberkante</p><strong>{measure(latest.pump,'cm',latest.estimated)}</strong></div>
          <div><p class="muted">Über Saugstelle</p><strong>{measure(latest.intake,'cm',latest.estimated)}</strong></div>
        </div>
      </section>
<style>
  .hero { display:flex; flex-direction:column; justify-content:center; }
  .value { font-size:clamp(3rem,7vw,5.6rem); font-weight:735; letter-spacing:-.065em; line-height:1.2; color:var(--accent); }
  .delta { display:flex; align-items:center; gap:6px; color:var(--accent); margin:18px 0 24px; font-weight:600; }
  .metrics { display:grid; grid-template-columns:1fr 1fr; gap:14px; border-top:1px solid var(--line); padding-top:20px; }
  strong { font-size:1.4rem; }
</style>
