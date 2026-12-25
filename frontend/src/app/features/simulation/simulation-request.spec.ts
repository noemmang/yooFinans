import { describe, expect, it } from 'vitest';
import { SimulationSetup, toRequests, validWeights , toSaveRequest, toSetup } from './simulation-request';

// Cubre la validación del reparto y las peticiones que salen del formulario
describe('simulation request', () => {
  const setup = (weights: [number | null, number | null][]): SimulationSetup => ({
    amount: 100,
    frequency: 'QUARTERLY',
    from: '2026-08-01',
    to: '',
    feeFixed: 1,
    feePercent: 0,
    weights: weights.map(([a, b], i) => ({ instrumentId: i + 1, a, b })),
  });

  it('accepts a single allocation that adds up to 100', () => {
    expect(
      validWeights(
        setup([
          [33.33, null],
          [33.33, null],
          [33.34, null],
        ]),
      ),
    ).toBe(true);
  });

  it('rejects allocations that do not add up to 100', () => {
    expect(validWeights(setup([[90, null]]))).toBe(false);
    expect(validWeights(setup([[100, 40]]))).toBe(false);
    expect(validWeights(setup([[null, 100]]))).toBe(false);
  });

  it('builds one request per filled allocation without zero weights or empty end date', () => {
    const [a, b, ...rest] = toRequests(
      setup([
        [100, 50],
        [0, 50],
      ]),
    );
    expect(rest).toEqual([]);
    expect(a.allocations).toEqual([{ instrumentId: 1, percent: 100 }]);
    expect(b.allocations).toHaveLength(2);
    expect('to' in a).toBe(false);
    expect([a.frequency, b.frequency]).toEqual(['QUARTERLY', 'QUARTERLY']);
  });

  it('builds only one request when the second allocation is empty', () => {
    expect(toRequests(setup([[100, null]]))).toHaveLength(1);
  });
});

// Cubre lo que se envía al guardar y la vuelta a la configuración
describe('saved simulation', () => {
  const setup: SimulationSetup = {
    amount: 200, frequency: 'MONTHLY', from: '2026-01-01', to: '', feeFixed: 0, feePercent: 0,
    weights: [{ instrumentId: 1, a: 100, b: null }, { instrumentId: 2, a: null, b: null }],
  };

  it('omits an empty end date and unused instruments', () => {
    const request = toSaveRequest('Plan', setup);

    expect('to' in request).toBe(false);
    expect(request.weights).toEqual([{ instrumentId: 1, a: 100, b: null }]);
    expect(toSetup({ id: 5, ...request, to: null }).to).toBe('');
  });
});
