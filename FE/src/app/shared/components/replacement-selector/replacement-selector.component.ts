import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import type { PokemonInPlay } from '../../models/game-state.model';

@Component({
  selector: 'app-replacement-selector',
  standalone: true,
  imports: [CommonModule, PokemonCardInPlayComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
      <div class="bg-[#fef0be] border-2 border-black rounded-[5px] p-6 shadow-xl">

        <h3 class="font-['Press_Start_2P'] text-[10px] text-[#e63946] mb-2 text-center">
          KO!
        </h3>
        <p class="font-['Press_Start_2P'] text-[8px] text-[#2e2e33] mb-4 text-center">
          Choose a replacement from your Bench
        </p>

        <div class="flex gap-3 justify-center flex-wrap">
          <div *ngFor="let pokemon of bench"
               class="cursor-pointer transition-all duration-200 hover:scale-105
                      ring-2 ring-transparent hover:ring-[#f8c52c] rounded-lg"
               (click)="pokemonSelected.emit(pokemon.id)">
            <app-pokemon-card-in-play
              [pokemon]="pokemon"
              [isOpponent]="false">
            </app-pokemon-card-in-play>
          </div>
        </div>

        <p *ngIf="bench.length === 0"
           class="font-['Press_Start_2P'] text-[8px] text-red-500 text-center mt-4">
          No Pokémon on the Bench — Defeat!
        </p>
      </div>
    </div>
  `
})
export class ReplacementSelectorComponent {
  @Input() bench: PokemonInPlay[] = [];
  @Output() pokemonSelected = new EventEmitter<string>();
}
