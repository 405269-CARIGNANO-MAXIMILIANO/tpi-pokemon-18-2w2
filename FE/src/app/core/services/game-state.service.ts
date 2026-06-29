import { Injectable } from '@angular/core';
import type { Observable } from 'rxjs';
import { BehaviorSubject, combineLatest, map } from 'rxjs';
import type {
  GameEvent,
  GameState,
  OpponentState,
  PlayerState,
} from '../../shared/models/game-state.model';

/**
 * Centralizes and exposes the game state to all the components
 * of the battle screen.
 */
@Injectable({ providedIn: 'root' })
export class GameStateService {
  private readonly gameState$ = new BehaviorSubject<GameState | null>(null);
  private readonly myPlayerId$ = new BehaviorSubject<string | null>(null);
  private readonly events$ = new BehaviorSubject<GameEvent[]>([]);

  setMyPlayerId(id: string): void {
    this.myPlayerId$.next(id);
  }

  getMyPlayerId(): Observable<string | null> {
    return this.myPlayerId$.asObservable();
  }

  updateState(state: GameState): void {
    this.gameState$.next(state);

    if (state.lastEvent) {
      const myId = this.myPlayerId$.getValue();
      const isAi = !!myId && state.currentPlayerId !== myId;
      const event = isAi
        ? { ...state.lastEvent, payload: { ...(state.lastEvent.payload ?? {}), source: 'ai' } }
        : state.lastEvent;
      const current = this.events$.getValue();
      this.events$.next([...current, event]);
    }
  }

  clearState(): void {
    this.gameState$.next(null);
    this.events$.next([]);
  }

  // ── Selectors ─────────────────────────────────────────────────

  getState(): Observable<GameState | null> {
    return this.gameState$.asObservable();
  }

  getMyPlayer(): Observable<PlayerState | null> {
    return this.gameState$.pipe(
      map(state => state?.myPlayer ?? null)
    );
  }

  getOpponent(): Observable<OpponentState | null> {
    return this.gameState$.pipe(
      map(state => state?.opponent ?? null)
    );
  }

  isMyTurn(): Observable<boolean> {
    return combineLatest([this.gameState$, this.myPlayerId$]).pipe(
      map(([state, myId]) =>
        state?.currentPlayerId === myId && state?.gameStatus === 'ACTIVE'
      )
    );
  }

  getCurrentPhase(): Observable<string | null> {
    return this.gameState$.pipe(
      map(state => state?.currentPhase ?? null)
    );
  }

  getEvents(): Observable<GameEvent[]> {
    return this.events$.asObservable();
  }

  // ── Available action flags ───────────────────────────────────

  canAttachEnergy(): Observable<boolean> {
    return combineLatest([this.gameState$, this.isMyTurn()]).pipe(
      map(([state, myTurn]) =>
        myTurn
        && state?.currentPhase === 'MAIN'
        && !state?.energyAttachedThisTurn
      )
    );
  }

  canRetreat(): Observable<boolean> {
    return combineLatest([this.gameState$, this.isMyTurn()]).pipe(
      map(([state, myTurn]) =>
        myTurn
        && state?.currentPhase === 'MAIN'
        && !state?.retreatedThisTurn
        && (state?.myPlayer?.bench.length ?? 0) > 0
      )
    );
  }

  canAttack(): Observable<boolean> {
    return combineLatest([this.gameState$, this.isMyTurn()]).pipe(
      map(([state, myTurn]) =>
        myTurn
        && state?.currentPhase === 'MAIN'
        && (state?.myPlayer?.activePokemon ?? null) !== null
      )
    );
  }

  canPlaySupporter(): Observable<boolean> {
    return combineLatest([this.gameState$, this.isMyTurn()]).pipe(
      map(([state, myTurn]) =>
        myTurn
        && state?.currentPhase === 'MAIN'
        && !state?.supporterPlayedThisTurn
      )
    );
  }

  canEndTurn(): Observable<boolean> {
    return combineLatest([this.gameState$, this.isMyTurn()]).pipe(
      map(([state, myTurn]) =>
        myTurn && state?.currentPhase === 'MAIN'
      )
    );
  }

  /** True during SETUP when the player still has to choose their initial Active Pokémon. */
  needsActiveSetup(): Observable<boolean> {
    return this.gameState$.pipe(
      map(state =>
        state?.gameStatus === 'SETUP'
        && (state?.myPlayer?.activePokemon ?? null) === null
      )
    );
  }

  needsReplacement(): Observable<boolean> {
    return this.gameState$.pipe(
      map(state =>
        (state?.myPlayer?.activePokemon ?? null) === null
        && (state?.myPlayer?.bench.length ?? 0) > 0
      )
    );
  }

  isGameOver(): Observable<boolean> {
    return this.gameState$.pipe(
      map(state => state?.gameStatus === 'FINISHED' || state?.gameStatus === 'ABANDONED')
    );
  }

  getWinner(): Observable<string | null> {
    return this.gameState$.pipe(
      map(state => state?.winner ?? null)
    );
  }
}
