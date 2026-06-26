import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import type { PokemonInPlay } from '../../models/game-state.model';

/**
 * A Pokémon card in play: HP, damage, energy and status.
 * Presentational; emits {@link picked} when clicked (for targeting/selection).
 */
@Component({
  selector: 'app-pokemon-card-in-play',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div *ngIf="pokemon; else emptySlot"
         class="pkmn"
         [class.pkmn--selectable]="selectable"
         [class.pkmn--highlighted]="highlighted"
         (click)="onClick()">
      <div class="pkmn-head">
        <span class="pkmn-name">{{ pokemon.name }}</span>
        <span class="pkmn-hp">{{ pokemon.currentHp }}/{{ pokemon.maxHp }}</span>
      </div>

      <div class="pkmn-hpbar">
        <div class="pkmn-hpbar-fill" [style.width.%]="hpPercent()"></div>
      </div>

      <div class="pkmn-meta">
        <span class="pkmn-energy" title="Energy">⚡ {{ pokemon.attachedEnergies.length }}</span>
        <span class="pkmn-status" *ngIf="hasStatus()">{{ pokemon.status }}</span>
      </div>
    </div>

    <ng-template #emptySlot>
      <div class="pkmn pkmn--empty">
        <span class="pkmn-empty-label">Empty</span>
      </div>
    </ng-template>
  `,
  styles: [`
    .pkmn {
      width: 110px;
      min-height: 92px;
      background: #f9fcf7;
      border: 2px solid #2e2e33;
      border-radius: 6px;
      padding: 8px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      box-shadow: 2px 2px 1px 1px rgba(0, 0, 0, 0.25);
    }
    .pkmn--selectable { cursor: pointer; }
    .pkmn--selectable:hover { filter: brightness(1.03); transform: translateY(-2px); }
    .pkmn--highlighted { border-color: #52aff1; box-shadow: 0 0 0 3px rgba(82, 175, 241, 0.5); }
    .pkmn--empty {
      background: rgba(255, 255, 255, 0.12);
      border-style: dashed;
      border-color: rgba(255, 255, 255, 0.4);
      align-items: center;
      justify-content: center;
      box-shadow: none;
    }
    .pkmn-empty-label { font-family: 'Inter', sans-serif; font-size: 11px; color: rgba(255, 255, 255, 0.7); }
    .pkmn-head { display: flex; justify-content: space-between; align-items: center; gap: 6px; }
    .pkmn-name { font-family: 'Press Start 2P', monospace; font-size: 8px; color: #2e2e33; }
    .pkmn-hp { font-family: 'Inter', sans-serif; font-size: 11px; font-weight: 600; color: #2e2e33; }
    .pkmn-hpbar { height: 7px; background: rgba(0, 0, 0, 0.15); border-radius: 4px; overflow: hidden; }
    .pkmn-hpbar-fill { height: 100%; background: #26a640; transition: width 0.25s; }
    .pkmn-meta { display: flex; justify-content: space-between; align-items: center; }
    .pkmn-energy { font-family: 'Inter', sans-serif; font-size: 11px; color: #2e2e33; }
    .pkmn-status {
      font-family: 'Inter', sans-serif;
      font-size: 9px;
      color: #fff;
      background: #d68910;
      border-radius: 4px;
      padding: 1px 5px;
    }
  `]
})
export class PokemonCardInPlayComponent {
  @Input() pokemon: PokemonInPlay | null = null;
  @Input() selectable = false;
  @Input() highlighted = false;
  @Output() picked = new EventEmitter<PokemonInPlay>();

  hpPercent(): number {
    if (!this.pokemon || this.pokemon.maxHp <= 0) return 0;
    return Math.max(0, Math.min(100, (this.pokemon.currentHp / this.pokemon.maxHp) * 100));
  }

  hasStatus(): boolean {
    const s = this.pokemon?.status;
    return !!s && s !== 'NONE';
  }

  onClick(): void {
    if (this.selectable && this.pokemon) {
      this.picked.emit(this.pokemon);
    }
  }
}
