const vienna = new Intl.DateTimeFormat('de-AT', {
  timeZone: 'Europe/Vienna', year: 'numeric', month: '2-digit', day: '2-digit',
  hourCycle: 'h23', hour: '2-digit', minute: '2-digit'
});

export function viennaNow(now: Date) {
  const { year, month, day, hour, minute } = Object.fromEntries(
    vienna.formatToParts(now).map(({ type, value }) => [type, value])
  );
  return { date: [year, month, day].join('-'), time: [hour, minute].join(':') };
}

// Subtract calendar dates, avoiding 23- and 25-hour local days.
export function readingAge(date: string, now: Date): string {
  const days = (Date.parse(date) - Date.parse(viennaNow(now).date)) / 86_400_000;
  return new Intl.RelativeTimeFormat('de-AT', { numeric: 'auto' }).format(days, 'day');
}
