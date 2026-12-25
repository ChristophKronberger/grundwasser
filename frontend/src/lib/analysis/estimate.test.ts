import {it,expect} from 'vitest';
import {estimate,median} from './estimate';
import {publicPoints,connected} from './model';
import type {MeasurementRow} from '../measurements/types';

const rows=[50,51,12,53,54,55].map((min,i)=>({
  date:'2020-04-0'+(i+1),usableCm:{min,max:min,estimated:false,interval:false}
} as MeasurementRow));
const days=publicPoints(rows.map((r,i)=>({time:r.date,resolution:'DAY',quality:'SOURCE',hours:0,value:100+i/100})),'year');
it('WS-01 tolerates an outlier without dropping the reading',()=>{
  const result=estimate(rows,days,rows[0].date)!;
  expect(result.count).toBe(6);
  expect(result.worst).toBe(40);
  expect(result.latest.value).toBe(55);
  expect(median([3,5,1,7])).toBe(4);
  expect(days[0].detail).not.toContain('unvollständig');
});
it('WS-04 excludes old phases, estimates and incomplete days',()=>{
  expect(estimate(rows,days,rows[2].date)).toBeUndefined();
  expect(estimate(rows.map(r=>({...r,usableCm:{...r.usableCm!,estimated:true}})),days,'')).toBeUndefined();
  const result=estimate(rows,days.map((p,i)=>i===1?{...p,complete:false}:p),rows[0].date)!;
  expect(result.count).toBe(5);
  expect(connected(result.points[0],result.points[1])).toBe(false);
});
