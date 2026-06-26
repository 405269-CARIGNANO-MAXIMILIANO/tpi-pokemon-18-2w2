import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import type { PokemonInPlay } from '../../models/game-state.model';

/**
 * Bench: up to 5 Pokémon in play. Forwards the selection upwards.
 */
@Component({
  selector: 'app-bench',
  standalone: true,
  imports: [CommonModule, PokemonCardInPlayComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="bench">
      <app-pokemon-card-in-play
        *ngFor="let pokemon of pokemons; trackBy: trackById"
        [pokemon]="pokemon"
        [selectable]="selectable"
        (picked)="picked.emit($event)"
      />
      <span class="bench-empty" *ngIf="pokemons.length === 0">Empty bench</span>
    </div>
  `,
  styles: [`
    .bench {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: center;
      min-height: 92px;
    }
    .bench-empty { font-family: 'Inter', sans-serif; font-size: 11px; color: rgba(255, 255, 255, 0.6); }
  `]
})
export class BenchComponent {
  @Input() pokemons: PokemonInPlay[] = [];
  @Input() selectable = false;
  @Output() picked = new EventEmitter<PokemonInPlay>();

  trackById(_index: number, pokemon: PokemonInPlay): string {
    return pokemon.id;
  }
}
