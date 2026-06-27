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
import { CardTargetSelectorComponent } from '../card-target-selector/card-target-selector.component';
import { VictoryScreenComponent } from '../victory-screen/victory-screen.component';
import { GameStateService } from '../../../core/services/game-state.service';
import { BattleActionService } from '../../../core/services/battle-action.service';
import type { AttackInfo, CardInfo } from '../../models/game-state.model';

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
    CardTargetSelectorComponent,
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
  /** Open while the player chooses where to play a Pokémon card (Active / Bench). */
  showCardTargetSelector = false;
  /** The Pokémon card waiting for an Active/Bench placement decision. */
  cardToPlace: CardInfo | null = null;
  /** Attacks of my active Pokémon, populated when the attack selector opens. */
  availableAttacks: AttackInfo[] = [];

  private myTurn = false;
  private opponentActiveId: string | null = null;
  private myActiveId: string | null = null;
  private myActiveAttacks: AttackInfo[] = [];
  private myHand: CardInfo[] = [];

  constructor() {
    this.gs.getMyPlayerId().pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(id => (this.myPlayerId = id ?? ''));
    this.isMyTurn$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(turn => (this.myTurn = turn));
    this.opponent$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(opp => (this.opponentActiveId = opp?.activePokemon?.id ?? null));
    this.myPlayer$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(me => {
        this.myActiveAttacks = me?.activePokemon?.attacks ?? [];
        this.myActiveId = me?.activePokemon?.id ?? null;
        this.myHand = me?.hand ?? [];
      });
    // A KO that leaves no active Pokémon forces the replacement modal.
    this.needsReplacement$.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(needs => (this.showReplacementSelector = needs));
  }

  /** Builds a fixed-length array so the template can render N card backs. */
  range(n: number): number[] {
    return Array.from({ length: Math.max(0, n) }, (_, i) => i);
  }

  /** Opens the attack selector for the active Pokémon (turn action "Attack"). */
  onAttackClick(): void {
    if (this.myTurn && this.myActiveId) {
      this.availableAttacks = this.myActiveAttacks;
      this.showAttackSelector = true;
    }
  }

  // Clicking the active Pokémon is a shortcut for the Attack action.
  onActivePokemonClick(): void {
    this.onAttackClick();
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

  /**
   * A card was clicked in hand. Pokémon need an Active/Bench placement decision
   * (handled by the card-target selector); energy is attached to the active
   * Pokémon; anything else is played straight away.
   */
  onCardPlayed(event: { cardId: string; targetId?: string }): void {
    const card = this.myHand.find(c => c.id === event.cardId);
    if (!card) return;

    switch (card.type?.toUpperCase()) {
      case 'POKEMON':
        this.cardToPlace = card;
        this.showCardTargetSelector = true;
        break;
      case 'ENERGY':
        if (this.myActiveId) {
          this.actions.attachEnergy(card.id, this.myActiveId);
        }
        break;
      default:
        this.actions.playCard(card.id, event.targetId);
    }
  }

  /** Resolves the Active/Bench choice for the pending Pokémon card. */
  onCardTargetSelected(target: 'ACTIVE' | 'BENCH'): void {
    if (this.cardToPlace) {
      this.actions.playCard(this.cardToPlace.id, undefined, target);
    }
    this.closeCardTargetSelector();
  }

  closeCardTargetSelector(): void {
    this.showCardTargetSelector = false;
    this.cardToPlace = null;
  }

  /** Turn action "Pass turn": ends the human turn and hands play to the AI. */
  onEndTurn(): void {
    if (this.myTurn) {
      this.actions.endTurn();
    }
  }

  sendChatMessage(): void {
    // No chat channel on the backend yet — clear the input.
    this.chatMessage = '';
  }

  onExit(): void {
    this.router.navigate(['/battle-mode']);
  }
}
