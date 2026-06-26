import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { BattleIntroComponent } from '../../shared/components/battle-intro/battle-intro';
import { ActionPanelComponent } from '../../shared/components/action-panel/action-panel.component';
import { LogPanelComponent } from '../../shared/components/log-panel/log-panel.component';
import { NotificationOverlayComponent } from '../../shared/components/notification-overlay/notification-overlay.component';
import { BoardComponent } from '../../shared/components/board/board.component';
import { AttackSelectorComponent } from '../../shared/components/attack-selector/attack-selector.component';
import type { AttackOption } from '../../shared/components/attack-selector/attack-selector.component';
import { ReplacementSelectorComponent } from '../../shared/components/replacement-selector/replacement-selector.component';
import { VictoryScreenComponent } from '../../shared/components/victory-screen/victory-screen.component';
import { BattleWebSocketService } from '../../core/services/battle-websocket.service';
import { GameStateService } from '../../core/services/game-state.service';
import { BattleActionService } from '../../core/services/battle-action.service';
import { NotificationService } from '../../core/services/notification.service';
import type { CardView, PokemonInPlay } from '../../shared/models/game-state.model';

type InteractionMode = 'idle' | 'attackTarget' | 'retreat';

@Component({
  selector: 'app-game-page',
  standalone: true,
  templateUrl: './game.page.html',
  styleUrl: './game.page.css',
  imports: [
    CommonModule,
    BattleIntroComponent,
    ActionPanelComponent,
    LogPanelComponent,
    NotificationOverlayComponent,
    BoardComponent,
    AttackSelectorComponent,
    ReplacementSelectorComponent,
    VictoryScreenComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GamePage implements OnInit, OnDestroy {
  private readonly ws = inject(BattleWebSocketService);
  private readonly gs = inject(GameStateService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly actions = inject(BattleActionService);
  private readonly notificationService = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  showIntro = true;
  gameId!: string;
  myPlayerId: string | null = null;

  readonly events$ = this.gs.getEvents();
  readonly myPlayer$ = this.gs.getMyPlayer();
  readonly needsReplacement$ = this.gs.needsReplacement();
  readonly isGameOver$ = this.gs.isGameOver();
  readonly winner$ = this.gs.getWinner();

  // Board interaction state machine.
  mode: InteractionMode = 'idle';
  showAttackSelector = false;
  pendingAttack: string | null = null;
  /** The backend state does not include the Pokémon's attacks yet; placeholder. */
  availableAttacks: AttackOption[] = [];

  private hasConnectedOnce = false;

  ngOnInit(): void {
    this.gameId = this.route.snapshot.params['id'];
    this.actions.setGameId(this.gameId);
    this.ws.connect(this.gameId);

    this.ws.getGameState().pipe(
      filter((state): state is NonNullable<typeof state> => state !== null),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(state => {
      if (!this.myPlayerId && state.myPlayer) {
        this.myPlayerId = state.myPlayer.playerId;
        this.gs.setMyPlayerId(this.myPlayerId);
      }
      this.actions.handleIncomingState(state, this.myPlayerId ?? '');
      console.log('GameState received:', state);
    });

    this.ws.isConnected().pipe(
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(connected => {
      if (connected) {
        if (this.hasConnectedOnce) this.notificationService.showReconnected();
        this.hasConnectedOnce = true;
      } else if (this.hasConnectedOnce) {
        this.notificationService.showDisconnected();
      }
    });

    this.ws.getErrors().pipe(
      filter((msg): msg is string => msg !== null),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(msg => this.notificationService.show('Error', msg, 'warning'));
  }

  ngOnDestroy(): void {
    this.ws.disconnect();
    this.gs.clearState();
  }

  onIntroComplete(): void {
    setTimeout(() => { this.showIntro = false; }, 500);
  }

  // ── Action-panel actions ─────────────────────────────────────

  onAttackRequested(): void {
    this.showAttackSelector = true;
  }

  onAttackChosen(attackName: string): void {
    this.pendingAttack = attackName;
    this.showAttackSelector = false;
    this.mode = 'attackTarget';
    this.notificationService.show('Attack', 'Choose a target', 'info', 2000);
  }

  onAttackCancelled(): void {
    this.showAttackSelector = false;
    this.resetMode();
  }

  onRetreatRequested(): void {
    this.mode = 'retreat';
    this.notificationService.show('Retreat', 'Choose the bench Pokémon', 'info', 2000);
  }

  onAttachEnergyRequested(): void {
    // Pending: requires a hand energy selector + target (2 steps).
    this.notificationService.show('Energy', 'Energy selection pending', 'info', 2500);
  }

  onPlaySupporterRequested(): void {
    this.notificationService.show('Supporter', 'Supporter selection pending', 'info', 2500);
  }

  // ── Board interactions ───────────────────────────────────────

  onHandCardPicked(card: CardView): void {
    this.actions.playCard(card.id);
  }

  onBenchPicked(pokemon: PokemonInPlay): void {
    if (this.mode === 'retreat') {
      this.actions.retreat(pokemon.id);
      this.resetMode();
    }
  }

  onTargetPicked(pokemon: PokemonInPlay): void {
    if (this.mode === 'attackTarget' && this.pendingAttack) {
      this.actions.attack(this.pendingAttack, pokemon.id);
      this.resetMode();
    }
  }

  onReplacementChosen(pokemonId: string): void {
    this.actions.chooseReplacement(pokemonId);
  }

  onExitGame(): void {
    this.router.navigate(['/battle-mode']);
  }

  private resetMode(): void {
    this.mode = 'idle';
    this.pendingAttack = null;
  }
}
