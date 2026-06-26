// Match state model — mirrors the DTO emitted by the backend
// (GameStateResponseDto and its per-player views) on /user/queue/battle/{gameId}.

export type GameStatus = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED' | 'ABANDONED';

/** Minimal public view of a card (CardViewDto). */
export interface CardView {
  id: string;
  name: string;
  superType: string;
  cardType: string | null;
}

/** Pokémon in play, visible to both players (PokemonViewDto). */
export interface PokemonInPlay {
  id: string;
  name: string;
  maxHp: number;
  currentHp: number;
  damageCounters: number;
  attachedEnergies: string[];
  status: string;
  stackableStatuses: string[];
}

/** Own state: full hand visible (PlayerViewDto). */
export interface PlayerState {
  playerId: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  hand: CardView[];
  handCount: number;
  deckCount: number;
  discardPile: CardView[];
  prizesRemaining: number;
  points: number;
}

/** Opponent state: the hand never arrives, only its count (OpponentViewDto). */
export interface OpponentState {
  playerId: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  handCount: number;
  deckCount: number;
  discardPile: CardView[];
  prizesRemaining: number;
  points: number;
}

/** Game event attached to each update (GameEventDto). */
export interface GameEvent {
  type: string;
  message: string;
  payload?: Record<string, unknown>;
}

/** Global match state (GameStateResponseDto). */
export interface GameState {
  gameId: string;
  gameStatus: GameStatus;
  currentPhase: string;
  currentPlayerId: string;
  turnNumber: number;
  myPlayer: PlayerState | null;
  opponent: OpponentState | null;
  winner: string | null;
  lastEvent?: GameEvent;

  // Flags for actions already taken this turn. The backend does not emit them yet;
  // used (as optional) to enable/disable actions in the UI.
  energyAttachedThisTurn?: boolean;
  retreatedThisTurn?: boolean;
  supporterPlayedThisTurn?: boolean;
}
