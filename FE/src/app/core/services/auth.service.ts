import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map, tap } from 'rxjs';
import { Router } from '@angular/router';
import { AuthResponse, Player } from '../models/player.model';
import { API_ROUTES } from '../constants/api';

export const TOKEN_KEY = 'cc_token';

interface ApiAuthData {
  token: string;
  username: string;
  email: string;
  avatarUrl: string | null;
  firstLogin: boolean;
  elo: number;
  rankName: string;
  credits: number;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  login(identifier: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<{ data: ApiAuthData }>(API_ROUTES.auth.login, { identifier, password })
      .pipe(
        map(res => this.mapToAuthResponse(res.data)),
        tap(auth => localStorage.setItem(TOKEN_KEY, auth.token))
      );
  }

  register(username: string, email: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<{ data: ApiAuthData }>(API_ROUTES.auth.register, { username, email, password })
      .pipe(
        map(res => this.mapToAuthResponse(res.data)),
        tap(auth => localStorage.setItem(TOKEN_KEY, auth.token))
      );
  }

  checkUsername(username: string): Observable<boolean> {
    const params = new HttpParams().set('username', username);
    return this.http
      .get<{ data: { available: boolean } }>(API_ROUTES.auth.checkUsername, { params })
      .pipe(map(res => res.data.available));
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  isAuthenticated(): boolean {
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = JSON.parse(atob(token.split('.')[1]));
      return payload.exp * 1000 > Date.now();
    } catch {
      return false;
    }
  }

  private mapToAuthResponse(data: ApiAuthData): AuthResponse {
    const player: Player = {
      username: data.username,
      email: data.email,
      avatarUrl: data.avatarUrl,
      firstLogin: data.firstLogin,
      elo: data.elo,
      rankName: data.rankName,
      credits: data.credits,
    };
    return { token: data.token, player };
  }
}
