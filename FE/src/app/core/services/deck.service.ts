import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map, shareReplay, switchMap } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import type { Deck, DeckRequest } from '../../shared/models/deck.model';

interface ApiResponse<T> { data: T; }
interface PlayerMe { id: string; }

@Injectable({ providedIn: 'root' })
export class DeckService {
  private readonly http = inject(HttpClient);

  private readonly playerId$: Observable<string> = this.http
    .get<ApiResponse<PlayerMe>>(API_ROUTES.players.me)
    .pipe(
      map(res => res.data.id),
      shareReplay(1)
    );

  getDecks(): Observable<Deck[]> {
    return this.playerId$.pipe(
      switchMap(id =>
        this.http.get<ApiResponse<any[]>>(API_ROUTES.players.decks(id)).pipe(
          map(res => res.data.map(d => ({ ...d, cardIds: d.cardIds ?? [] })))
        )
      )
    );
  }

  getDeck(deckId: string): Observable<Deck> {
    return this.playerId$.pipe(
      switchMap(id =>
        this.http.get<ApiResponse<Deck>>(`${API_ROUTES.players.decks(id)}/${deckId}`).pipe(
          map(res => res.data)
        )
      )
    );
  }

  createDeck(dto: DeckRequest): Observable<Deck> {
    return this.playerId$.pipe(
      switchMap(id =>
        this.http.post<ApiResponse<Deck>>(API_ROUTES.players.decks(id), dto).pipe(
          map(res => res.data)
        )
      )
    );
  }

  updateDeck(deckId: string, dto: DeckRequest): Observable<Deck> {
    return this.playerId$.pipe(
      switchMap(id =>
        this.http.put<ApiResponse<Deck>>(`${API_ROUTES.players.decks(id)}/${deckId}`, dto).pipe(
          map(res => res.data)
        )
      )
    );
  }

  deleteDeck(deckId: string): Observable<void> {
    return this.playerId$.pipe(
      switchMap(id =>
        this.http.delete<void>(`${API_ROUTES.players.decks(id)}/${deckId}`)
      )
    );
  }
}
