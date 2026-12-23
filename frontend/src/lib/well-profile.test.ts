import { expect, it } from 'vitest';
import { measureInput, parseMeasure, formatMeasure, ProfileError } from './well-profile';

it('akzeptiert Dezimalkomma und Dezimalpunkt sowie gemessene und geschätzte Werte', () => {
  expect(parseMeasure({ mode:'gemessen', value:'7,25', max:'' }, 'tiefe', true, true))
    .toEqual({ qualitaet:'gemessen', wert:7.25 });
  expect(parseMeasure({ mode:'geschaetzt', value:'7.25', max:'' }, 'tiefe'))
    .toEqual({ qualitaet:'geschaetzt', wert:7.25 });
  expect(parseMeasure({ mode:'range', value:'6,5', max:'7.5' }, 'tiefe'))
    .toEqual({ qualitaet:'geschaetzt', min:6.5, max:7.5 });
});

it('unterscheidet unbekannte Werte und Null, validiert fehlende und umgekehrte Werte', () => {
  expect(parseMeasure(measureInput(), 'pumpenoberkante')).toBeUndefined();
  expect(parseMeasure({ mode:'gemessen', value:'0', max:'' }, 'pumpenoberkante'))
    .toEqual({ qualitaet:'gemessen', wert:0 });
  for (const draft of [
    { mode:'range', value:'7', max:'6' } as const,
    { mode:'gemessen', value:'0', max:'' } as const,
    { mode:'gemessen', value:'-', max:'' } as const,
    measureInput()
  ]) expect(() => parseMeasure(draft, 'tiefe', true, true)).toThrow(ProfileError);
  expect(formatMeasure(undefined)).toBe('Unbekannt');
  expect(formatMeasure({ qualitaet:'geschaetzt', min:6.5, max:7.5 })).toBe('ca. 6,5–7,5 m');
});
