import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { GameEvent } from '../../models/game-state.model';

@Component({
  selector: 'app-log-panel',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex flex-col gap-2">
      <div *ngFor="let event of events"
           class="flex gap-2 items-start text-[9px] font-['Iosevka_Charon'] border-b border-black/10 pb-1 last:border-0"
           [ngClass]="event.payload?.['source'] === 'ai' ? 'text-[#c05c00]' : 'text-[#131313]'">
        <span class="flex-shrink-0 text-[7px] opacity-50">
          {{ event.payload?.['source'] === 'ai' ? '🤖' : '👤' }}
          {{ event.timestamp | date:'HH:mm' }}
        </span>
        <span>{{ event.message }}</span>
      </div>
      <div *ngIf="events.length === 0"
           class="font-['Press_Start_2P'] text-[7px] text-[#2e2e33]/40 text-center py-4">
        No events yet
      </div>
    </div>
  `
})
export class LogPanelComponent {
  @Input() events: GameEvent[] = [];
}
