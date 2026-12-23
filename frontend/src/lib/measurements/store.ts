import { writable } from 'svelte/store';
import { loadRows, saveRow } from './api';
import type { MeasurementRow, MeasurementWrite } from './types';

type State = { status: 'loading' | 'ready' | 'failed' | 'saved-stale'; rows: MeasurementRow[] };

// One instance per mounted private route. Never reuse a snapshot across logins.
export function createMeasurements() {
  const data = writable<State>({status:'loading', rows:[]});
  let request: AbortController | undefined;
  let snapshot: Awaited<ReturnType<typeof loadRows>> | undefined;

  function clear() {
    request?.abort();
    request = undefined;
    snapshot = undefined;
    data.set({status:'loading', rows:[]});
  }

  async function load(saved = false) {
    clear();
    const active = request = new AbortController();
    try {
      const result = await loadRows(active.signal);
      if (active.signal.aborted) return;
      snapshot = result;
      data.set({status:'ready',rows:result.rows});
    } catch {
      if (!active.signal.aborted) data.set({status:saved ? 'saved-stale' : 'failed',rows:[]});
    }
  }

  async function save(input: MeasurementWrite) {
    if (!snapshot || !request) throw new Error('Messreihe nicht geladen');
    const signal = request.signal;
    await saveRow(input, snapshot.etag, signal);
    if (!signal.aborted) await load(true);
  }

  return { subscribe:data.subscribe, load, save, clear };
}
