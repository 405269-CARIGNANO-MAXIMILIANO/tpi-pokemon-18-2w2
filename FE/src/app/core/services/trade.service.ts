import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import type { Observable } from 'rxjs';
import { map } from 'rxjs';
import { API_ROUTES } from '../constants/api';
import type { Trade, TradeListResponse, CreateTradeRequest } from '../../shared/models/trade.model';

interface ApiResponse<T> { data: T; }

@Injectable({ providedIn: 'root' })
export class TradeService {
  private readonly http = inject(HttpClient);

  getOpenTrades(): Observable<Trade[]> {
    return this.http
      .get<ApiResponse<TradeListResponse>>(API_ROUTES.trades.open)
      .pipe(map(res => res.data.trades));
  }

  getMyOpenTrades(): Observable<Trade[]> {
    return this.http
      .get<ApiResponse<TradeListResponse>>(API_ROUTES.trades.myOpen)
      .pipe(map(res => res.data.trades));
  }

  getTradeHistory(): Observable<Trade[]> {
    return this.http
      .get<ApiResponse<TradeListResponse>>(API_ROUTES.trades.history)
      .pipe(map(res => res.data.trades));
  }

  createTrade(dto: CreateTradeRequest): Observable<Trade> {
    return this.http
      .post<ApiResponse<Trade>>(API_ROUTES.trades.create, dto)
      .pipe(map(res => res.data));
  }

  acceptTrade(id: string): Observable<Trade> {
    return this.http
      .post<ApiResponse<Trade>>(API_ROUTES.trades.accept(id), null)
      .pipe(map(res => res.data));
  }

  cancelTrade(id: string): Observable<void> {
    return this.http.delete<void>(API_ROUTES.trades.cancel(id));
  }
}
