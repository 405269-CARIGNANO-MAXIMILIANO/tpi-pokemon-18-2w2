import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { forkJoin, map, type Observable } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import type { Card } from '../../shared/models/card.model';
import type { EnergyType } from '../../shared/models/energy-type.model';

export interface CardFilters {
  search?: string;
  energyType?: EnergyType;
  size?: number;
  page?: number;
}

const ENERGY_TYPE_TO_API: Partial<Record<EnergyType, string>> = {
  ELECTRIC: 'Lightning',
};

interface CardImages { small: string; large: string; }
interface BackendCard {
  id: string; name: string; supertype: string; subtypes: string[] | null;
  hp: string | null; types: string[] | null; rarity: string | null;
  images: CardImages | null; evolvesFrom: string | null;
}
interface BackendCollectionCard { card: BackendCard; quantity: number; }
interface ApiResponse<T> { data: T; }

@Injectable({ providedIn: 'root' })
export class CardService {
  private readonly http = inject(HttpClient);

  getCardById(id: string): Observable<Card> {
    return this.http.get<ApiResponse<BackendCard>>(API_ROUTES.card(id)).pipe(
      map(res => ({
        ...res.data,
        imageUrl: res.data.images?.small ?? null,
        largeImageUrl: res.data.images?.large ?? null,
      }))
    );
  }

  getCards(filters?: CardFilters): Observable<Card[]> {
    let params = new HttpParams();
    if (filters?.search) params = params.set('name', filters.search);
    if (filters?.energyType) {
      const apiType = ENERGY_TYPE_TO_API[filters.energyType] ?? filters.energyType;
      params = params.set('energyType', apiType);
    }
    if (filters?.size) params = params.set('size', filters.size);
    if (filters?.page !== undefined) params = params.set('page', filters.page);

    return this.http.get<ApiResponse<BackendCard[]>>(API_ROUTES.cards, { params }).pipe(
      map(res => res.data.map(c => ({
        ...c,
        imageUrl: c.images?.small ?? null,
        largeImageUrl: c.images?.large ?? null,
      })))
    );
  }

  getMyCollection(): Observable<Card[]> {
    return this.http.get<ApiResponse<BackendCollectionCard[]>>(API_ROUTES.players.myCards).pipe(
      map(res => res.data.map(item => ({
        ...item.card,
        imageUrl: item.card.images?.small ?? null,
        largeImageUrl: item.card.images?.large ?? null,
        quantity: item.quantity,
      })))
    );
  }

  getAllCards(): Observable<Card[]> {
    return forkJoin([
      this.getCards({ size: 100, page: 0 }),
      this.getCards({ size: 100, page: 1 }),
      this.getCards({ size: 100, page: 2 }),
    ]).pipe(map(pages => pages.flat()));
  }
}
