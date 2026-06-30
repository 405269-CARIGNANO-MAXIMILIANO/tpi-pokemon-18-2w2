import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { AttackInfo } from '../../models/game-state.model';

@Component({
  selector: 'app-attack-selector',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <!-- Overlay -->
    <div class="fixed inset-0 bg-black/50 flex items-center justify-center z-50"
         (click)="cancelled.emit()">

      <div class="bg-[#fef0be] border-2 border-black rounded-[5px] p-6 min-w-[280px] shadow-xl"
           (click)="$event.stopPropagation()">

        <h3 class="font-['Press_Start_2P'] text-[10px] text-[#2e2e33] mb-4 text-center">
          ▶ CHOOSE ATTACK
        </h3>

        <div class="flex flex-col gap-3">
          <div *ngFor="let attack of attacks"
               class="border-2 rounded-[5px] p-3 transition-all duration-150"
               [ngClass]="{
                 'border-[#26a640]': attack.canUse,
                 'border-black/20': !attack.canUse,
                 'opacity-50': !attack.canUse,
                 'hover:bg-green-50': attack.canUse,
                 'cursor-pointer': attack.canUse,
                 'cursor-not-allowed': !attack.canUse
               }"
               (click)="attack.canUse && onSelect(attack.name)">

            <div class="flex justify-between items-start mb-1">
              <span class="font-['Press_Start_2P'] text-[8px] text-[#2e2e33]">
                {{ attack.name }}
              </span>
              <span class="font-['Press_Start_2P'] text-[8px] text-[#e63946] font-bold">
                {{ attack.damage || '—' }}
              </span>
            </div>

            <!-- Energy cost -->
            <div class="flex gap-1 mb-1">
              <span *ngFor="let e of attack.energyCost"
                    class="text-[10px]"
                    [title]="e">{{ energyEmoji(e) }}</span>
            </div>

            <!-- Effect -->
            <p *ngIf="attack.effectText"
               class="font-['Iosevka_Charon'] text-[9px] text-[#2e2e33]/70">
              {{ attack.effectText }}
            </p>

            <!-- Cannot use -->
            <p *ngIf="!attack.canUse"
               class="font-['Press_Start_2P'] text-[6px] text-red-500 mt-1">
              Not enough energy
            </p>
          </div>

          <p *ngIf="attacks.length === 0"
             class="font-['Press_Start_2P'] text-[8px] text-[#2e2e33]/60 text-center py-2">
            No attacks available
          </p>
        </div>

        <button class="mt-4 w-full font-['Press_Start_2P'] text-[8px] text-[#2e2e33]/60
                       border border-black/20 rounded py-2 hover:bg-black/10 transition-colors"
                (click)="cancelled.emit()">
          CANCEL
        </button>
      </div>
    </div>
  `
})
export class AttackSelectorComponent {
  @Input() attacks: AttackInfo[] = [];
  @Output() attackSelected = new EventEmitter<string>();
  @Output() cancelled      = new EventEmitter<void>();

  private static readonly ENERGY_EMOJI: Record<string, string> = {
    GRASS:     '🌿',
    FIRE:      '🔥',
    WATER:     '💧',
    LIGHTNING: '⚡',
    ELECTRIC:  '⚡',
    PSYCHIC:   '🔮',
    FIGHTING:  '👊',
    DARKNESS:  '🌙',
    METAL:     '⚙️',
    COLORLESS: '⭐',
    FAIRY:     '🧚',
    DRAGON:    '🐉',
  };

  energyEmoji(type: string): string {
    return AttackSelectorComponent.ENERGY_EMOJI[type?.toUpperCase()] ?? '⚡';
  }

  onSelect(name: string) {
    this.attackSelected.emit(name);
  }
}
