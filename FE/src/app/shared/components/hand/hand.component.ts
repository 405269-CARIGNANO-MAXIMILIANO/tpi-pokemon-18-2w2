import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { CardView } from '../../models/game-state.model';

/**
 * The player's hand: clickable cards. Emits the chosen card.
 */
@Component({
  selector: 'app-hand',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="hand">
      <button
        type="button"
        class="hand-card"
        [class]="'hand-card--' + (card.superType || '').toLowerCase()"
        *ngFor="let card of cards; trackBy: trackById"
        (click)="cardPicked.emit(card)">
        <span class="hand-card-name">{{ card.name }}</span>
        <span class="hand-card-type">{{ card.cardType || card.superType }}</span>
      </button>
      <span class="hand-empty" *ngIf="cards.length === 0">Empty hand</span>
    </div>
  `,
  styles: [`
    .hand {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      align-items: flex-end;
      min-height: 80px;
    }
    .hand-card {
      width: 78px;
      min-height: 70px;
      border: 2px solid #2e2e33;
      border-radius: 6px;
      background: #fff;
      padding: 6px;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      gap: 4px;
      cursor: pointer;
      text-align: left;
      box-shadow: 2px 2px 1px 1px rgba(0, 0, 0, 0.25);
      transition: transform 0.1s;
    }
    .hand-card:hover { transform: translateY(-6px); }
    .hand-card-name { font-family: 'Press Start 2P', monospace; font-size: 7px; color: #2e2e33; line-height: 1.3; }
    .hand-card-type { font-family: 'Inter', sans-serif; font-size: 9px; color: rgba(35, 35, 35, 0.6); }
    .hand-card--pokemon { background: #eaf6ff; }
    .hand-card--energy { background: #fff6e0; }
    .hand-card--trainer { background: #f0e8ff; }
    .hand-empty { font-family: 'Inter', sans-serif; font-size: 11px; color: rgba(255, 255, 255, 0.6); }
  `]
})
export class HandComponent {
  @Input() cards: CardView[] = [];
  @Output() cardPicked = new EventEmitter<CardView>();

  trackById(_index: number, card: CardView): string {
    return card.id;
  }
}
