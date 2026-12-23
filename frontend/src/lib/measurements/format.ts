import type { Measure } from './types';

const decimal = new Intl.NumberFormat('de-AT', { maximumFractionDigits: 2 });

export function formatCm(value: Measure): string {
  if (!value) return 'unbekannt';
  const low = decimal.format(value.min);
  const height = value.interval ? low + ' bis ' + decimal.format(value.max) : low;
  return (value.estimated ? 'geschätzt ' : '') + height + ' cm';
}

export function dateLabel(iso: string) {
  return iso.split('-').reverse().join('.');
}

export function explanation(code: string | null) {
  if (!code) return '';
  if (code === 'MISSING_SUCTION') return 'Die Lage der Saugstelle ist unbekannt.';
  if (code === 'MISSING_PROFILE' || code === 'BEFORE_FIRST_STATE') return 'Für diesen Tag fehlt die Brunnenkonfiguration.';
  return 'Der Abstich passt nicht zur Brunnentiefe. Bitte prüfe die Angaben.';
}
