import { Directive, ElementRef, inject } from '@angular/core';
import { getInstanceByDom } from 'echarts/core';

// Cierra el detalle de una gráfica al tocar o pulsar fuera: al arrastrar el dedo ECharts no se entera de que se ha salido
@Directive({
  selector: '[appCloseTooltipOutside]',
  host: { '(document:pointerdown)': 'close($event)' },
})
export class CloseTooltipOutside {
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  // Recibe la pulsación y, si es fuera de la gráfica, oculta el detalle y la línea vertical
  protected close(event: Event): void {
    const chart = getInstanceByDom(this.element);
    if (chart && !event.composedPath().includes(this.element)) {
      chart.dispatchAction({ type: 'hideTip' });
      chart.dispatchAction({ type: 'updateAxisPointer', currTrigger: 'leave' });
    }
  }
}
