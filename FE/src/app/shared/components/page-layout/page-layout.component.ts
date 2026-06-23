import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { BottomNavComponent, type ActiveTab } from '../bottom-nav/bottom-nav.component';

@Component({
  selector: 'app-page-layout',
  standalone: true,
  imports: [BottomNavComponent],
  templateUrl: './page-layout.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PageLayoutComponent {
  @Input() title = '';
  @Input() activeTab: ActiveTab = 'lobby';
  @Input() scrollable = true;
}
