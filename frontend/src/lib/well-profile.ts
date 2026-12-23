import { privateRequest } from './private-api';

export type Measure = { qualitaet: 'gemessen' | 'geschaetzt'; wert: number }
  | { qualitaet: 'geschaetzt'; min: number; max: number };
export type Phase = {
  gueltigAb: string; grund: string; bauart: string; material?: string;
  messpunktBeschreibung: string; tiefe: Measure; pumpenoberkante?: Measure;
  ansaugkante?: Measure; innendurchmesser?: Measure;
};
export type Profile = { aktuellGueltigAb: string | null; zustaende: Phase[] };
export type Snapshot = { profile: Profile; etag: string } | null;
export type Action = 'create' | 'add' | 'correct';

export class ProfileError extends Error {
  constructor(public code: string, public field?: string) { super(code); }
}

async function failure(response: Response): Promise<ProfileError> {
  if (response.status === 412) return new ProfileError('CONFLICT');
  if (response.status === 401 || response.status === 403) return new ProfileError('ACCESS_DENIED');
  if (response.status === 409 || response.status === 422 || response.status === 404) {
    const body = await response.json().catch(() => ({}));
    if (typeof body.code === 'string') return new ProfileError(body.code, body.field);
  }
  return new ProfileError('PROFILE_UNAVAILABLE');
}

export async function readProfile(signal?: AbortSignal): Promise<Snapshot> {
  const response = await privateRequest('/well', 'GET', undefined, undefined, signal);
  if (!response.ok) {
    const error = await failure(response);
    if (response.status === 404 && error.code === 'PROFILE_NOT_FOUND') return null;
    throw error;
  }
  const etag = response.headers.get('ETag');
  const profile = await response.json() as Profile;
  if (!etag || !Array.isArray(profile.zustaende) || !profile.zustaende.length) {
    throw new ProfileError('PROFILE_UNAVAILABLE');
  }
  return { profile, etag };
}

export async function saveProfile(snapshot: Snapshot, action: Action, phase: Phase, signal?: AbortSignal) {
  const response = await privateRequest('/well', 'PUT', snapshot, JSON.stringify({ action, phase }), signal);
  if (!response.ok) throw await failure(response);
}

export type MeasureInput = { mode: 'unknown' | 'gemessen' | 'geschaetzt' | 'range'; value: string; max: string };

export function measureInput(measure?: Measure): MeasureInput {
  if (!measure) return { mode: 'unknown', value: '', max: '' };
  if ('min' in measure) return { mode: 'range', value: String(measure.min), max: String(measure.max) };
  return { mode: measure.qualitaet, value: String(measure.wert), max: '' };
}

function decimal(text: string, field: string): number {
  const clean = text.trim();
  if (!/^[+-]?\d+(?:[.,]\d+)?$/.test(clean)) throw new ProfileError('INVALID_NUMBER', field);
  const number = Number(clean.replace(',', '.'));
  if (!Number.isFinite(number)) throw new ProfileError('INVALID_NUMBER', field);
  return number;
}

export function parseMeasure(input: MeasureInput, field: string, required = false, positive = false): Measure | undefined {
  if (input.mode === 'unknown') {
    if (required) throw new ProfileError('MISSING_FIELD', field);
    return undefined;
  }
  const value = decimal(input.value, field);
  if (positive && value <= 0) throw new ProfileError('INVALID_POSITIVE', field);
  if (input.mode === 'range') {
    const max = decimal(input.max, field);
    if (max < value) throw new ProfileError('INVALID_RANGE', field);
    return { qualitaet: 'geschaetzt', min: value, max };
  }
  return { qualitaet: input.mode, wert: value };
}

export function formatMeasure(measure?: Measure) {
  if (!measure) return 'Unbekannt';
  const display = (n: number) => n.toLocaleString('de-AT', { maximumFractionDigits: 12, useGrouping: false });
  if ('min' in measure) return `ca. ${display(measure.min)}–${display(measure.max)} m`;
  return `${measure.qualitaet === 'geschaetzt' ? 'ca. ' : ''}${display(measure.wert)} m`;
}
