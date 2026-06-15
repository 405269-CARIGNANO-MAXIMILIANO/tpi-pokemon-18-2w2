import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

export type SkeletonVariant = 'card' | 'text' | 'avatar' | 'button' | 'list-item' | 'row';

@Component({
  selector: 'app-skeleton',
  standalone: true,
  templateUrl: './skeleton.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SkeletonComponent {
  @Input() variant: SkeletonVariant = 'text';
  @Input() count = 1;

  get items(): number[] {
    return Array.from({ length: this.count }, (_, i) => i);
  }
}
