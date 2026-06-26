import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PokemonCardInPlayComponent } from '../pokemon-card-in-play/pokemon-card-in-play.component';
import { BenchComponent } from '../bench/bench.component';
import { HandComponent } from '../hand/hand.component';
import { LogPanelComponent } from '../log-panel/log-panel.component';
import { NotificationOverlayComponent } from '../notification-overlay/notification-overlay.component';
import { AttackSelectorComponent } from '../attack-selector/attack-selector.component';
import { ReplacementSelectorComponent } from '../replacement-selector/replacement-selector.component';
import { VictoryScreenComponent } from '../victory-screen/victory-screen.component';
import { GameStateService } from '../../../core/services/game-state.service';
import { BattleActionService } from '../../../core/services/battle-action.service';
import type { AttackInfo } from '../../models/game-state.model';

/**
 * Battle board: full game screen. Reads state from {@link GameStateService}, renders both
 * players' fields + hand inside the console layout, and routes interactions through
 * {@link BattleActionService}.
 */
@Component({
  selector: 'app-board',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    PokemonCardInPlayComponent,
    BenchComponent,
    HandComponent,
    LogPanelComponent,
    NotificationOverlayComponent,
    AttackSelectorComponent,
    ReplacementSelectorComponent,
    VictoryScreenComponent
  ],
  templateUrl: './board.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BoardComponent {
  private readonly gs = inject(GameStateService);
  private readonly actions = inject(BattleActionService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly myPlayer$ = this.gs.getMyPlayer();
  readonly opponent$ = this.gs.getOpponent();
  readonly isMyTurn$ = this.gs.isMyTurn();
  readonly needsReplacement$ = this.gs.needsReplacement();
  readonly events$ = this.gs.getEvents();
  readonly isGameOver$ = this.gs.isGameOver();
  readonly winner$ = this.gs.getWinner();

  myPlayerId = '';
  chatMessage = '';

  showAttackSelector = false;
  showReplacementSelector = false;
  /** Attacks of my active Pokémon, populated when the attack selector opens. */
  availableAttacks: AttackInfo[] = [];

  private myTurn = false;
  private opponentActiveId: string | null = null;
  private myActiveAttacks: AttackInfo[] = [];

  constructor() {
    this.gs.getMyPlayerId().pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(id => (this.myPlayerId = id ?? ''));
    this.isMyTurn$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(turn => (this.myTurn = turn));
    this.opponent$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(opp => (this.opponentActiveId = opp?.activePokemon?.id ?? null));
    this.myPlayer$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(me => (this.myActiveAttacks = me?.activePokemon?.attacks ?? []));
    // A KO that leaves no active Pokémon forces the replacement modal.
    this.needsReplacement$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(needs => (this.showReplacementSelector = needs));
  }

  /** Builds a fixed-length array so the template can render N card backs. */
  range(n: number): number[] {
    return Array.from({ length: Math.max(0, n) }, (_, i) => i);
  }

  onActivePokemonClick(): void {
    if (this.myTurn) {
      this.availableAttacks = this.myActiveAttacks;
      this.showAttackSelector = true;
    }
  }

  onAttackSelected(attackName: string): void {
    this.showAttackSelector = false;
    this.actions.attack(attackName, this.opponentActiveId ?? '');
  }

  onBenchPokemonSelected(pokemonId: string): void {
    // The bench is only selectable while a replacement is required.
    this.actions.chooseReplacement(pokemonId);
  }

  onReplacementSelected(pokemonId: string): void {
    this.showReplacementSelector = false;
    this.actions.chooseReplacement(pokemonId);
  }

  onCardPlayed(event: { cardId: string; targetId?: string }): void {
    this.actions.playCard(event.cardId, event.targetId);
  }

  sendChatMessage(): void {
    // No chat channel on the backend yet — clear the input.
    this.chatMessage = '';
  }

  onExit(): void {
    this.router.navigate(['/battle-mode']);
  }
}
