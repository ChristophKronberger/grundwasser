<script lang="ts">
  import { onMount } from 'svelte';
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
<div class="stack"><div><h1>Einstellungen</h1><p class="muted">Darstellung</p></div><section class="card"><h2>Erscheinungsbild</h2><p class="font-semibold">{dark?'Dunkel':'Hell'} · Systemeinstellung</p><p class="muted mt-2">Pegel folgt automatisch dem Farbschema deines Geräts.</p></section></div>
