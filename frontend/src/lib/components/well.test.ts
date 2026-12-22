import { expect, it } from 'vitest';
import { render } from 'svelte/server';
import Well from './Well.svelte';
import WellSummary from './WellSummary.svelte';
import { readings } from '../demo';

it('kennzeichnet geschätzte Wassersäule und unbekannte Pumpenposition', () => {
  const reading = readings[0];
  const summary = render(WellSummary, { props: { latest: reading, change: null } }).body;
  expect(summary).toContain('ca. 190 cm');
  expect(summary.match(/Unbekannt/g)).toHaveLength(2);
  const diagram = render(Well, { props: { reading } }).body;
  expect(diagram).not.toContain('>Pumpe<');
  expect(diagram).not.toContain('>Ansaugung<');
});
