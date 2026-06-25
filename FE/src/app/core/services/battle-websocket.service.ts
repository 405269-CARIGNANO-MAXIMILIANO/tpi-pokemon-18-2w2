import { Injectable } from '@angular/core';
import type { Observable } from 'rxjs';
import { BehaviorSubject } from 'rxjs';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { WS_BASE_URL } from '../constants/api';
import { TOKEN_KEY } from './auth.service';
import type { GameState } from '../../shared/models/game-state.model';

/**
 * Maneja toda la comunicación en tiempo real con el backend durante la partida
 * vía STOMP sobre SockJS. La sesión se autentica con el JWT en el frame CONNECT y
 * cada jugador recibe SU vista del estado por una cola personal de usuario.
 */
@Injectable({ providedIn: 'root' })
export class BattleWebSocketService {
  private stompClient: Client | null = null;
  private readonly gameState$ = new BehaviorSubject<GameState | null>(null);
  private readonly connected$ = new BehaviorSubject<boolean>(false);
  private readonly errors$ = new BehaviorSubject<string | null>(null);

  connect(gameId: string): void {
    const token = localStorage.getItem(TOKEN_KEY);

    this.stompClient = new Client({
      // SockJS fallback (el backend expone /ws con withSockJS()).
      webSocketFactory: () => new SockJS(WS_BASE_URL),
      // El JWT viaja como header del CONNECT y autentica la sesión STOMP.
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 3000,
      onConnect: () => {
        this.connected$.next(true);

        // Estado personalizado de este jugador (mano propia visible, rival oculto).
        this.stompClient!.subscribe(
          `/user/queue/battle/${gameId}`,
          (message) => {
            const state: GameState = JSON.parse(message.body);
            this.gameState$.next(state);
          }
        );

        // Errores de acciones inválidas dirigidos solo a este jugador.
        this.stompClient!.subscribe('/user/queue/errors', (message) => {
          this.errors$.next(message.body);
        });

        // Al (re)conectar, pedimos el último estado para recuperar la partida.
        this.publish(`/app/battle/${gameId}/sync`, {});
      },
      onDisconnect: () => {
        this.connected$.next(false);
      },
      onStompError: (frame) => {
        console.error('STOMP error', frame);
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

  // ── Acciones del jugador ──────────────────────────────────────

  sendSetup(gameId: string): void {
    this.publish(`/app/battle/${gameId}/setup`, {});
  }

  sendAttack(gameId: string, attackName: string, targetId: string): void {
    this.publish(`/app/battle/${gameId}/attack`, { attackName, targetId });
  }

  sendRetreat(gameId: string, replacementId: string): void {
    this.publish(`/app/battle/${gameId}/retreat`, { replacementId });
  }

  sendPlayCard(gameId: string, cardId: string, targetId?: string): void {
    this.publish(`/app/battle/${gameId}/playCard`, { cardId, targetId });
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

  sendChooseReplacement(gameId: string, pokemonId: string): void {
    this.publish(`/app/battle/${gameId}/setup`, { replacementId: pokemonId });
  }

  // ── Helper privado ────────────────────────────────────────────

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
