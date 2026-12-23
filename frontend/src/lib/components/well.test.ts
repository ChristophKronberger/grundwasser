import { expect, it } from 'vitest';
import { render } from 'svelte/server';
import Well from './Well.svelte';
import WellSummary from './WellSummary.svelte';
import type { MeasurementRow } from '../measurements/types';

it('kennzeichnet geschätzte Wassersäule und unbekannte Pumpenposition', () => {
  const reading: MeasurementRow = {date:'2032-05-01',time:'12:00',depthM:'6.25',
    waterCm:{min:190,max:190,interval:false,estimated:true}, usableCm:null,
    changeCm:null,pumpCoverCm:null,suctionCoverCm:null,reasonCode:'MISSING_SUCTION'};
  const summary = render(WellSummary, { props: { latest: reading } }).body;
  expect(summary).toContain('geschätzt 190 cm');
  expect(summary.match(/unbekannt/g)?.length).toBeGreaterThanOrEqual(2);
  const diagram = render(Well, { props: { reading } }).body;
  expect(diagram).not.toContain('>Pumpe<');
  expect(diagram).not.toContain('>Ansaugung<');
});

it('PU-02 zeigt bei Intervallen und widersprüchlicher Lage keinen Pumpenkörper', () => {
  const cm = (min:number) => ({min,max:min,estimated:false,interval:false});
  for (const pumpCoverCm of [{...cm(10),max:30,interval:true}, cm(80)]) {
    const reading = {date:'2032-05-01',time:'12:00',depthM:'6.25',waterCm:cm(120),
      usableCm:cm(60),changeCm:null,pumpCoverCm,suctionCoverCm:cm(60),reasonCode:null};
    const diagram = render(Well, { props: { reading } }).body;
    expect(diagram).not.toContain('data-part="pump"');
    expect(diagram).toContain('>Ansaugung<');
  }
});
