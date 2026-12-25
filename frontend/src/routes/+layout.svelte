<script lang="ts">
  import '../app.css';
  import { onMount } from 'svelte';
  import Login from '$lib/Login.svelte';
  import { session, startSession, checkSession } from '$lib/session';
  let operator=$state(false);
  function mode(privateMode:boolean) {
    operator=privateMode;
    if(privateMode)sessionStorage.setItem('pegel-mode','operator');
    else sessionStorage.removeItem('pegel-mode');
  }
  onMount(()=>{
    operator=sessionStorage.getItem('pegel-mode')==='operator';
    return startSession();
  });
  const guest=$derived($session==='login' && !operator && ['/','/messungen/','/messstellen/','/analyse/'].includes(page.url.pathname));
  import { page } from '$app/state';
  import { House, List, MapPin, ChartNoAxesCombined, Settings } from 'lucide-svelte';
  let { children } = $props();
  const links = [
    { href: '/', label: 'Übersicht', icon: House },
    { href: '/messungen/', label: 'Messungen', icon: List },
    { href: '/messstellen/', label: 'Messstellen', icon: MapPin },
    { href: '/analyse/', label: 'Analyse', icon: ChartNoAxesCombined },
    { href: '/einstellungen/', label: 'Einstellungen', short: 'Einst.', icon: Settings }
  ];
</script>
<svelte:head><title>Anmelden | Pegel</title></svelte:head>
{#if $session === 'open' || guest}
{#key $session}
<aside>
  <a class="brand" href="/">
    <svg width="36" height="36" viewBox="0 0 36 36" aria-hidden="true"><rect width="36" height="36" rx="11" fill="var(--accent)"/><path d="M10 8v20h16V8M10 21q4-4 8 0t8 0" fill="none" stroke="var(--surface)" stroke-width="2.5" stroke-linecap="round"/></svg>
    <span>Pegel</span>
  </a>
  <nav aria-label="Hauptnavigation">
    {#each links as link}
      {#if guest && link.href==='/einstellungen/'}
        <button class="signin" onclick={()=>mode(true)}><Settings size={21}/>Anmelden</button>
      {:else}
      <a href={link.href} aria-label={link.label} aria-current={(page.url.pathname === link.href || (link.href !== '/' && page.url.pathname.startsWith(link.href))) ? 'page' : undefined}>
        <link.icon size={21} strokeWidth={1.8} /><span class="mobile-label">{link.short ?? link.label}</span><span class="desktop-label">{link.label}</span>
      </a>
      {/if}
    {/each}
  </nav>
</aside>
<main>
  <header><span class="source-label">{guest ? 'Öffentlicher Lesezugriff' : page.url.pathname === '/einstellungen/brunnen/' ? 'Privates Brunnenprofil' : page.url.pathname === '/messstellen/' ? 'Öffentliche Messdaten' : page.url.pathname === '/analyse/' ? 'Brunnen und Messstellen' : 'Privater Bereich'}</span></header>
  {@render children()}
  {#if guest}
    <footer class="muted mt-6">Stationsdaten und daraus abgeleitete Schätzungen · Land Oberösterreich ·
      <a class="underline" href="https://www.data.gv.at/katalog/datasets/586e08a5-1ca6-400b-b2e2-dfd8fd3f429d">Hydrographischer Dienst</a> ·
      <a class="underline" href="https://creativecommons.org/licenses/by/4.0/deed.de">CC BY 4.0</a>
    </footer>
  {/if}
</main>
{/key}
{:else}

  <div class="grid min-h-dvh place-items-center p-5">
    {#if $session === 'login'}
      <div><Login />
        <a class="control block mt-4 text-center" href="/" onclick={()=>mode(false)}>Öffentliche Ansicht</a>
      </div>
    {:else if $session === 'config'}
      <p role="alert">Die Anmeldung ist nicht eingerichtet.</p>
    {:else if $session === 'error'}
      <div role="alert">Sitzung konnte nicht geprüft werden. <button onclick={checkSession}>Erneut versuchen</button></div>
    {:else}
      <p role="status">Pegel wird geladen …</p>
    {/if}
  </div>
{/if}
<style>
  aside { background: var(--surface); }
  .brand { display:flex; gap:10px; align-items:center; font-size:1.55rem; font-weight:750; letter-spacing:-.04em; padding:16px 20px; }
  nav { position:fixed; z-index:10; bottom:0; left:0; right:0; display:grid; grid-template-columns:repeat(5,minmax(0,1fr)); padding:6px 4px calc(6px + env(safe-area-inset-bottom)); background:var(--surface); border-top:1px solid var(--line); }
  nav a,nav .signin { min-height:56px; min-width:44px; display:flex; align-items:center; justify-content:center; flex-direction:column; gap:4px; font-size:clamp(.65rem,2.7vw,.9rem); border-radius:10px; color:var(--muted); }
  .desktop-label { display:none; }
  nav a[aria-current] { color:var(--accent); font-weight:700; background:var(--tint); box-shadow:inset 0 -3px var(--accent); }
  main { max-width:1440px; margin:auto; padding:8px 16px calc(96px + env(safe-area-inset-bottom)); }
  header { display:flex; justify-content:flex-end; margin-bottom:18px; }
  .source-label { color:var(--accent); background:var(--tint); border-radius:8px; padding:6px 10px; font-size:.8rem; font-weight:650; }
  @media(min-width:768px) {
    aside { position:fixed; inset:0 auto 0 0; width:220px; border-right:1px solid var(--line); }
    .brand { padding:32px 24px; }
    .desktop-label { display:inline; }
    .mobile-label { display:none; }
    nav { position:static; display:flex; flex-direction:column; padding:12px; gap:5px; border:0; }
    nav a,nav .signin { flex-direction:row; justify-content:flex-start; padding:12px; gap:12px; font-size:.95rem; }
    nav a[aria-current] { box-shadow:inset 3px 0 var(--accent); }
    main { margin-left:220px; padding:32px clamp(24px,4vw,64px) 48px; }
  }
</style>
