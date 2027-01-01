import { SimulationRequest, SimulationType } from '../../core/api/api.models';

export type FieldValue = number | string | null;
export type FieldValues = Record<string, FieldValue>;

export interface Field {
  // Ruta del dato en la petición, con punto si va dentro de un plan
  key: string;
  kind: 'money' | 'percent' | 'integer' | 'frequency';
  min: number;
  max: number;
  value: FieldValue;
  optional?: boolean;
}

export interface SimulationDefinition {
  requestKey: keyof SimulationRequest;
  groups: { title?: string; fields: Field[] }[];
  // Reglas entre campos; devuelve la clave del aviso o null
  check: (values: FieldValues) => string | null;
}

const money = (key: string, value: FieldValue = null, optional = false, min = 0): Field =>
  ({ key, kind: 'money', min, max: 10_000_000, value, optional });
const percent = (key: string, min: number, max: number, value: FieldValue = null, optional = false): Field =>
  ({ key, kind: 'percent', min, max, value, optional });
const integer = (key: string, min: number, max: number, value: FieldValue = null, optional = false): Field =>
  ({ key, kind: 'integer', min, max, value, optional });
// Inflación anual opcional: vacía, el cálculo no cambia
const inflation = () => percent('inflation', -10, 50, null, true);
const given = (value: FieldValue | undefined) => value !== null && value !== undefined && value !== '';

const plan = (name: 'planA' | 'planB') => ({
  title: name,
  fields: [money(`${name}.initial`, 0), money(`${name}.monthly`), percent(`${name}.annualRate`, -50, 50)],
});

// Datos que pide cada tipo, con los mismos límites que la API. Los supuestos van vacíos: los escribe el usuario
export const SIMULATIONS: Record<SimulationType, SimulationDefinition> = {
  RETIREMENT: {
    requestKey: 'retirement',
    groups: [
      {
        title: 'plan',
        fields: [
          integer('currentAge', 16, 90),
          integer('retirementAge', 17, 100, 65),
          money('savings', 0),
          money('monthly'),
          percent('annualRate', -50, 50),
          percent('inflation', -10, 50),
        ],
      },
      {
        title: 'wish',
        fields: [
          money('monthlyIncome', null, true, 0.01),
          money('targetAmount', null, true, 0.01),
          percent('withdrawalRate', 0.5, 20, 4),
        ],
      },
    ],
    check: (v) => {
      if (Number(v['retirementAge']) <= Number(v['currentAge'])) return 'retirementAge';
      return given(v['monthlyIncome']) && given(v['targetAmount']) ? 'oneTarget' : null;
    },
  },
  COMPOUND: {
    requestKey: 'compound',
    groups: [
      {
        fields: [
          money('initial', 0),
          money('contribution'),
          { key: 'frequency', kind: 'frequency', min: 0, max: 0, value: 'MONTHLY' },
          percent('annualRate', -50, 50),
          integer('years', 1, 60),
          inflation(),
        ],
      },
      { title: 'variations', fields: [percent('variation1', -100, 100, null, true), percent('variation2', -100, 100, null, true)] },
    ],
    check: (v) =>
      [v['variation1'], v['variation2']].some((x) => given(x) && Math.abs(Number(v['annualRate']) + Number(x)) > 50)
        ? 'variationRange'
        : null,
  },
  HOME: {
    requestKey: 'home',
    groups: [
      {
        title: 'property',
        fields: [money('price', null, true, 0.01), money('downPayment', null, true, 0.01), percent('taxPercent', 0, 30), inflation()],
      },
      {
        title: 'deposit',
        fields: [
          money('savings', 0),
          money('monthlySaving', null, true),
          integer('savingYears', 1, 60, null, true),
          percent('savingRate', -50, 50, 0),
        ],
      },
      {
        title: 'mortgage',
        fields: [
          percent('mortgageRate', 0, 50, null, true),
          integer('mortgageYears', 1, 50, null, true),
          money('monthlyPayment', null, true, 0.01),
        ],
      },
    ],
    check: (v) => {
      if (given(v['price']) === given(v['downPayment'])) return 'priceOrDown';
      const mortgage = given(v['mortgageYears']) || given(v['monthlyPayment']);
      if (mortgage && !given(v['mortgageRate'])) return 'mortgageRate';
      return mortgage || given(v['monthlySaving']) || given(v['savingYears']) ? null : 'nothingToCalculate';
    },
  },
  GOAL: {
    requestKey: 'goal',
    groups: [{ fields: [money('targetAmount', null, false, 0.01), inflation()] }, plan('planA'), plan('planB')],
    check: () => null,
  },
};

export const SIMULATION_TYPES = Object.keys(SIMULATIONS) as SimulationType[];

// Monta la petición sin los campos vacíos; «planA.monthly» queda dentro de planA
export function toRequest(type: SimulationType, values: FieldValues): SimulationRequest {
  const input: Record<string, unknown> = {};
  for (const [path, value] of Object.entries(values)) {
    if (!given(value)) continue;
    const [first, second] = path.split('.');
    if (second) {
      input[first] = { ...(input[first] as object), [second]: value };
    } else {
      input[first] = value;
    }
  }
  return { [SIMULATIONS[type].requestKey]: input };
}

export function typeOf(request: SimulationRequest): SimulationType {
  return SIMULATION_TYPES.find((type) => request[SIMULATIONS[type].requestKey])!;
}

// Valor de un campo dentro de una petición ya hecha, para volver a editarla
export function valueOf(request: SimulationRequest, type: SimulationType, path: string): FieldValue {
  let node: unknown = request[SIMULATIONS[type].requestKey];
  for (const part of path.split('.')) {
    node = (node as Record<string, unknown> | undefined)?.[part];
  }
  return (node as FieldValue) ?? null;
}
