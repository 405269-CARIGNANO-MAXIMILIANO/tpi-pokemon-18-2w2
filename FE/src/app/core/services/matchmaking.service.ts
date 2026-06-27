import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map } from 'rxjs';
import { API_ROUTES } from '../constants/api';

interface ApiResponse<T> { data: T; }

export type MatchmakingState = 'WAITING' | 'MATCHED' | 'NONE';

export interface MatchmakingStatus {
  status: MatchmakingState;
  gameId: string | null;
  opponentName: string | null;
}

/**
 * Auto-queue PvP matchmaking: join the queue with a deck, poll until an opponent is found,
 * and leave the queue. The match is created server-side as soon as two players are paired.
 */
@Injectable({ providedIn: 'root' })
export class MatchmakingService {
  private readonly http = inject(HttpClient);

  join(deckId: string): Observable<MatchmakingStatus> {
    return this.http
      .post<ApiResponse<MatchmakingStatus>>(`${API_ROUTES.matchmaking}/join`, { deckId })
      .pipe(map(res => res.data));
  }

  getStatus(): Observable<MatchmakingStatus> {
    return this.http
      .get<ApiResponse<MatchmakingStatus>>(`${API_ROUTES.matchmaking}/status`)
      .pipe(map(res => res.data));
  }

  cancel(): Observable<void> {
    return this.http
      .delete<ApiResponse<void>>(API_ROUTES.matchmaking)
      .pipe(map(() => void 0));
  }
}
