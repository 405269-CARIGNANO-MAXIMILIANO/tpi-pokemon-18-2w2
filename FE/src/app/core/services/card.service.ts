import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { map, type Observable } from 'rxjs';
import { API_ENDPOINTS } from '../constants/api';
import type { Card } from '../../shared/models/card.model';
import type { EnergyType } from '../../shared/models/energy-type.model';

export interface CardFilters {
  search?: string;
  energyType?: EnergyType;
}

interface CardImages { small: string; large: string; }
interface BackendCard {
  id: string; name: string; supertype: string; subtypes: string[] | null;
  hp: string | null; types: string[] | null; rarity: string | null;
  images: CardImages | null; evolvesFrom: string | null;
}
interface ApiResponse<T> { data: T; }

@Injectable({ providedIn: 'root' })
export class CardService {
  private readonly http = inject(HttpClient);

  getCards(filters?: CardFilters): Observable<Card[]> {
    let params = new HttpParams();
    if (filters?.search) params = params.set('name', filters.search);
    if (filters?.energyType) params = params.set('energyType', filters.energyType);

    return this.http.get<ApiResponse<BackendCard[]>>(API_ENDPOINTS.cards, { params }).pipe(
      map(res => res.data.map(c => ({
        ...c,
        imageUrl: c.images?.small ?? null,
      })))
    );
  }
}
