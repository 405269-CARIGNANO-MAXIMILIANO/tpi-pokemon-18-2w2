import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { CardInfo } from '../../models/game-state.model';
import { CARD_PLACEHOLDER } from '../../constants/assets';

@Component({
  selector: 'app-hand',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex gap-1 justify-center items-end pb-1">
      <div *ngFor="let card of cards"
           class="relative transition-all duration-200 cursor-pointer group"
           [ngClass]="{ 'hover:-translate-y-2': canPlay, 'opacity-60': !canPlay }"
           [attr.draggable]="canPlay"
           (dragstart)="onDragStart(card, $event)"
           (dragend)="cardDragEnd.emit()"
           (click)="canPlay && onCardClick(card)">

        <img class="w-14 h-20 rounded-lg object-contain border border-black/20 shadow-md
                    group-hover:border-[#f8c52c] group-hover:shadow-[0_0_8px_rgba(248,197,44,0.6)]
                    transition-all duration-200"
             [src]="card.imageUrl"
             [alt]="card.name"
             (error)="onImgError($event)">

        <!-- Card type badge -->
        <span class="absolute -top-1 -right-1 font-['Press_Start_2P'] text-[5px] px-1 py-0.5 rounded text-white"
              [ngClass]="getTypeBadgeClass(card.type)">
          {{ card.type.charAt(0) }}
        </span>

      </div>

      <!-- No cards -->
      <div *ngIf="cards.length === 0"
           class="font-['Press_Start_2P'] text-[7px] text-black/40 py-4">
        No cards in hand
      </div>
    </div>
  `
})
export class HandComponent {
  @Input() cards: CardInfo[] = [];
  @Input() canPlay = false;
  @Output() cardPlayed = new EventEmitter<{ cardId: string; targetId?: string }>();
  /** Emitted when the player starts dragging a hand card (drag & drop to play). */
  @Output() cardDragStart = new EventEmitter<CardInfo>();
  /** Emitted when the drag gesture ends (dropped or cancelled). */
  @Output() cardDragEnd = new EventEmitter<void>();

  onCardClick(card: CardInfo) {
    this.cardPlayed.emit({ cardId: card.id });
  }

  onDragStart(card: CardInfo, event: DragEvent) {
    if (!this.canPlay) {
      event.preventDefault();
      return;
    }
    // Needed so the drop targets receive the drag in all browsers.
    event.dataTransfer?.setData('text/plain', card.id);
    this.cardDragStart.emit(card);
  }

  getTypeBadgeClass(type: string): string {
    const map: Record<string, string> = {
      POKEMON: 'bg-[#4a90d5]',
      ENERGY:  'bg-[#26a640]',
      TRAINER: 'bg-[#8033cc]',
    };
    return map[type] ?? 'bg-gray-500';
  }

  onImgError(e: Event) {
    (e.target as HTMLImageElement).src = CARD_PLACEHOLDER;
  }
}
