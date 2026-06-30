import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';
import { map, tap } from 'rxjs/operators';
import { API_ROUTES } from '../constants/api';
import type { FreePackStatus, PackHistoryEntry, PackOpenResponse, PendingPack } from '../../shared/models/pack.model';

interface ApiResponse<T> { data: T; }

@Injectable({ providedIn: 'root' })
export class PackService {
  private readonly http = inject(HttpClient);

  private readonly packOpenedSubject = new Subject<PackOpenResponse>();
  /** Emits every time a pack is successfully opened. */
  readonly packOpened$ = this.packOpenedSubject.asObservable();

  getPending(): Observable<PendingPack[]> {
    return this.http
      .get<ApiResponse<PendingPack[]>>(API_ROUTES.packs.pending)
      .pipe(map(res => res.data));
  }

  open(packId: string): Observable<PackOpenResponse> {
    return this.http
      .post<ApiResponse<PackOpenResponse>>(API_ROUTES.packs.open(packId), {})
      .pipe(
        map(res => res.data),
        tap(result => this.packOpenedSubject.next(result)),
      );
  }

  claimFree(): Observable<PendingPack> {
    return this.http
      .post<ApiResponse<PendingPack>>(API_ROUTES.packs.claimFree, {})
      .pipe(map(res => res.data));
  }

  purchaseBasic(): Observable<PendingPack> {
    return this.http
      .post<ApiResponse<PendingPack>>(API_ROUTES.packs.purchaseBasic, {})
      .pipe(map(res => res.data));
  }

  purchaseAdvanced(): Observable<PendingPack> {
    return this.http
      .post<ApiResponse<PendingPack>>(API_ROUTES.packs.purchaseAdvanced, {})
      .pipe(map(res => res.data));
  }

  getFreeStatus(): Observable<FreePackStatus> {
    return this.http
      .get<ApiResponse<FreePackStatus>>(API_ROUTES.packs.freeStatus)
      .pipe(map(res => res.data));
  }

  getHistory(): Observable<PackHistoryEntry[]> {
    return this.http
      .get<ApiResponse<PackHistoryEntry[]>>(API_ROUTES.packs.history)
      .pipe(map(res => res.data));
  }
}
