import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NotificationService } from '../../../core/services/notification.service';

/**
 * {@link NotificationService}.
 */
@Component({
  selector: 'app-notification-overlay',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="notif-stack">
      <div
        *ngFor="let n of notifications$ | async; trackBy: trackById"
        class="notif"
        [class]="'notif--' + n.type"
        (click)="dismiss(n.id)">
        <span class="notif-title">{{ n.title }}</span>
        <span class="notif-msg" *ngIf="n.message">{{ n.message }}</span>
      </div>
    </div>
  `,
  styles: [`
    .notif-stack {
      position: fixed;
      top: 16px;
      right: 16px;
      display: flex;
      flex-direction: column;
      gap: 10px;
      z-index: 2000;
      pointer-events: none;
    }
    .notif {
      pointer-events: auto;
      min-width: 200px;
      max-width: 320px;
      padding: 12px 14px;
      border-radius: 6px;
      border: 2px solid rgba(0, 0, 0, 0.35);
      box-shadow: 4px 3px 1px 1px rgba(0, 0, 0, 0.25);
      display: flex;
      flex-direction: column;
      gap: 4px;
      cursor: pointer;
      color: #fff;
      animation: notif-in 0.18s ease-out;
    }
    .notif-title { font-family: 'Press Start 2P', monospace; font-size: 10px; }
    .notif-msg { font-family: 'Inter', sans-serif; font-size: 12px; }

    .notif--ko       { background: #c0392b; }
    .notif--prize    { background: #27ae60; }
    .notif--turn     { background: #2980b9; }
    .notif--status   { background: #d68910; }
    .notif--victory  { background: #1e8449; }
    .notif--defeat   { background: #7b241c; }
    .notif--warning  { background: #b9770e; }
    .notif--success  { background: #229954; }
    .notif--info     { background: #34495e; }

    @keyframes notif-in {
      from { opacity: 0; transform: translateX(20px); }
      to   { opacity: 1; transform: translateX(0); }
    }
  `]
})
export class NotificationOverlayComponent {
  private readonly notificationService = inject(NotificationService);

  readonly notifications$ = this.notificationService.getNotifications();

  dismiss(id: string): void {
    this.notificationService.remove(id);
  }

  trackById(_index: number, n: { id: string }): string {
    return n.id;
  }
}
