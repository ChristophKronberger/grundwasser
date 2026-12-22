import { describe, expect, it } from 'vitest';
import { readings, measure, dateLabel, timestampLabel, summary, selectRange, segments } from './demo';

describe('Demozeitreihe', () => {
  it('enthält einen historischen Verlauf mit Lücke und letzten Werten', () => {
    expect(readings[0].date < '2031-12-21').toBe(true);
    expect(readings.some(r=>r.water===null)).toBe(true);
    expect(readings.slice(-2).map(r=>r.water)).toEqual([120,132]);
  });
  it('formatiert Einheiten, Ortszeit und unbekannte Werte', () => {
    expect(measure(6.25,'m')).toBe('6,25 m');
    expect(measure(100,'cm',true)).toBe('ca. 100 cm');
    expect(measure(null,'cm')).toBe('Unbekannt');
    expect(dateLabel('2032-12-21')).toContain('2032');
    expect(timestampLabel('2032-12-21T15:00:00Z')).toContain('16:00');
  });
  it('wählt den letzten Wert und die vergleichbare Vormessung', () => {
    expect(summary([...readings].reverse()).change).toBe(12);
    expect(summary([readings.at(-1)!]).change).toBeNull();
  });
  it('filtert nach festen Kalendergrenzen', () => {
    const row=readings.at(-1)!;
    const rows=['2031-12-21','2031-12-22','2032-11-21','2032-11-22','2032-12-21'].map(date=>({...row,date}));
    expect(selectRange(rows,'30').map(r=>r.date)).toEqual(['2032-11-22','2032-12-21']);
    expect(selectRange(rows,'year').length).toBe(4);
    expect(selectRange(rows,'all').length).toBe(5);
  });
  it('verbindet keine expliziten Datenlücken', () => {
    expect(segments(readings)).toHaveLength(2);
    expect(segments(readings).flat().every(r=>r.water!==null)).toBe(true);
  });
});
