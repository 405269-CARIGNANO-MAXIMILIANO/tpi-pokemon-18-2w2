import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import type { PokemonInPlay } from '../../models/game-state.model';

@Component({
  selector: 'app-bench',
  standalone: true,
  imports: [CommonModule, PokemonCardInPlayComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex gap-1 items-center">
      <!-- Bench Pokémon -->
      <div *ngFor="let pokemon of pokemons"
           class="transition-all duration-200"
           [ngClass]="selectable ? 'ring-2 ring-yellow-400 rounded-lg cursor-pointer hover:scale-105' : ''"
           (click)="selectable && pokemonSelected.emit(pokemon.id)">
        <app-pokemon-card-in-play
          [pokemon]="pokemon"
          [isOpponent]="isOpponent"
          [isMyTurn]="false">
        </app-pokemon-card-in-play>
      </div>

      <!-- Empty slots up to 5 -->
      <div *ngFor="let i of emptySlots"
           class="w-14 h-20 border-2 border-dashed border-black/20 rounded-lg flex items-center justify-center">
        <span class="font-['Press_Start_2P'] text-[5px] text-black/30">—</span>
      </div>
    </div>
  `
})
export class BenchComponent {
  @Input() pokemons: PokemonInPlay[] = [];
  @Input() isOpponent = false;
  @Input() selectable = false;
  @Output() pokemonSelected = new EventEmitter<string>();

  get emptySlots(): number[] {
    return Array.from({ length: Math.max(0, 5 - this.pokemons.length) }, (_, i) => i);
  }
}
