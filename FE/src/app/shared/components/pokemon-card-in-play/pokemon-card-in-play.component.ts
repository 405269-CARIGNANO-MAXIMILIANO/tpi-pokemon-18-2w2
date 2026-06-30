import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { PokemonInPlay } from '../../models/game-state.model';
import { CARD_PLACEHOLDER } from '../../constants/assets';

@Component({
  selector: 'app-pokemon-card-in-play',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="relative w-20 cursor-pointer transition-all duration-300"
         [ngClass]="[getRotationClass(), (isMyTurn && !isOpponent) ? 'hover:brightness-110' : '']">

      <!-- Card image -->
      <img class="w-20 h-28 rounded-lg object-contain border-2 border-black/20 shadow-md"
           [src]="pokemon.imageUrl"
           [alt]="pokemon.name"
           (error)="onImageError($event)">

      <!-- HP bar -->
      <div class="absolute bottom-5 left-0.5 right-0.5 h-1.5 bg-black/20 rounded-full overflow-hidden">
        <div class="h-full rounded-full transition-all duration-500"
             [class.bg-green-500]="getHpPercent() >= 50"
             [class.bg-yellow-400]="getHpPercent() >= 25 && getHpPercent() < 50"
             [class.bg-red-500]="getHpPercent() < 25"
             [style.width.%]="getHpPercent()">
        </div>
      </div>

      <!-- HP text -->
      <div class="absolute bottom-7 left-0 right-0 text-center font-['Press_Start_2P'] text-[5px] text-white [text-shadow:1px_1px_2px_black]">
        {{ getCurrentHp() }}/{{ pokemon.hp }}
      </div>

      <!-- Accumulated damage -->
      <div *ngIf="pokemon.damageCounters > 0"
           class="absolute top-0.5 right-0.5 bg-red-600/90 text-white font-['Press_Start_2P'] text-[5px] px-1 py-0.5 rounded">
        {{ pokemon.damageCounters * 10 }}
      </div>

      <!-- Attached energy -->
      <div class="absolute bottom-0.5 left-0.5 flex flex-wrap gap-0.5">
        <span *ngFor="let e of pokemon.attachedEnergies"
              class="text-[9px]"
              [title]="e.name">
          {{ energyEmoji(e.name) }}
        </span>
      </div>

      <!-- Tool -->
      <span *ngIf="pokemon.equippedTool"
            class="absolute top-0.5 left-0.5 text-[8px]"
            [title]="pokemon.equippedTool.name">
        🔧
      </span>

      <!-- BURNED / POISONED markers -->
      <div class="absolute top-0.5 left-1/2 -translate-x-1/2 flex gap-0.5">
        <span *ngIf="hasBurned()"    class="text-[8px]" title="Burned">🔥</span>
        <span *ngIf="hasPoisoned()"  class="text-[8px]" title="Poisoned">☠️</span>
      </div>

      <!-- Name -->
      <div class="text-center font-['Press_Start_2P'] text-[5px] text-[#2e2e33] mt-0.5 truncate">
        {{ pokemon.name }}
      </div>

      <!-- EX / Mega badge -->
      <span *ngIf="pokemon.isEx"
            class="absolute -top-1 -right-1 bg-[#4a90d5] text-white font-['Press_Start_2P'] text-[5px] px-1 py-0.5 rounded">
        EX
      </span>
      <span *ngIf="pokemon.isMega"
            class="absolute -top-1 -right-1 bg-[#8033cc] text-white font-['Press_Start_2P'] text-[5px] px-1 py-0.5 rounded">
        MEGA
      </span>

    </div>
  `
})
export class PokemonCardInPlayComponent {
  @Input() pokemon!: PokemonInPlay;
  @Input() isOpponent = false;
  @Input() isMyTurn = false;

  getRotationClass(): string {
    if (this.isOpponent) return 'rotate-180';
    switch (this.pokemon.primaryStatus) {
      case 'ASLEEP':
      case 'PARALYZED': return 'rotate-90';
      case 'CONFUSED':  return 'rotate-180';
      default:          return '';
    }
  }

  getHpPercent(): number {
    return Math.max(0, (this.getCurrentHp() / this.pokemon.hp) * 100);
  }

  getCurrentHp(): number {
    return Math.max(0, this.pokemon.hp - this.pokemon.damageCounters * 10);
  }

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
    return PokemonCardInPlayComponent.ENERGY_EMOJI[type?.toUpperCase()] ?? '⚡';
  }

  hasBurned():   boolean { return this.pokemon.stackableStatuses.includes('BURNED'); }
  hasPoisoned(): boolean { return this.pokemon.stackableStatuses.includes('POISONED'); }

  onImageError(e: Event) {
    (e.target as HTMLImageElement).src = CARD_PLACEHOLDER;
  }
}
