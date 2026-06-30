import { ChangeDetectionStrategy, Component, inject, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import type { GameEvent } from '../../models/game-state.model';

@Component({
  selector: 'app-log-panel',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex flex-col gap-3">
      <div *ngFor="let event of events"
           class="flex gap-2 items-start text-[13px] font-bold font-['Iosevka_Charon'] border-b border-black/10 pb-2 last:border-0"
           [ngClass]="{
             'text-[#1a6b2e]': event.source === 'me',
             'text-[#c05c00]': event.source === 'ai',
             'text-[#8b1a1a]': event.source === 'opponent',
             'text-[#555]':    !event.source
           }">
        <span class="flex-shrink-0 leading-tight">
          {{ iconFor(event.source) }}
          <span class="text-[9px] font-normal opacity-50 ml-0.5">{{ event.timestamp | date:'HH:mm' }}</span>
        </span>
        <span class="leading-snug" [innerHTML]="formatMessage(event.message)"></span>
      </div>
      <div *ngIf="events.length === 0"
           class="font-['Press_Start_2P'] text-[8px] text-[#2e2e33]/40 text-center py-4">
        No events yet
      </div>
    </div>
  `
})
export class LogPanelComponent {
  @Input() events: GameEvent[] = [];

  private readonly sanitizer = inject(DomSanitizer);

  iconFor(source: GameEvent['source']): string {
    switch (source) {
      case 'me':       return '👤';
      case 'ai':       return '🤖';
      case 'opponent': return '⚔️';
      default:         return '📋';
    }
  }

  formatMessage(msg: string): SafeHtml {
    // Colorea el nombre del oponente en "(opponent: X)" en rojo.
    const html = msg.replace(
      /\(opponent:\s*([^)]+)\)/g,
      '(<span style="color:#c0392b;font-weight:bold">opponent: $1</span>)'
    );
    return this.sanitizer.bypassSecurityTrustHtml(html);
  }
}
