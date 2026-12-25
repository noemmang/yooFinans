import { ContributionFrequency, SaveSimulationRequest, SavedSimulation, SimulationRequest } from '../../core/api/api.models';

// Datos del formulario: lo común a los dos repartos y el porcentaje de cada instrumento en A y en B
export interface SimulationSetup {
  amount: number;
  frequency: ContributionFrequency;
  from: string;
  to: string;
  feeFixed: number;
  feePercent: number;
  weights: { instrumentId: number; a: number | null; b: number | null }[];
}

type Side = 'a' | 'b';

// Suma en centésimas para que los decimales no descuadren el 100 %
export function totalPercent(setup: SimulationSetup, side: Side): number {
  return setup.weights.reduce((sum, w) => sum + Math.round((w[side] ?? 0) * 100), 0) / 100;
}

// A es obligatorio y suma 100; B puede quedar vacío y, si se rellena, también suma 100
export function validWeights(setup: SimulationSetup): boolean {
  const b = totalPercent(setup, 'b');
  return totalPercent(setup, 'a') === 100 && (b === 0 || b === 100);
}

// Una petición por reparto relleno, sin los instrumentos a 0
export function toRequests(setup: SimulationSetup): SimulationRequest[] {
  const { amount, frequency, from, to, feeFixed, feePercent, weights } = setup;
  return (['a', 'b'] as const)
    .map((side) =>
      weights
        .filter((w) => (w[side] ?? 0) > 0)
        .map((w) => ({ instrumentId: w.instrumentId, percent: w[side]! })),
    )
    .filter((allocations) => allocations.length > 0)
    .map((allocations) => ({
      amount,
      frequency,
      from,
      ...(to ? { to } : {}),
      feeFixed,
      feePercent,
      allocations,
    }));
}

// Cuerpo para guardar: sin fecha final si está vacía y sin instrumentos fuera de ambos repartos
export function toSaveRequest(name: string, setup: SimulationSetup): SaveSimulationRequest {
  const { to, weights, ...rest } = setup;
  return {
    name,
    ...rest,
    ...(to ? { to } : {}),
    weights: weights
      .filter((w) => (w.a ?? 0) > 0 || (w.b ?? 0) > 0)
      .map((w) => ({ instrumentId: w.instrumentId, a: w.a || null, b: w.b || null })),
  };
}

export function toSetup({ amount, frequency, from, to, feeFixed, feePercent, weights }: SavedSimulation): SimulationSetup {
  return { amount, frequency, from, to: to ?? '', feeFixed, feePercent, weights };
}
