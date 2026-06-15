import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

@Component({
  selector: 'app-app-bar',
  standalone: true,
  templateUrl: './app-bar.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AppBarComponent {
  @Input() playerName = '';
  @Input() credits = 0;
}
