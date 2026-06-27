import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { API_ROUTES } from '../constants/api';
import type {
  PlayerMissionsOverviewDto,
  PlayerMissionClaimResponseDto,
  MissionCategory,
} from '../../shared/models/mission.model';

interface ApiResponse<T> {
  data: T;
  meta: { timestamp: string };
}

@Injectable({ providedIn: 'root' })
export class MissionService {
  private readonly http = inject(HttpClient);

  getOverview(): Observable<PlayerMissionsOverviewDto> {
    return this.http
      .get<ApiResponse<PlayerMissionsOverviewDto>>(API_ROUTES.missions.me)
      .pipe(map(res => res.data));
  }

  claimMission(id: string): Observable<PlayerMissionClaimResponseDto> {
    return this.http
      .post<ApiResponse<PlayerMissionClaimResponseDto>>(API_ROUTES.missions.claim(id), {})
      .pipe(map(res => res.data));
  }

  claimBonus(category: MissionCategory): Observable<PlayerMissionClaimResponseDto> {
    return this.http
      .post<ApiResponse<PlayerMissionClaimResponseDto>>(API_ROUTES.missions.claimBonus(category), {})
      .pipe(map(res => res.data));
  }
}
