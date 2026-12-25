import {expect,it} from 'vitest';
import {sharedSpan,extentOf,ratio,scale,caption,ticks,magnify,position} from './chart';
import {day,type Point} from './model';
const point=(value:number,at=0):Point=>({at,value,label:'',detail:''});
it('legt Einzelwerte in die Mitte und verkürzt leere Ränder',()=>{
  const a=Date.parse('2031-05-04'), b=a+5*day;
  expect(ratio(a,extentOf([point(42,a)])!)).toBe(.5);
  const span=extentOf([point(78,a),point(42,b),{at:b+day,label:'',detail:''}],{from:'2030-10-01',to:'2031-09-30'})!;
  expect(span).toEqual({start:a,end:b});
  expect(ratio(a+day,span)).toBeCloseTo(.2);
  expect(magnify(span,b)).toEqual({start:b-2.5*day,end:b});
  expect(extentOf([])).toBeUndefined();
});
it('berücksichtigt nur überlappende Monatsintervalle',()=>{
  const p={...point(1),next:31*day};
  const span=extentOf([p],{from:'1970-01-20',to:'1970-02-20'})!;
  expect(span).toEqual({start:19*day,end:31*day-1});
  expect(ratio(position(p,span),span)).toBeCloseTo(.5);
});
it('liefert lesbare Skalen für Null, konstante, geschätzte und eng benachbarte Werte',()=>{
  for(const values of [[0],[42,78],[312.041,312.047],[312.041],[0,.001]]) {
    const s=scale(values.map(v=>point(v)),'m')!;
    expect(s.low).toBeLessThanOrEqual(Math.min(...values)+1e-8);
    expect(s.high).toBeGreaterThanOrEqual(Math.max(...values)-1e-8);
    expect(new Set(s.ticks.map(t=>t.label)).size).toBe(s.ticks.length);
    expect(s.ticks.length).toBeGreaterThanOrEqual(4);
  }
  expect(scale([{...point(2),high:39}],'cm')!.high).toBeGreaterThanOrEqual(39);
});
it('hält Zeitmarken über einen Jahreswechsel lesbar',()=>{
  const span={start:Date.parse('2030-12-29'),end:Date.parse('2031-01-04')};
  expect(caption(span)).toBe('29.12.2030 – 04.01.2031');
  expect(ticks(span,205)).toHaveLength(3);
  expect(ticks(span,900)).toHaveLength(5);
});
it('DG-08 uses calendar bounds independent of response order',()=>{
  const period={from:'2025-12-26',to:'2026-12-25'};
  const span=sharedSpan([point(1,Date.parse('2026-07-01'))],[
    {id:'1',DAY:{first:'2025-12-01',last:period.to},MONTH:{first:'1991-01-01',last:'2024-12-01'}}
  ],period)!;
  expect(caption(span)).toBe('26.12.2025 – 25.12.2026');
  expect(ticks(span,205).map(t=>t.label)).toEqual(['12/2025','06/2026','12/2026']);
  expect(ticks({...span,start:Date.parse('1991-01-01')},205)[0].label).toBe('1991');
});
