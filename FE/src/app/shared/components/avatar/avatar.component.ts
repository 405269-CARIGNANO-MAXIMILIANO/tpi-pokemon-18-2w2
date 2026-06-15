import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

@Component({
  selector: 'app-avatar',
  standalone: true,
  templateUrl: './avatar.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AvatarComponent {
  @Input() src = '';
  @Input() username = '';
  @Input() size: 'sm' | 'md' | 'lg' = 'md';

  get sizeClass(): string {
    const map = { sm: 'w-8 h-8 text-xs', md: 'w-12 h-12 text-sm', lg: 'w-16 h-16 text-base' };
    return map[this.size];
  }

  get initial(): string {
    return this.username ? this.username[0].toUpperCase() : '?';
  }
}
