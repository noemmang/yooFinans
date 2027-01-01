import { describe, expect, it } from 'vitest';
import { SIMULATIONS, toRequest, typeOf, valueOf } from './simulation-types';

// Cubre el montaje de la petición y las reglas entre campos
describe('simulation types', () => {
  it('nests plan fields and leaves out the empty ones', () => {
    const request = toRequest('GOAL', { targetAmount: 1000, 'planA.monthly': 100, 'planB.monthly': null });

    expect(request).toEqual({ goal: { targetAmount: 1000, planA: { monthly: 100 } } });
    expect(typeOf(request)).toBe('GOAL');
    expect(valueOf(request, 'GOAL', 'planA.monthly')).toBe(100);
  });

  it('sends the inflation only when it is filled in', () => {
    expect(toRequest('COMPOUND', { inflation: null })).toEqual({ compound: {} });
    expect(toRequest('COMPOUND', { inflation: 2 })).toEqual({ compound: { inflation: 2 } });
  });

  it('asks for exactly one of price or down payment', () => {
    expect(SIMULATIONS.HOME.check({ price: 1, downPayment: 1 })).toBe('priceOrDown');
    expect(SIMULATIONS.HOME.check({ price: 1, monthlySaving: 100 })).toBeNull();
    expect(SIMULATIONS.HOME.check({ price: 1, mortgageYears: 30 })).toBe('mortgageRate');
  });
});
