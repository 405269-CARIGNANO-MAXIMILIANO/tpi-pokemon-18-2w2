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
           [ngClass]="[
             selectable ? 'ring-2 ring-yellow-400 rounded-lg cursor-pointer hover:scale-105' : '',
             droppable ? 'ring-2 ring-[#52aff1] rounded-lg' : ''
           ]"
           (click)="selectable && pokemonSelected.emit(pokemon.id)"
           (dragover)="droppable && allowDrop($event)"
           (drop)="onDropOnPokemon(pokemon.id, $event)">
        <app-pokemon-card-in-play
          [pokemon]="pokemon"
          [isOpponent]="isOpponent"
          [isMyTurn]="false">
        </app-pokemon-card-in-play>
      </div>

      <!-- Empty slots up to 5 (drop a Basic here to bench it) -->
      <div *ngFor="let i of emptySlots"
           class="w-14 h-20 border-2 border-dashed rounded-lg flex items-center justify-center transition-all"
           [ngClass]="droppable ? 'border-[#52aff1] bg-[#52aff1]/10' : 'border-black/20'"
           (dragover)="droppable && allowDrop($event)"
           (drop)="onDropOnBench($event)">
        <span class="font-['Press_Start_2P'] text-[5px] text-black/30">—</span>
      </div>
    </div>
  `
})
export class BenchComponent {
  @Input() pokemons: PokemonInPlay[] = [];
  @Input() isOpponent = false;
  @Input() selectable = false;
  /** When true, the bench accepts dropped hand cards (drag & drop to play/attach). */
  @Input() droppable = false;
  @Output() pokemonSelected = new EventEmitter<string>();
  /** A hand card was dropped onto an existing Bench Pokémon (energy attach / evolve / tool). */
  @Output() pokemonDropped = new EventEmitter<string>();
  /** A hand card was dropped onto an empty Bench slot (play a Basic Pokémon to the bench). */
  @Output() benchDropped = new EventEmitter<void>();

  get emptySlots(): number[] {
    return Array.from({ length: Math.max(0, 5 - this.pokemons.length) }, (_, i) => i);
  }

  allowDrop(event: DragEvent): void {
    event.preventDefault();
  }

  onDropOnPokemon(pokemonId: string, event: DragEvent): void {
    if (!this.droppable) return;
    event.preventDefault();
    this.pokemonDropped.emit(pokemonId);
  }

  onDropOnBench(event: DragEvent): void {
    if (!this.droppable) return;
    event.preventDefault();
    this.benchDropped.emit();
  }
}
