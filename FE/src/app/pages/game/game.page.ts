import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { BattleIntroComponent } from '../../shared/components/battle-intro/battle-intro';
import { BoardComponent } from '../../shared/components/board/board.component';
import { BattleWebSocketService } from '../../core/services/battle-websocket.service';
import { GameStateService } from '../../core/services/game-state.service';
import { BattleActionService } from '../../core/services/battle-action.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-game-page',
  standalone: true,
  templateUrl: './game.page.html',
  styleUrl: './game.page.css',
  imports: [CommonModule, BattleIntroComponent, BoardComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GamePage implements OnInit, OnDestroy {
  private readonly ws = inject(BattleWebSocketService);
  private readonly gs = inject(GameStateService);
  private readonly route = inject(ActivatedRoute);
  private readonly actions = inject(BattleActionService);
  private readonly notificationService = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);

  showIntro = true;
  gameId!: string;
  private myPlayerId: string | null = null;
  private hasConnectedOnce = false;
  /** The intro doubles as a loading screen: it stays until BOTH the animation has finished
   *  and the first game state has arrived (the battlefield is ready). */
  private introAnimationDone = false;
  private stateReady = false;

  ngOnInit(): void {
    this.gameId = this.route.snapshot.params['id'];
    this.actions.setGameId(this.gameId);
    this.gs.restoreEvents(this.gameId);
    this.notificationService.clearAll();
    this.ws.connect(this.gameId);

    // Incoming state → propagate (with event notifications).
    this.ws.getGameState().pipe(
      filter((state): state is NonNullable<typeof state> => state !== null),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(state => {
      if (!this.myPlayerId && state.myPlayer) {
        this.myPlayerId = state.myPlayer.id;
        this.gs.setMyPlayerId(this.myPlayerId);
      }
      this.actions.handleIncomingState(state, this.myPlayerId ?? '');
      if (state.gameStatus === 'FINISHED' || state.gameStatus === 'ABANDONED') {
        this.gs.clearPersistedEvents();
      }

      // First state received → the battlefield is ready; let the intro finish.
      if (!this.stateReady) {
        this.stateReady = true;
        this.maybeFinishIntro();
      }
    });

    // Disconnection / reconnection notifications.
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

    // Backend error surfaced to the player.
    this.ws.getErrors().pipe(
      filter((msg): msg is string => msg !== null),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(msg => {
      this.gs.setActionPending(false);
      this.notificationService.show('Error', msg, 'warning');
    });
  }

  ngOnDestroy(): void {
    this.ws.disconnect();
    this.gs.clearState();
  }

  onIntroComplete(): void {
    this.introAnimationDone = true;
    this.maybeFinishIntro();
  }

  /** Hides the intro only once the animation finished AND the first state has arrived. */
  private maybeFinishIntro(): void {
    if (this.introAnimationDone && this.stateReady) {
      setTimeout(() => {
        this.showIntro = false;
        this.cdr.markForCheck();
      }, 300);
    }
  }
}
