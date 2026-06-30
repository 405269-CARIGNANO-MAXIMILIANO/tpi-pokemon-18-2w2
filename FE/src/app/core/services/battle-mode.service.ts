import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map, of, catchError } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import type { PlayerProgress } from '../../shared/models/player.model';
import type { Deck } from '../../shared/models/deck.model';
import type { BattleMode, BattleSession } from '../../shared/models/battle.model';
import type { RankingEntry } from '../../shared/models/ranking.model';

interface ApiResponse<T> { data: T; }

/**
 * Handles the battle mode selection screen:
 * player progress, available decks and battle start.
 */
@Injectable({ providedIn: 'root' })
export class BattleModeService {
  private readonly http = inject(HttpClient);

  getPlayerProgress(): Observable<PlayerProgress> {
    return this.http
      .get<ApiResponse<PlayerProgress>>(`${API_ROUTES.players.me}/progress`)
      .pipe(map(res => res.data));
  }

  getAvailableDecks(): Observable<Deck[]> {
    return this.http
      .get<ApiResponse<Deck[]>>(API_ROUTES.battles.decks)
      .pipe(map(res => res.data));
  }

  startBattle(deckId: string, mode: BattleMode): Observable<BattleSession> {
    return this.http
      .post<ApiResponse<BattleSession>>(API_ROUTES.battles.start, { deckId, mode })
      .pipe(map(res => res.data));
  }

  /** Returns the gameId of the player's ongoing game, or null if none. */
  getActiveGameId(): Observable<string | null> {
    return this.http
      .get<ApiResponse<{ gameId: string }>>(`${API_ROUTES.players.me}/active-game`, { observe: 'response' })
      .pipe(
        map(res => res.status === 204 ? null : (res.body?.data?.gameId ?? null)),
        catchError(() => of(null))
      );
  }

  getTopRanked(limit = 4): Observable<RankingEntry[]> {
    return this.http
      .get<ApiResponse<RankingEntry[]>>(`${API_ROUTES.ranking}?limit=${limit}`)
      .pipe(map(res => res.data));
  }
}
