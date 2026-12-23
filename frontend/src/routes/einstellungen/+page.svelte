<script lang="ts">
  import { onMount } from 'svelte';
  import { logout } from '$lib/session';
  let dark = $state(false);
  onMount(()=>{
    const media=matchMedia('(prefers-color-scheme: dark)');
    const update=()=>dark=media.matches;
    update();
    media.addEventListener('change',update);
    return ()=>media.removeEventListener('change',update);
  });
</script>
<svelte:head><title>Einstellungen | Pegel</title></svelte:head>
<div class="stack"><div><h1>Einstellungen</h1><p class="muted">Darstellung</p></div><section class="card"><h2>Erscheinungsbild</h2><p class="font-semibold">{dark?'Dunkel':'Hell'} · Systemeinstellung</p><p class="muted mt-2">Pegel folgt automatisch dem Farbschema deines Geräts.</p></section>
  <section class="card"><h2>Mein Brunnen</h2><p class="muted mb-4">Privates Brunnenprofil und Bauphasen pflegen.</p><a class="control inline-flex items-center" href="/einstellungen/brunnen/">Mein Brunnen öffnen</a></section>
  <section class="card"><h2>Konto</h2>
    <button class="min-h-11 rounded-xl bg-[var(--tint)] px-5 text-[var(--accent)]" onclick={logout}>Abmelden</button>
  </section>
</div>
