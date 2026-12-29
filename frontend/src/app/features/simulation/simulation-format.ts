type Translate = (key: string, params?: Record<string, unknown>) => string;

// Meses escritos como años y meses en el idioma activo
export function duration(months: number, t: Translate): string {
  const years = Math.floor(months / 12);
  const rest = months % 12;
  const parts = [];
  if (years) parts.push(t(years === 1 ? 'simulation.oneYear' : 'simulation.years', { count: years }));
  if (rest || !years) parts.push(t(rest === 1 ? 'simulation.oneMonth' : 'simulation.months', { count: rest }));
  return parts.join(' ');
}
