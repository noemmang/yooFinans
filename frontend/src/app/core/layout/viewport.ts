import { BreakpointObserver } from '@angular/cdk/layout';
import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';

// Tamaño de pantalla: mobile es true por debajo de 960 px (móvil y tableta)
@Injectable({ providedIn: 'root' })
export class Viewport {
  readonly mobile = toSignal(
    inject(BreakpointObserver)
      .observe('(max-width: 959.98px)')
      .pipe(map((state) => state.matches)),
    { requireSync: true },
  );
}
