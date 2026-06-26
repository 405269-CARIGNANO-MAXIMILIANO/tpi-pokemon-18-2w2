import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import type { PokemonInPlay } from '../../models/game-state.model';

/**
 * Replacement modal after a KO: forces choosing a bench Pokémon to promote
 * to Active. It cannot be cancelled (it is mandatory).
 */
@Component({
  selector: 'app-replacement-selector',
  standalone: true,
  imports: [CommonModule, PokemonCardInPlayComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="overlay">
      <div class="modal">
        <h2>CHOOSE YOUR NEW ACTIVE POKÉMON</h2>
        <div class="options">
          <app-pokemon-card-in-play
            *ngFor="let pokemon of bench; trackBy: trackById"
            [pokemon]="pokemon"
            [selectable]="true"
            (picked)="chosen.emit($event.id)"
          />
          <p class="empty" *ngIf="bench.length === 0">No Pokémon on the bench</p>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .overlay {
      position: fixed; inset: 0;
      background: rgba(0, 0, 0, 0.6);
      display: flex; align-items: center; justify-content: center;
      z-index: 1500;
    }
    .modal {
      background: #1d2733;
      border: 3px solid #52aff1;
      border-radius: 8px;
      padding: 24px;
      max-width: 90vw;
    }
    h2 {
      font-family: 'Press Start 2P', monospace;
      font-size: 11px;
      color: #fff;
      margin: 0 0 16px;
      text-align: center;
    }
    .options { display: flex; flex-wrap: wrap; gap: 12px; justify-content: center; }
    .empty { font-family: 'Inter', sans-serif; font-size: 12px; color: rgba(255, 255, 255, 0.7); }
  `]
})
export class ReplacementSelectorComponent {
  @Input() bench: PokemonInPlay[] = [];
  /** Emits the id of the chosen Pokémon to promote to Active. */
  @Output() chosen = new EventEmitter<string>();

  trackById(_index: number, pokemon: PokemonInPlay): string {
    return pokemon.id;
  }
}
