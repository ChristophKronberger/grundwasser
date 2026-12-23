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
