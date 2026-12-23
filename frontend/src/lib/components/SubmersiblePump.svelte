<script lang="ts">
  let { start, length, floor }: { start: number; length: number; floor: number } = $props();
  const id = $props.id();
  const steel = 'url(#' + id + '-steel)';
  const chrome = 'url(#' + id + '-chrome)';
  // Anchor the inlet at the measured level. Only the motor below it is illustrative.
  let lower = $derived(Math.min(length * 0.56, Math.max(0, floor - start - length)));
  let width = $derived(Math.min(22, Math.max(13, length * 0.22)));
</script>

<defs>
  <linearGradient id={id + '-steel'}>
    <stop stop-color="#495866"/><stop offset=".09" stop-color="#828f9c"/>
    <stop offset=".28" stop-color="#d4dce0"/><stop offset=".38" stop-color="#fafbf9"/>
    <stop offset=".64" stop-color="#afb9bf"/><stop offset=".88" stop-color="#657582"/>
    <stop offset="1" stop-color="#adb8be"/>
  </linearGradient>
  <linearGradient id={id + '-chrome'}>
    <stop stop-color="#263b4a"/><stop offset=".2" stop-color="#92a9b5"/>
    <stop offset=".34" stop-color="#f8ffff"/><stop offset=".54" stop-color="#c5d6e0"/>
    <stop offset=".72" stop-color="#526a7c"/><stop offset=".9" stop-color="#314757"/>
    <stop offset="1" stop-color="#d9e7eb"/>
  </linearGradient>
</defs>
<g data-part="pump" transform="translate(96 {start})">
  <rect x="-2.6" y={12-start} width="5.2" height={start-12} fill={steel} stroke="#536573" stroke-width=".65"/>
  <path d="M-17 {12-start} V-11 Q-17 -4 -11 4 L{-width/2} {length*.16} V{length}"
    fill="none" stroke="#1465ab" stroke-width="2.6" stroke-linecap="round"/>
  <path d="M-17.5 {12-start} V-11 Q-17.5 -4 -11.5 4" fill="none" stroke="#6ccaff" stroke-width=".8"/>
  <g data-part="housing" transform="scale({width/20} {length/100})" stroke="#40505b" stroke-width=".8">
    <path d="M-5 0 H5 V9 H-5Z" fill={chrome}/>
    <path d="M-4 3 H4 M-4 6 H4" stroke="#697c88"/>
    <circle cx="-7" cy="10" r="2" fill="none" stroke="#657682" stroke-width="1.5"/>
    <circle cx="7" cy="10" r="2" fill="none" stroke="#657682" stroke-width="1.5"/>
    <path d="M-10 15 Q-10 12 -5 9 H5 Q10 12 10 15 V100 H-10Z" fill={steel}/>
    <path d="M-10 15 H10 M-10 98 H10" stroke="#f1f6fa"/>
    <path d="M-10 16 H10 M-10 99 H10"/>
    <rect x="-6" y="71" width="12" height="10" rx="1" fill="#e1e6e9" stroke="#85929a"/>
    <path d="M-4 74 H4 M-4 77 H1 M3 77 H4" stroke="#535d64" stroke-width="1.5"/>
    <rect x="-3.5" y="85" width="7" height="10" rx="1" fill="#d44220" stroke="none"/>
    <path d="M0 94V87 M-2 90L0 87L2 90" fill="none" stroke="white" stroke-width="1.2"/>
  </g>
  {#if lower > 0}
    <g data-part="motor" transform="translate(0 {length}) scale({width/20} {lower/56})" stroke="#344653" stroke-width=".8">
      <path d="M-10 0H10V9H9V53Q9 56 6 56H-6Q-9 56 -9 53V9H-10Z" fill={chrome}/>
      <rect x="-6" width="12" height="7.5" rx=".8" fill="#121e27"/>
      <path d="M-5 2H5" stroke="#c3cdd5" stroke-width="1.8" stroke-dasharray="1 1.6"/>
      <path d="M0 4V8" stroke="#a9b4bb" stroke-width="2.4"/>
      <path d="M-10 9H10 M-9 12H9 M-9 52H9" stroke-width="1.4"/>
      <path d="M-9 10H9 M-8 53H8" stroke="#f3f8fa"/>
    </g>
  {/if}
</g>
