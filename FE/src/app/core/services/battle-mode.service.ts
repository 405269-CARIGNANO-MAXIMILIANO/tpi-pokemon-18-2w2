import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import type { PlayerProgress } from '../../shared/models/player.model';
import type { Deck } from '../../shared/models/deck.model';
import type { BattleMode, BattleSession } from '../../shared/models/battle.model';

interface ApiResponse<T> { data: T; }

/**
 * Maneja la pantalla de selección de modo de batalla:
 * progreso del jugador, mazos disponibles e inicio de partida.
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
}
