import type { Reading } from './types';

export type Period = '7' | '30' | 'year' | 'all';
export const defaultPeriod: Period = '30';

/** Return chart points in calendar order, anchored to the last reading even without a usable height. */
export function selectRange<T extends Pick<Reading, 'date'>>(rows: readonly T[], period: Period = defaultPeriod): T[] {
  const sorted = [...rows].sort((a, b) => a.date.localeCompare(b.date));
  const last = sorted.at(-1);
  if (!last || period === 'all') return sorted;

  const cutoff = new Date(last.date + 'T00:00:00Z');
  if (period === 'year') {
    const month = cutoff.getUTCMonth();
    cutoff.setUTCFullYear(cutoff.getUTCFullYear() - 1);
    if (cutoff.getUTCMonth() !== month) cutoff.setUTCDate(0); // Feb 29 → Feb 28
  } else {
    cutoff.setUTCDate(cutoff.getUTCDate() - Number(period));
  }
  const exclusiveStart = cutoff.toISOString().slice(0, 10);
  return sorted.filter(row => row.date > exclusiveStart);
}
