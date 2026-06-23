import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { API_ENDPOINTS } from '../constants/api';
import type { GameHistory, Player, PlayerStats } from '../../shared/models/player.model';

@Injectable({ providedIn: 'root' })
export class PlayerService {
  private readonly http = inject(HttpClient);

  getMe(): Observable<Player> {
    return this.http.get<Player>(`${API_ENDPOINTS.players}/me`);
  }

  getStats(): Observable<PlayerStats> {
    return this.http.get<PlayerStats>(`${API_ENDPOINTS.players}/me/stats`);
  }

  getHistory(page = 0, size = 10): Observable<GameHistory[]> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<GameHistory[]>(`${API_ENDPOINTS.players}/me/history`, { params });
  }
}
