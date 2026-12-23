import { describe, expect, it } from 'vitest';
import { readingAge, viennaNow } from './dates';
import { formatCm } from './format';
import { parseDepthM } from './input';
import { selectRange } from './range';
import type { Measure, MeasurementRow, MeasurementWrite } from './types';

const single = { min: 60, max: 60, estimated: false, interval: false } satisfies Measure;
const span = { min: 0, max: 20, estimated: true, interval: true } satisfies Measure;
const reading = { date: '2032-06-08', time: '14:35', depthM: '6.20' };
const row: MeasurementRow = {
  ...reading, usableCm: single, waterCm: span, pumpCoverCm: null, suctionCoverCm: single, changeCm: null, reasonCode: null
};

describe('Wiener Kalendertage', () => {
  it.each([
    ['2032-06-07T22:05:59Z', '2032-06-08'],
    ['2032-01-07T23:05:01Z', '2032-01-08']
  ])('belegt das Formular bei %s vor', (instant, date) => {
    const write: MeasurementWrite = { mode: 'create', ...viennaNow(new Date(instant)), depthM: '6.20' };
    expect(write).toMatchObject({ date, time: '00:05' });
  });

  it('zählt Tage statt Stunden', () => {
    const now = new Date('2032-06-17T22:05Z');
    expect(readingAge('2032-06-18', now)).toBe('heute');
    expect(readingAge('2032-06-17', now)).toBe('gestern');
    expect(readingAge(row.date, now)).toBe('vor 10 Tagen');
    expect(readingAge('2026-03-29', new Date('2026-03-29T22:10Z'))).toBe('gestern');
    expect(readingAge('2026-10-25', new Date('2026-10-25T23:10Z'))).toBe('gestern');
  });
});

describe('Verlauf', () => {
  const rows = ['2032-03-30', '2032-03-24', '2032-03-23', '2032-03-01', '2032-02-29']
    .map((date, index) => ({ ...row, date, usableCm: index === 0 ? null : single }));
  it('behält den letzten Tag ohne Nutzwert als Anker', () => {
    expect(selectRange(rows, '7').map(r => r.date)).toEqual(['2032-03-24', '2032-03-30']);
    expect(selectRange(rows).map(r => r.date)).toEqual(['2032-03-01','2032-03-23','2032-03-24','2032-03-30']);
    expect(selectRange(rows, '30')).toEqual(selectRange(rows));
  });
  it('begrenzt den Vorjahrestag bei Schaltjahren', () => {
    const days = ['2031-02-28','2031-03-01','2032-02-29'].map(date => ({ date }));
    expect(selectRange(days, 'year')).toEqual(days.slice(1));
  });
  it('sortiert Gesamt ohne die Eingabe zu ändern', () => {
    expect(selectRange(rows, 'all')).toEqual([...rows].reverse());
    expect(rows[0].date).toBe('2032-03-30');
    expect(selectRange([], 'year')).toEqual([]);
  });
});

it('trennt unbekannt, Null, Schätzung und Bereich', () => {
  expect(formatCm(row.pumpCoverCm)).toBe('unbekannt');
  expect(formatCm({ ...single, min: 0, max: 0 })).toBe('0 cm');
  expect(formatCm({ ...single, estimated: true })).toBe('geschätzt 60 cm');
  expect(formatCm(span)).toBe('geschätzt 0 bis 20 cm');
});

it('behält Dezimalstellen ohne Gleitkommaumwandlung', () => {
  for (const value of ['6,25', '6.25']) expect(parseDepthM(value)).toBe('6.25');
  expect(parseDepthM(' 6,200 ')).toBe('6.200');
  expect(parseDepthM('0')).toBe('0');
  for (const invalid of ['', ' ', '-1', '6,2.5', '1e3', '2.', '1 234']) expect(parseDepthM(invalid)).toBeNull();
});
