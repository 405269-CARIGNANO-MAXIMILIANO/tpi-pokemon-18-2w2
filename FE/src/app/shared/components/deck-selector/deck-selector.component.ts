import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { Deck } from '../../models/deck.model';

@Component({
  selector: 'app-deck-selector',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="deck-selector-overlay" (click)="cancelled.emit()">
      <div class="deck-selector-modal" (click)="$event.stopPropagation()">
        <h2>CHOOSE DECK</h2>

        <div class="decks-list">
          <div class="deck-option"
               *ngFor="let deck of decks"
               (click)="deckSelected.emit(deck.id)">
            <span class="deck-opt-name">{{ deck.name }}</span>
            <span class="deck-opt-count">{{ deck.cardCount }} decks</span>
            <span class="deck-opt-energy">{{ (deck.energyTypes ?? []).join(', ') }}</span>
          </div>

          <p class="decks-empty" *ngIf="decks.length === 0">No decks available</p>
        </div>

        <button class="btn-cancel" (click)="cancelled.emit()">CANCEL</button>
      </div>
    </div>
  `,
  styles: [`
    .deck-selector-overlay {
      position: fixed;
      inset: 0;
      background: rgba(0, 0, 0, 0.5);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 1000;
    }
    .deck-selector-modal {
      background: #f9fcf7;
      border: 3px solid #2e2e33;
      border-radius: 8px;
      padding: 24px;
      width: min(440px, 90vw);
      max-height: 80vh;
      overflow-y: auto;
      box-shadow: 6px 4px 1px 2px rgba(0, 0, 0, 0.25);
    }
    h2 {
      font-family: 'Press Start 2P', monospace;
      font-size: 14px;
      color: #2e2e33;
      margin: 0 0 16px;
      text-align: center;
    }
    .decks-list {
      display: flex;
      flex-direction: column;
      gap: 10px;
      margin-bottom: 16px;
    }
    .deck-option {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 12px;
      border: 1px solid #2e2e33;
      border-radius: 5px;
      background: #e9f9f7;
      cursor: pointer;
      transition: filter 0.1s;
    }
    .deck-option:hover { filter: brightness(0.97); }
    .deck-opt-name { font-family: 'Press Start 2P', monospace; font-size: 10px; color: #2e2e33; }
    .deck-opt-count { font-family: 'Inter', sans-serif; font-size: 11px; color: #52aff1; }
    .deck-opt-energy { font-family: 'Inter', sans-serif; font-size: 10px; color: rgba(35, 35, 35, 0.6); }
    .decks-empty { font-family: 'Inter', sans-serif; font-size: 12px; color: rgba(35, 35, 35, 0.6); text-align: center; }
    .btn-cancel {
      width: 100%;
      height: 38px;
      background: #a6a6ad;
      color: white;
      border: 2px solid black;
      border-radius: 5px;
      font-family: 'Press Start 2P', monospace;
      font-size: 9px;
      cursor: pointer;
    }
    .btn-cancel:hover { filter: brightness(1.1); }
  `]
})
export class DeckSelectorComponent {
  @Input() decks: Deck[] = [];
  @Output() deckSelected = new EventEmitter<string>();
  @Output() cancelled = new EventEmitter<void>();
}
