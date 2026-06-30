import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { CardInfo } from '../../models/game-state.model';

@Component({
  selector: 'app-card-target-selector',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
      <div class="bg-white border-2 border-black rounded-lg p-4 max-w-sm w-full mx-4">
        <h3 class="font-['Press_Start_2P'] text-sm text-center mb-4">Where to play?</h3>
        
        <div class="flex gap-2 mb-4">
          <img class="w-20 h-28 object-contain border border-black/20 rounded"
               [src]="card.imageUrl"
               [alt]="card.name">
          <div class="flex-1">
            <p class="font-['Press_Start_2P'] text-xs mb-2">{{ card.name }}</p>
            <p class="font-['Press_Start_2P'] text-[8px] text-black/60">{{ card.type }}</p>
          </div>
        </div>

        <div class="flex flex-col gap-2">
          <button class="w-full py-2 px-4 bg-[#26a640] text-white font-['Press_Start_2P'] text-xs rounded border-2 border-black hover:brightness-110 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
                  [disabled]="hasActivePokemon"
                  [title]="hasActivePokemon ? 'You already have an Active Pokémon. Retreat it first to switch.' : ''"
                  (click)="onSelect('ACTIVE')">
            Play as Active
            <span *ngIf="hasActivePokemon" class="block text-[6px] mt-0.5 opacity-70">Active slot occupied</span>
          </button>

          <button class="w-full py-2 px-4 bg-[#52aff1] text-white font-['Press_Start_2P'] text-xs rounded border-2 border-black hover:brightness-110 transition-all"
                  (click)="onSelect('BENCH')">
            Play to Bench
          </button>

          <button class="w-full py-2 px-4 bg-gray-400 text-white font-['Press_Start_2P'] text-xs rounded border-2 border-black hover:brightness-110 transition-all"
                  (click)="onCancel()">
            Cancel
          </button>
        </div>
      </div>
    </div>
  `
})
export class CardTargetSelectorComponent {
  @Input() card!: CardInfo;
  /** True when the player already has an Active Pokémon — disables the "Play as Active" option. */
  @Input() hasActivePokemon = false;
  @Output() targetSelected = new EventEmitter<'ACTIVE' | 'BENCH'>();
  @Output() cancelled = new EventEmitter<void>();

  onSelect(target: 'ACTIVE' | 'BENCH'): void {
    this.targetSelected.emit(target);
  }

  onCancel(): void {
    this.cancelled.emit();
  }
}