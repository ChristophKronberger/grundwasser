import { stationData } from '../private-api';
import { windows,monthly,publicPoints,type Month,type Coverage,type Plot,type Range,type Raw,type Window } from './model';

type Station = {id:string;months:Month[];points:Raw[]};
export type Source = 'history'|'series';
export type Result = {plots:Plot[];failed:boolean;loading:boolean};

// Each mounted analysis owns its cache. A window is shared by all selected stations.
export function loader() {
  const cache = new Map<string,Station[]>();
  return async (source:Source,edges:Coverage[],range:Range,period:Window,signal:AbortSignal):Promise<Result>=>{
    const groups=new Map<string,Station>();
    let failed=false;
    const requests=windows(edges,source,period);
    const batches:Station[][]=[];
    let cursor=0;
    async function worker(){
      while(!signal.aborted && cursor<requests.length){
        const index=cursor++;
        const window=requests[index];
        const key=source+window.from+window.to;
        try {
          const stations=cache.get(key)??await stationData<Station>(source,signal,window);
          if(signal.aborted)return;
          cache.set(key,stations);
          batches[index]=stations;
        } catch {
          if(!signal.aborted)failed=true;
        }
      }
    }
    await Promise.all(Array.from({length:Math.min(4,requests.length)},worker));
    for(const station of batches.flat()) {
      const group=groups.get(station.id)??{id:station.id,points:[],months:[]};
      if(source==='history')group.months.push(...station.months);
      else group.points.push(...station.points);
      groups.set(station.id,group);
    }
    const plots=Array.from(groups.values(),s=>source==='history'
      ? {title:'eHYD · '+s.id,unit:'m ü.A.',points:monthly(s.months)}
      : {title:'OÖ · '+s.id,unit:'m',points:publicPoints(s.points,range)});
    return {plots:plots.filter(p=>p.points.some(v=>v.value!=null)),failed,loading:false};
  };
}
