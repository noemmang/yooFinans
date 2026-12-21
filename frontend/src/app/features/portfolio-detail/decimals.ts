import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

// Validador: el número no puede tener más decimales que los indicados (vale también para 0.000001, que como texto es 1e-6)
export function maxDecimals(max: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = control.value as number | null;
    return value === null || Number(value.toFixed(max)) === value ? null : { decimals: true };
  };
}
