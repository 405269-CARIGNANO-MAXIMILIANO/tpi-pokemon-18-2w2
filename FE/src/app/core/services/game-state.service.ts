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
  private readonly actionPending$ = new BehaviorSubject<boolean>(false);

  private currentGameId: string | null = null;
  private isSolo = false;

  private static storageKey(gameId: string): string {
    return `game-log-${gameId}`;
  }

  setGameId(gameId: string): void {
    this.currentGameId = gameId;
  }

  /** Loads persisted events from localStorage for this game. Call once on game init. */
  restoreEvents(gameId: string): void {
    this.currentGameId = gameId;
    try {
      const raw = localStorage.getItem(GameStateService.storageKey(gameId));
      if (raw) {
        const saved: GameEvent[] = JSON.parse(raw);
        this.events$.next(saved);
      }
    } catch {
      // ignore parse errors
    }
  }

  private persistEvents(events: GameEvent[]): void {
    if (!this.currentGameId) return;
    try {
      localStorage.setItem(GameStateService.storageKey(this.currentGameId), JSON.stringify(events));
    } catch {
      // ignore storage errors (e.g. private mode quota)
    }
  }

  /** Removes the persisted log (call when game is definitively over). */
  clearPersistedEvents(): void {
    if (!this.currentGameId) return;
    localStorage.removeItem(GameStateService.storageKey(this.currentGameId));
  }

  setMyPlayerId(id: string): void {
    this.myPlayerId$.next(id);
  }

  getMyPlayerId(): Observable<string | null> {
    return this.myPlayerId$.asObservable();
  }

  setActionPending(pending: boolean): void {
    this.actionPending$.next(pending);
  }

  isActionPending(): Observable<boolean> {
    return this.actionPending$.asObservable();
  }

  updateState(state: GameState): void {
    this.actionPending$.next(false);
    this.isSolo = state.isSolo;
    this.gameState$.next(state);

    if (state.lastEvent) {
      const myId = this.myPlayerId$.getValue();
      const event = this.tagEvent(state.lastEvent, myId);
      const current = this.events$.getValue();
      const updated = [...current, event];
      this.events$.next(updated);
      this.persistEvents(updated);
    }
  }

  private tagEvent(event: GameEvent, myId: string | null): GameEvent {
    const actorId = event.actorId ?? null;
    let source: GameEvent['source'];
    if (!actorId) {
      source = undefined; // system event — no attribution
    } else if (actorId === myId) {
      source = 'me';
    } else {
      source = this.isSolo ? 'ai' : 'opponent';
    }
    return { ...event, source };
  }

  clearState(): void {
    this.gameState$.next(null);
    this.events$.next([]);
    // intentionally does NOT clear localStorage — events persist across navigate-away/back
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
