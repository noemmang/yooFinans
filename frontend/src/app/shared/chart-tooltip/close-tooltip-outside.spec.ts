import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { init, use } from 'echarts/core';
import { SVGRenderer } from 'echarts/renderers';
import { CloseTooltipOutside } from './close-tooltip-outside';

use([SVGRenderer]);

@Component({
  imports: [CloseTooltipOutside],
  template: `<div class="chart" appCloseTooltipOutside></div><button type="button">x</button>`,
})
class Host {}

// Cubre el cierre del detalle de una gráfica según dónde se pulse
describe('CloseTooltipOutside', () => {
  function setup() {
    const fixture = TestBed.createComponent(Host);
    fixture.detectChanges();
    const root: HTMLElement = fixture.nativeElement;
    const element = root.querySelector<HTMLElement>('.chart')!;
    const chart = init(element, undefined, { renderer: 'svg', width: 300, height: 200 });
    const dispatch = vi.spyOn(chart, 'dispatchAction');
    const press = (target: Element) => target.dispatchEvent(new Event('pointerdown', { bubbles: true }));
    return { element, button: root.querySelector('button')!, dispatch, press };
  }

  it('hidesTheTooltipWhenPressingOutside', () => {
    const { button, dispatch, press } = setup();

    press(button);

    expect(dispatch).toHaveBeenCalledWith({ type: 'hideTip' });
    expect(dispatch).toHaveBeenCalledWith({ type: 'updateAxisPointer', currTrigger: 'leave' });
  });

  it('keepsTheTooltipWhenPressingTheChart', () => {
    const { element, dispatch, press } = setup();

    press(element);

    expect(dispatch).not.toHaveBeenCalled();
  });
});
