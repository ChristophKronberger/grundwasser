<script lang="ts">
  import type { MeasurementRow, Measure } from '../measurements/types';
  import { formatCm } from '../measurements/format';
  let { reading: row }: { reading: MeasurementRow } = $props();
  const uid = $props.id();
  const point = (m: Measure) => m && !m.interval ? m.min : null;
  let water = $derived(point(row.waterCm));
  function height(cover: Measure) {
    const value = point(cover);
    return water !== null && value !== null && water >= value ? water - value : null;
  }
  let top = $derived(height(row.pumpCoverCm));
  let intake = $derived(height(row.suctionCoverCm));
  let max = $derived(Math.max(180, water ?? 0, top ?? 0, intake ?? 0));
  const y = (height: number) => 245 - height / max * 175;
  let pump = $derived(top !== null && intake !== null && top > intake
    ? { start: y(top), length: y(intake) - y(top) } : null);
  let marks = $derived.by(() => {
    const items = [
      { height: water, label: formatCm(row.waterCm), color: 'var(--water)' },
      { height: top, label: 'Pumpe', color: 'var(--text)' },
      { height: intake, label: 'Ansaugung', color: 'var(--text)' }
    ].filter(item => item.height !== null).sort((a,b) => b.height! - a.height!);
    // Keep labels apart even when water and intake coincide.
    let limit = 222;
    return items.reverse().map(item => {
      const anchor = y(item.height!);
      const labelY = Math.min(anchor, limit);
      limit = labelY - 23;
      return { ...item, anchor, labelY };
    });
  });
  let estimated = $derived(row.pumpCoverCm?.estimated || row.suctionCoverCm?.estimated || row.waterCm?.estimated);
</script>
<div class="card">
  <h2>Brunnenquerschnitt</h2>
  <svg viewBox="0 0 310 270" role="img" aria-label={'Schematischer unterer Schacht, Wassersäule ' + formatCm(row.waterCm) + ', Überdeckung der Pumpe ' + formatCm(row.pumpCoverCm) + ', Überdeckung der Ansaugung ' + formatCm(row.suctionCoverCm)}>
    <rect x="44" y="12" width="104" height="233" rx="4" fill="var(--bg)" stroke="var(--line)" stroke-width="8"/>
    {#each [45, 85, 125, 165, 205] as joint}<path d="M40 {joint}h8 M144 {joint}h8" stroke="var(--muted)" stroke-width="2"/>{/each}
    {#if water !== null}
      <rect x="48" y={y(water)} width="96" height={245-y(water)} fill="var(--water-fill)"/>
      {#if pump}
        <defs>
          <linearGradient id={uid}>
            <stop stop-color="#526d7c"/><stop offset=".36" stop-color="#e4edf0"/>
            <stop offset=".75" stop-color="#94aeb9"/><stop offset="1" stop-color="#526d7c"/>
          </linearGradient>
        </defs>
        <g data-part="pump" transform="translate(96 {pump.start})">
          <path d="M9 5 Q24 4 24 -14 V{13-pump.start}" fill="none" stroke="var(--muted)" stroke-width="2.5"/>
          <rect x="-5" y={12-pump.start} width="10" height={pump.start-12} fill={'url(#'+uid+')'} stroke="#425d69"/>
          <g transform="scale(1 {pump.length/64})">
            <rect x="-15" width="30" height="64" rx="5" fill={'url(#'+uid+')'} stroke="#354f5d" vector-effect="non-scaling-stroke"/>
            <path d="M-15 9H15 M-15 57H15" stroke="#12665f" stroke-width="6"/>
            <rect x="-8" y="23" width="16" height="16" rx="2" fill="#294857"/>
            <path d="M-4 28h8 M-4 33h6" stroke="#c3dce2" stroke-width="2"/>
          </g>
          <g transform="translate(0 {pump.length}) scale(1 {Math.min(1,(245-pump.start-pump.length)/14)})">
            <rect x="-14" width="28" height="14" rx="2" fill="#233f4d"/>
            <path d="M-10 2v9 M-5 2v9 M0 2v9 M5 2v9 M10 2v9" stroke="#b1c8cf" stroke-width="2"/>
          </g>
        </g>
      {/if}
      <path d="M48 {y(water)}h96" stroke="var(--water)" stroke-width="2.5"/>
      {#each marks as mark}
        <path d="M{mark.height === water ? 144 : 112} {mark.anchor} H152 L172 {mark.labelY} h5" fill="none" stroke={mark.color}/>
        <text x="182" y={mark.labelY+4} font-size="12" fill={mark.color}>{mark.label}</text>
      {/each}
    {/if}
    <path d="M44 245h108" stroke="var(--muted)" stroke-width="5"/>
    <text x="182" y="249" fill="var(--muted)" font-size="12">Sohle</text>
  </svg>
  <p class="muted">Unterer Schacht · schematisch · nur Einzelwerte{estimated ? ' · enthält Schätzwerte' : ''}</p>
</div>
