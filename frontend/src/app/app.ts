import { Component } from '@angular/core';
import { MatToolbarModule } from '@angular/material/toolbar';
import { TranslocoDirective } from '@jsverse/transloco';
import { PriceEvolution } from './features/prices/price-evolution';

// Componente raíz: barra superior y la pantalla de evolución de precios
@Component({
  selector: 'app-root',
  imports: [MatToolbarModule, TranslocoDirective, PriceEvolution],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {}
