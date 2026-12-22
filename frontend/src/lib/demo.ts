export type Reading = {
  date: string;
  time: string;
  depth: number | null;
  water: number | null;
  pump: number | null;
  intake: number | null;
  estimated?: boolean;
};

export const readings: Reading[] = [
  { date: '2031-06-12', time: '17:00', depth: 6.1, water: 190, pump: null, intake: null, estimated: true },
  { date: '2031-12-10', time: '17:00', depth: 5.84, water: 216, pump: 116, intake: 156 },
  { date: '2032-03-10', time: '17:00', depth: 5.7, water: 230, pump: 130, intake: 170 },
  { date: '2032-06-10', time: '17:00', depth: 6.25, water: 175, pump: 75, intake: 115 },
  { date: '2032-09-10', time: '17:00', depth: 6.39, water: 161, pump: 61, intake: 101 },
  { date: '2032-11-25', time: '17:00', depth: 6.46, water: 154, pump: 54, intake: 94 },
  { date: '2032-11-29', time: '17:00', depth: 6.51, water: 149, pump: 49, intake: 89 },
  { date: '2032-12-03', time: '17:00', depth: null, water: null, pump: null, intake: null },
  { date: '2032-12-07', time: '17:00', depth: 6.6, water: 140, pump: 40, intake: 80 },
  { date: '2032-12-11', time: '17:00', depth: 6.72, water: 128, pump: 28, intake: 68 },
  { date: '2032-12-16', time: '17:00', depth: 6.8, water: 120, pump: 20, intake: 60 },
  { date: '2032-12-21', time: '16:30', depth: 6.68, water: 132, pump: 32, intake: 72 }
];

export const stations = [
  { name: 'Beispielstation A', value: 312.48, unit: 'm', timestamp: '2032-12-21T15:00:00Z' },
  { name: 'Beispielstation B', value: 296.12, unit: 'm ü. A.', timestamp: '2032-11-30T12:00:00Z' }
];

export const number = (value: number) => new Intl.NumberFormat('de-AT', { maximumFractionDigits: 2 }).format(value);
export const measure = (value: number | null, unit: string, estimated = false) =>
  value === null ? 'Unbekannt' : (estimated ? 'ca. ' : '') + number(value) + ' ' + unit;
export const dateLabel = (date: string) => new Intl.DateTimeFormat('de-AT', { dateStyle: 'medium', timeZone: 'UTC' }).format(new Date(date + 'T12:00:00Z'));
export const timestampLabel = (timestamp: string) => new Intl.DateTimeFormat('de-AT', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Europe/Vienna' }).format(new Date(timestamp));
export const sorted = (rows: Reading[]) => [...rows].sort((a, b) => a.date.localeCompare(b.date));
export function summary(rows: Reading[]) {
  const valid = sorted(rows).filter(row => row.water !== null);
  const latest = valid.at(-1);
  const previous = valid.at(-2);
  return { latest, change: latest && previous && Boolean(latest.estimated) === Boolean(previous.estimated) ? latest.water! - previous.water! : null };
}
export type Range = '30' | 'year' | 'all';
export function selectRange(rows: Reading[], range: Range) {
  const ordered = sorted(rows);
  if (!ordered.length || range === 'all') return ordered;
  const end = new Date(ordered.at(-1)!.date + 'T00:00:00Z');
  const start = new Date(end);
  if (range === '30') start.setUTCDate(start.getUTCDate() - 29);
  else {
    start.setUTCFullYear(start.getUTCFullYear() - 1);
    // February 29 maps to the final day of February in a non-leap year.
    if (start.getUTCMonth() !== end.getUTCMonth()) start.setUTCDate(0);
    start.setUTCDate(start.getUTCDate() + 1);
  }
  return ordered.filter(row => row.date >= start.toISOString().slice(0, 10));
}
export function segments(rows: Reading[]): Reading[][] {
  const result: Reading[][] = [];
  let current: Reading[] = [];
  for (const row of sorted(rows)) {
    if (row.water === null) {
      if (current.length) result.push(current);
      current = [];
    } else current.push(row);
  }
  if (current.length) result.push(current);
  return result;
}
