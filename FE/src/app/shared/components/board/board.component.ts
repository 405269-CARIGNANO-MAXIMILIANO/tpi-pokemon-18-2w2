import { ChangeDetectionStrategy, Component, EventEmitter, inject, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import { BenchComponent } from '../bench/bench.component';
import { HandComponent } from '../hand/hand.component';
import { GameStateService } from '../../../core/services/game-state.service';
import type { CardView, PokemonInPlay } from '../../models/game-state.model';

/**
 * Battle board: assembles the opponent zone (active + bench + counters),
 * the player zone (active + bench) and the hand. Reads state from {@link GameStateService}
 * and emits interactions upwards (play card, choose target).
 */
@Component({
  selector: 'app-board',
  standalone: true,
  imports: [CommonModule, PokemonCardInPlayComponent, BenchComponent, HandComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="board" *ngIf="(state$ | async) as state; else loading">
      <!-- OPPONENT ZONE -->
      <section class="zone zone--opponent" *ngIf="(opponent$ | async) as opp">
        <div class="zone-info">
          <span class="zone-name">OPPONENT</span>
          <span class="counters">
            ✋ {{ opp.handCount }} · 🂠 {{ opp.deckCount }} · 🏆 {{ opp.prizesRemaining }} · ⭐ {{ opp.points }}
          </span>
        </div>
        <app-bench [pokemons]="opp.bench" [selectable]="targeting" (picked)="targetPicked.emit($event)" />
        <app-pokemon-card-in-play
          [pokemon]="opp.activePokemon"
          [selectable]="targeting"
          (picked)="targetPicked.emit($event)"
        />
      </section>

      <div class="divider">
        <span class="turn-info">Turn {{ state.turnNumber }} · {{ state.currentPhase }}</span>
      </div>

      <!-- PLAYER ZONE -->
      <section class="zone zone--mine" *ngIf="(myPlayer$ | async) as me">
        <app-pokemon-card-in-play
          [pokemon]="me.activePokemon"
          [selectable]="targeting"
          (picked)="targetPicked.emit($event)"
        />
        <app-bench [pokemons]="me.bench" [selectable]="benchSelectable" (picked)="benchPicked.emit($event)" />
        <div class="zone-info">
          <span class="zone-name">YOU</span>
          <span class="counters">
            🂠 {{ me.deckCount }} · 🏆 {{ me.prizesRemaining }} · ⭐ {{ me.points }}
          </span>
        </div>
        <app-hand [cards]="me.hand" (cardPicked)="handCardPicked.emit($event)" />
      </section>
    </div>

    <ng-template #loading>
      <div class="board-loading">Waiting for game state…</div>
    </ng-template>
  `,
  styles: [`
    .board {
      display: flex;
      flex-direction: column;
      gap: 16px;
      width: 100%;
      padding: 16px;
    }
    .zone {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding: 12px;
      border-radius: 8px;
      background: rgba(0, 0, 0, 0.35);
      border: 2px solid rgba(255, 255, 255, 0.12);
    }
    .zone--opponent { border-top: 3px solid #c0392b; }
    .zone--mine { border-bottom: 3px solid #52aff1; }
    .zone-info { display: flex; justify-content: space-between; align-items: center; }
    .zone-name { font-family: 'Press Start 2P', monospace; font-size: 9px; color: #fff; }
    .counters { font-family: 'Inter', sans-serif; font-size: 12px; color: rgba(255, 255, 255, 0.85); }
    .divider {
      display: flex; align-items: center; justify-content: center;
      border-top: 1px dashed rgba(255, 255, 255, 0.25);
      border-bottom: 1px dashed rgba(255, 255, 255, 0.25);
      padding: 4px 0;
    }
    .turn-info { font-family: 'Press Start 2P', monospace; font-size: 8px; color: rgba(255, 255, 255, 0.7); }
    .board-loading { color: #fff; font-family: 'Inter', sans-serif; padding: 24px; text-align: center; }
  `]
})
export class BoardComponent {
  private readonly gs = inject(GameStateService);

  readonly state$ = this.gs.getState();
  readonly myPlayer$ = this.gs.getMyPlayer();
  readonly opponent$ = this.gs.getOpponent();

  /** Habilita seleccionar Pokémon (propios y rivales) como objetivo de ataque. */
  @Input() targeting = false;
  /** Habilita seleccionar un Pokémon de la banca propia (p. ej. para retirar). */
  @Input() benchSelectable = false;

  @Output() handCardPicked = new EventEmitter<CardView>();
  @Output() benchPicked = new EventEmitter<PokemonInPlay>();
  @Output() targetPicked = new EventEmitter<PokemonInPlay>();
}
