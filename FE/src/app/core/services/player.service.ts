import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map, shareReplay, Subject, tap } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import { TOKEN_KEY } from './auth.service';
import type { Player, PlayerCard, PlayerProgress, RankingEntry, UpdatePlayerRequest } from '../../shared/models/player.model';

interface ApiResponse<T> { data: T; }
interface AuthResponse { id: string; token: string; username: string; email: string; avatarUrl?: string; elo: number; rankName: string; credits: number; }

@Injectable({ providedIn: 'root' })
export class PlayerService {
  private readonly http = inject(HttpClient);

  private readonly me$: Observable<Player> = this.http
    .get<ApiResponse<Player>>(API_ROUTES.players.me)
    .pipe(map(res => res.data), shareReplay(1));

  private readonly creditsSubject = new Subject<number>();
  readonly creditsUpdate$ = this.creditsSubject.asObservable();

  getMe(): Observable<Player> {
    return this.me$;
  }

  /** Always fetches fresh player data from the server, bypassing the shareReplay cache. */
  getFreshMe(): Observable<Player> {
    return this.http
      .get<ApiResponse<Player>>(API_ROUTES.players.me)
      .pipe(map(res => res.data));
  }

  refreshMe(): void {
    this.getFreshMe().subscribe(player => this.creditsSubject.next(player.credits));
  }

  getProgress(): Observable<PlayerProgress> {
    return this.http
      .get<ApiResponse<PlayerProgress>>(`${API_ROUTES.players.me}/progress`)
      .pipe(map(res => res.data));
  }

  updateMe(dto: UpdatePlayerRequest): Observable<Player> {
    return this.http
      .put<ApiResponse<AuthResponse>>(API_ROUTES.players.me, dto)
      .pipe(
        map(res => res.data),
        tap(auth => localStorage.setItem(TOKEN_KEY, auth.token)),
        map(auth => ({
          id: auth.id,
          username: auth.username,
          email: auth.email,
          avatarUrl: auth.avatarUrl,
          rankName: auth.rankName,
          elo: auth.elo,
          credits: auth.credits,
        } as Player))
      );
  }

  deleteMe(): Observable<void> {
    return this.http.delete<void>(API_ROUTES.players.me);
  }

  getMyCards(): Observable<PlayerCard[]> {
    return this.http
      .get<ApiResponse<any[]>>(API_ROUTES.players.myCards)
      .pipe(
        map(res => res.data.map(pc => ({
          quantity: pc.quantity,
          obtainedAt: pc.obtainedAt,
          card: pc.card ? {
            ...pc.card,
            imageUrl: pc.card.images?.small ?? null,
            largeImageUrl: pc.card.images?.large ?? null,
          } : null,
        } as PlayerCard)))
      );
  }

  getPlayerById(id: string): Observable<{ id: string; username: string }> {
    return this.http
      .get<ApiResponse<{ id: string; username: string }>>(API_ROUTES.players.byId(id))
      .pipe(map(res => res.data));
  }

  getRanking(limit = 100): Observable<RankingEntry[]> {
    return this.http
      .get<ApiResponse<RankingEntry[]>>(`${API_ROUTES.ranking}?limit=${limit}`)
      .pipe(map(res => res.data));
  }
}
