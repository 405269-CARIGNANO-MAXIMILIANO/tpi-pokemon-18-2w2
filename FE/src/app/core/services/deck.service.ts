import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import type { Deck, DeckRequest } from '../../shared/models/deck.model';

@Injectable({ providedIn: 'root' })
export class DeckService {
  private readonly http = inject(HttpClient);

  private get deckUrl(): string {
    const playerId = localStorage.getItem('playerId') ?? '';
    return `http://localhost:8080/api/v1/players/${playerId}/decks`;
  }

  getDecks(): Observable<Deck[]> {
    return this.http.get<Deck[]>(this.deckUrl);
  }

  getDeck(id: string): Observable<Deck> {
    return this.http.get<Deck>(`${this.deckUrl}/${id}`);
  }

  createDeck(dto: DeckRequest): Observable<Deck> {
    return this.http.post<Deck>(this.deckUrl, dto);
  }

  updateDeck(id: string, dto: DeckRequest): Observable<Deck> {
    return this.http.put<Deck>(`${this.deckUrl}/${id}`, dto);
  }

  deleteDeck(id: string): Observable<void> {
    return this.http.delete<void>(`${this.deckUrl}/${id}`);
  }
}
