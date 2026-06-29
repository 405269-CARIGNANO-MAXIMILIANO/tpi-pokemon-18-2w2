import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { CardInfo, PokemonInPlay } from '../../models/game-state.model';

export interface EvolutionTarget {
  pokemon: PokemonInPlay;
  isActive: boolean;
}

@Component({
  selector: 'app-evolution-target-selector',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fixed inset-0 bg-black/60 flex items-center justify-center z-50">
      <div class="bg-white border-2 border-black rounded-lg p-4 max-w-md w-full mx-4">

        <h3 class="font-['Press_Start_2P'] text-[10px] text-center mb-3">
          Evolve into {{ card.name }}
        </h3>

        <!-- No valid targets -->
        <ng-container *ngIf="targets.length === 0">
          <p class="font-['Press_Start_2P'] text-[8px] text-center text-red-600 mb-4">
            You need <span class="text-black">{{ card.evolvesFrom ?? 'the base Pokémon' }}</span>
            in play to use this card.
          </p>
        </ng-container>

        <!-- Valid targets list -->
        <div *ngIf="targets.length > 0" class="flex flex-col gap-2 mb-4">
          <div
            *ngFor="let t of targets"
            class="flex items-center gap-3 border border-black/20 rounded-lg p-2 cursor-pointer hover:bg-gray-100 transition-colors"
            (click)="onSelect(t.pokemon.id)">

            <img class="w-12 h-16 object-contain rounded border border-black/10"
                 [src]="t.pokemon.imageUrl"
                 [alt]="t.pokemon.name">

            <div class="flex-1 min-w-0">
              <p class="font-['Press_Start_2P'] text-[8px] font-bold mb-1">{{ t.pokemon.name }}</p>
              <p class="font-['Press_Start_2P'] text-[7px] text-gray-500 mb-1">
                {{ t.isActive ? '⚔️ Active' : '🪑 Bench' }}
              </p>
              <p class="font-['Press_Start_2P'] text-[7px]">
                HP: {{ t.pokemon.hp - t.pokemon.damageCounters * 10 }} / {{ t.pokemon.hp }}
              </p>
              <p class="font-['Press_Start_2P'] text-[7px] text-blue-600" *ngIf="t.pokemon.attachedEnergies.length > 0">
                ⚡ {{ t.pokemon.attachedEnergies.length }} energy
              </p>
            </div>

            <span class="font-['Press_Start_2P'] text-[8px] text-green-600 font-bold">▶</span>
          </div>
        </div>

        <button
          class="w-full py-2 px-4 bg-gray-400 text-white font-['Press_Start_2P'] text-[8px] rounded border-2 border-black hover:brightness-110 transition-all"
          (click)="onCancel()">
          Cancel
        </button>
      </div>
    </div>
  `
})
export class EvolutionTargetSelectorComponent {
  @Input() card!: CardInfo;
  @Input() targets: EvolutionTarget[] = [];
  @Output() targetSelected = new EventEmitter<string>();
  @Output() cancelled = new EventEmitter<void>();

  onSelect(pokemonId: string): void {
    this.targetSelected.emit(pokemonId);
  }

  onCancel(): void {
    this.cancelled.emit();
  }
}
