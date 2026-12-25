import { Component, input } from '@angular/core';

// Icono de línea en SVG: al no ser texto queda centrado de forma exacta en su botón
@Component({
  selector: 'app-icon',
  template: `
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path [attr.d]="name() === 'close' ? 'M6 6l12 12M18 6L6 18' : 'M12 5v14M5 12h14'" />
    </svg>
  `,
  styles: `
    :host {
      display: inline-flex;
      width: var(--app-icon-size, 20px);
      height: var(--app-icon-size, 20px);
    }

    svg {
      width: 100%;
      height: 100%;
      fill: none;
      stroke: currentColor;
      stroke-width: 2;
      stroke-linecap: round;
    }
  `,
})
export class Icon {
  readonly name = input<'close' | 'plus'>('close');
}
