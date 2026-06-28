import { inject, Injectable } from '@angular/core';
import { LogService } from './log.service';
import type { Observable } from 'rxjs';
import { BehaviorSubject } from 'rxjs';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { WS_BASE_URL } from '../constants/api';
import { TOKEN_KEY } from './auth.service';
import { adaptGameState } from '../adapters/game-state.adapter';
import type { GameState } from '../../shared/models/game-state.model';

/**
 * Handles all real-time communication with the backend during the match
 * via STOMP over SockJS. The session is authenticated with the JWT on the CONNECT
 * frame and each player receives THEIR view of the state on a personal user queue.
 */
@Injectable({ providedIn: 'root' })
export class BattleWebSocketService {
  private readonly log = inject(LogService);
  private stompClient: Client | null = null;
  private readonly gameState$ = new BehaviorSubject<GameState | null>(null);
  private readonly connected$ = new BehaviorSubject<boolean>(false);
  private readonly errors$ = new BehaviorSubject<string | null>(null);

  connect(gameId: string): void {
    const token = localStorage.getItem(TOKEN_KEY);

    this.stompClient = new Client({
      // SockJS fallback (the backend exposes /ws with withSockJS()).
      webSocketFactory: () => new SockJS(WS_BASE_URL),
      // The JWT travels as a CONNECT header and authenticates the STOMP session.
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 3000,
      onConnect: () => {
        this.connected$.next(true);

        // This player's personalized state (own hand visible, opponent hidden).
        this.stompClient!.subscribe(
          `/user/queue/battle/${gameId}`,
          (message) => {
            const state = adaptGameState(JSON.parse(message.body));
            this.gameState$.next(state);
          }
        );

        // Errors from invalid actions, addressed only to this player.
        // The backend sends a GameEventDto JSON; surface only its human-readable message.
        this.stompClient!.subscribe('/user/queue/errors', (message) => {
          this.errors$.next(this.extractErrorMessage(message.body));
        });

        // On (re)connect, request the latest state to recover the match.
        this.publish(`/app/battle/${gameId}/sync`, {});
      },
      onDisconnect: () => {
        this.connected$.next(false);
      },
      onStompError: (frame) => {
        this.log.error('BattleWebSocket', `Error STOMP en partida ${gameId}:`, frame.headers?.['message'] ?? frame);
        this.connected$.next(false);
      }
    });

    this.stompClient.activate();
  }

  disconnect(): void {
    this.stompClient?.deactivate();
    this.gameState$.next(null);
    this.connected$.next(false);
  }

  getGameState(): Observable<GameState | null> {
    return this.gameState$.asObservable();
  }

  isConnected(): Observable<boolean> {
    return this.connected$.asObservable();
  }

  getErrors(): Observable<string | null> {
    return this.errors$.asObservable();
  }

  // ── Player actions ────────────────────────────────────────────

  sendSetup(gameId: string): void {
    this.publish(`/app/battle/${gameId}/setup`, {});
  }

  sendAttack(gameId: string, attackName: string, targetId: string): void {
    this.publish(`/app/battle/${gameId}/attack`, { attackName, targetId });
  }

  sendRetreat(gameId: string, replacementId: string): void {
    this.publish(`/app/battle/${gameId}/retreat`, { replacementId });
  }

  sendPlayCard(gameId: string, cardId: string, targetId?: string, zone?: string): void {
    this.publish(`/app/battle/${gameId}/playCard`, { cardId, targetId, zone });
  }

  sendAttachEnergy(gameId: string, energyCardId: string, targetPokemonId: string): void {
    this.publish(`/app/battle/${gameId}/playCard`, {
      cardId: energyCardId,
      targetId: targetPokemonId,
      zone: 'ENERGY'
    });
  }

  sendEndTurn(gameId: string): void {
    this.publish(`/app/battle/${gameId}/endTurn`, {});
  }

  sendAbandon(gameId: string): void {
    this.publish(`/app/battle/${gameId}/abandon`, {});
  }

  sendChooseReplacement(gameId: string, pokemonId: string): void {
    this.publish(`/app/battle/${gameId}/setup`, { replacementId: pokemonId });
  }

  // ── Private helper ────────────────────────────────────────────

  /** Pulls the readable message out of the error frame (a GameEventDto JSON), or the raw body. */
  private extractErrorMessage(body: string): string {
    try {
      const parsed = JSON.parse(body);
      return parsed?.message ?? body;
    } catch {
      return body;
    }
  }

  private publish(destination: string, body: object): void {
    if (!this.stompClient?.connected) {
      console.warn('WebSocket no conectado. Acción ignorada:', destination);
      return;
    }
    this.stompClient.publish({
      destination,
      body: JSON.stringify(body)
    });
  }
}
