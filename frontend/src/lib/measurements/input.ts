/** Decimal text avoids changing precision on the trip to the API. */
export function parseDepthM(text: string): string | null {
  const trimmed = text.trim();
  return /^[0-9]+(?:[.,][0-9]+)?$/.test(trimmed) ? trimmed.replace(',', '.') : null;
}
