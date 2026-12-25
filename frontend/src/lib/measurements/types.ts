export type Measure = {
  min: number;
  max: number;
  estimated: boolean;
  interval: boolean;
} | null;

export type Reading = {
  date: string; // YYYY-MM-DD in Europe/Vienna
  time: string; // HH:mm
  depthM: string; // keep the original precision
};

export type MeasurementRow = Reading & {
  currentPhase?: boolean;
  waterCm: Measure;
  usableCm: Measure;
  pumpCoverCm: Measure;
  suctionCoverCm: Measure;
  changeCm: Measure;
  reasonCode: string | null;
};

export type MeasurementWrite = Reading & { mode: 'create' | 'correct' };
