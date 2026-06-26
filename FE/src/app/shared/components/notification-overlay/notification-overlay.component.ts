import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { Observable } from 'rxjs';
import { NotificationService } from '../../../core/services/notification.service';
import type { Notification } from '../../models/notification.model';

@Component({
  selector: 'app-notification-overlay',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fixed top-4 right-4 flex flex-col gap-2 z-50 pointer-events-none">
      <div *ngFor="let n of notifications$ | async"
           class="pointer-events-auto flex items-start gap-3 px-4 py-3 rounded-[5px]
                  border-2 border-black shadow-[4px_4px_0_rgba(0,0,0,0.3)]
                  font-['Press_Start_2P'] text-[8px] text-white
                  animate-[slideIn_0.2s_ease-out] cursor-pointer max-w-[260px]"
           [ngClass]="getBgClass(n.type)"
           (click)="notificationService.remove(n.id)">
        <span class="text-lg flex-shrink-0">{{ getIcon(n.type) }}</span>
        <div>
          <div class="font-bold mb-0.5">{{ n.title }}</div>
          <div class="text-[7px] opacity-80">{{ n.message }}</div>
        </div>
      </div>
    </div>
  `
})
export class NotificationOverlayComponent {
  notificationService = inject(NotificationService);
  notifications$: Observable<Notification[]> = this.notificationService.getNotifications();

  getBgClass(type: string): string {
    const map: Record<string, string> = {
      ko:      'bg-[#e63946]',
      prize:   'bg-[#f8c52c] text-[#2e2e33]',
      turn:    'bg-[#52aff1]',
      status:  'bg-[#8033cc]',
      victory: 'bg-[#26a640]',
      defeat:  'bg-[#e63946]',
      warning: 'bg-[#d29922] text-[#2e2e33]',
      success: 'bg-[#26a640]',
      info:    'bg-[#2e2e33]',
    };
    return map[type] ?? 'bg-[#2e2e33]';
  }

  getIcon(type: string): string {
    const map: Record<string, string> = {
      ko: '💀', prize: '🎁', turn: '⚔️',
      status: '✨', victory: '🏆', defeat: '💀',
      warning: '⚠️', success: '✅', info: 'ℹ️',
    };
    return map[type] ?? 'ℹ️';
  }
}
