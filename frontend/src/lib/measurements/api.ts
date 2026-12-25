import { privateRequest } from '../private-api';
import type { MeasurementRow, MeasurementWrite } from './types';

export class MeasurementError extends Error {
  constructor(public status: number, public field?: string, public code?: string) {
    super('Messanfrage fehlgeschlagen');
  }
}

export async function loadRows(signal: AbortSignal) {
  const response = await privateRequest('/measurements', 'GET', null, undefined, signal);
  if (!response.ok) throw new MeasurementError(response.status);
  const { rows } = await response.json() as {rows: MeasurementRow[]};
  const etag = response.headers.get('etag');
  if (!Array.isArray(rows) || (rows.length && !etag && !rows.every(row=>typeof row.currentPhase==='boolean'))) throw new MeasurementError(503);
  return { rows, etag };
}

export async function saveRow(input: MeasurementWrite, etag: string | null, signal: AbortSignal) {
  const response = await privateRequest('/measurements', 'PUT', etag ? {etag} : null, JSON.stringify(input), signal);
  if (response.status !== 204) {
    const body = await response.json().catch(() => ({}));
    throw new MeasurementError(response.status, body?.field, body?.code);
  }
}
