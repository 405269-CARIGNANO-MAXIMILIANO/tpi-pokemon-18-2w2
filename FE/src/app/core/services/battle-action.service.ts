import { inject, Injectable } from '@angular/core';
import { BattleWebSocketService } from './battle-websocket.service';
import { GameStateService } from './game-state.service';
import { NotificationService } from './notification.service';
import type { GameState } from '../../shared/models/game-state.model';

@Injectable({ providedIn: 'root' })
export class BattleActionService {
  private readonly wsService = inject(BattleWebSocketService);
  private readonly gameStateService = inject(GameStateService);
  private readonly notificationService = inject(NotificationService);

  private gameId: string | null = null;

  setGameId(gameId: string): void {
    this.gameId = gameId;
  }

  attack(attackName: string, targetId: string): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendAttack(this.gameId, attackName, targetId);
  }

  attachEnergy(energyCardId: string, targetPokemonId: string): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendAttachEnergy(this.gameId, energyCardId, targetPokemonId);
  }

  retreat(replacementPokemonId: string): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendRetreat(this.gameId, replacementPokemonId);
  }

  playCard(cardId: string, targetId?: string, zone?: string): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendPlayCard(this.gameId, cardId, targetId, zone);
  }

  chooseReplacement(pokemonId: string): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendChooseReplacement(this.gameId, pokemonId);
  }

  endTurn(): void {
    if (!this.gameId) return;
    this.gameStateService.setActionPending(true);
    this.wsService.sendEndTurn(this.gameId);
  }

  abandon(): void {
    if (!this.gameId) return;
    this.wsService.sendAbandon(this.gameId);
  }

  handleIncomingState(state: GameState, myPlayerId: string): void {
    this.gameStateService.updateState(state);
    this.handleNotifications(state, myPlayerId);
  }

  private handleNotifications(state: GameState, myPlayerId: string): void {
    const event = state.lastEvent;
    if (!event) return;

    switch (event.type) {
      case 'KNOCKOUT_PROCESSED':
        this.notificationService.showKO(event.message);
        break;
      case 'PRIZE_CARD_TAKEN':
        if (event.message.includes(myPlayerId)) {
          this.notificationService.showPrizeTaken(1);
        }
        break;
      case 'TURN_STARTED':
        if (state.currentPlayerId === myPlayerId) {
          this.notificationService.showMyTurn();
        } else {
          this.notificationService.showOpponentTurn();
        }
        break;
      case 'STATUS_APPLIED':
        this.notificationService.showStatusApplied(event.message, event.type);
        break;
      case 'VICTORY_DECLARED':
        if (state.winner === myPlayerId) {
          this.notificationService.showVictory();
        } else {
          this.notificationService.showDefeat();
        }
        break;
    }
  }
}
