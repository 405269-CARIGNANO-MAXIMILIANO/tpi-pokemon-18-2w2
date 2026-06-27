import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-scroll-area',
  standalone: true,
  template: `<ng-content />`,
  styleUrl: './scroll-area.component.css',
  host: { class: 'flex-1 min-h-0 overflow-y-auto block' },
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ScrollAreaComponent {}
