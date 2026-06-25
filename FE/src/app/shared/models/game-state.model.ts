import type { Card } from './card.model';
import type { EnergyType } from './energy-type.model';

export type GameStatus = 'WAITING' | 'ACTIVE' | 'FINISHED';
export type GamePhase = 'SETUP' | 'DRAW' | 'MAIN' | 'ATTACK' | 'END';

/** Un Pokémon en juego (activo o en banca), con su estado de combate. */
export interface PokemonInPlay {
  id: string;
  card: Card;
  currentHp: number;
  maxHp: number;
  attachedEnergies: EnergyType[];
  statusConditions: string[];
}

/** Estado completo del jugador propio (información visible). */
export interface PlayerState {
  playerId: string;
  username: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  hand: Card[];
  deckCount: number;
  discardPile: Card[];
  prizesRemaining: number;
}

/** Estado del oponente (información parcialmente oculta). */
export interface OpponentState {
  playerId: string;
  username: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  handCount: number;
  deckCount: number;
  discardPile: Card[];
  prizesRemaining: number;
}

/** Evento atómico que alimenta el log de la partida. */
export interface GameEvent {
  type: string;
  message: string;
  actorId?: string;
  timestamp?: number;
}

/** Estado global del juego que el backend emite por WebSocket. */
export interface GameState {
  gameId: string;
  gameStatus: GameStatus;
  currentPhase: GamePhase;
  currentPlayerId: string;
  turnNumber: number;

  myPlayer: PlayerState;
  opponent: OpponentState;

  // Flags de acciones ya realizadas en el turno actual
  energyAttachedThisTurn: boolean;
  retreatedThisTurn: boolean;
  supporterPlayedThisTurn: boolean;

  lastEvent?: GameEvent;
  winner?: string | null;
}
