import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { GameEvent } from '../../models/game-state.model';


@Component({
  selector: 'app-log-panel',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="log-panel">
      <h3 class="log-title">LOG</h3>
      <ul class="log-list">
        <li class="log-item" *ngFor="let event of events; trackBy: trackByIndex">
          <span class="log-type">{{ event.type }}</span>
          <span class="log-msg">{{ event.message }}</span>
        </li>
        <li class="log-empty" *ngIf="events.length === 0">No events yet</li>
      </ul>
    </div>
  `,
  styles: [`
    .log-panel {
      background: rgba(0, 0, 0, 0.55);
      border: 2px solid rgba(255, 255, 255, 0.15);
      border-radius: 6px;
      padding: 12px;
      display: flex;
      flex-direction: column;
      gap: 8px;
      color: #fff;
      min-height: 120px;
      max-height: 240px;
    }
    .log-title { font-family: 'Press Start 2P', monospace; font-size: 9px; margin: 0; opacity: 0.8; }
    .log-list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 6px;
      overflow-y: auto;
    }
    .log-item { display: flex; flex-direction: column; gap: 2px; font-family: 'Inter', sans-serif; }
    .log-type { font-size: 9px; text-transform: uppercase; letter-spacing: 0.5px; opacity: 0.65; }
    .log-msg { font-size: 12px; }
    .log-empty { font-family: 'Inter', sans-serif; font-size: 12px; opacity: 0.6; }
  `]
})
export class LogPanelComponent {
  @Input() events: GameEvent[] = [];

  trackByIndex(index: number): number {
    return index;
  }
}
