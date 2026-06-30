// Battle view-model used by the board components.
// The WebSocket payload (backend GameStateResponseDto) is transformed into this shape by
// core/adapters/game-state.adapter.ts before it reaches the components.

export type GameStatus = 'WAITING' | 'SETUP' | 'ACTIVE' | 'FINISHED' | 'ABANDONED';

/** A card (in hand, discard, attached energy or tool). */
export interface CardInfo {
  id: string;
  name: string;
  imageUrl: string;
  type: string;
  /** Pokémon stage (BASIC / STAGE_1 / STAGE_2); null for energy/trainers. */
  subtype?: string | null;
  /** Name of the Pokémon this card evolves from; null for basics/trainers/energy. */
  evolvesFrom?: string | null;
}

/** An attack option shown in the attack selector. */
export interface AttackInfo {
  name: string;
  damage: number;
  energyCost: string[];
  effectText: string;
  canUse: boolean;
}

/** A Pokémon in play, as rendered on the board. */
export interface PokemonInPlay {
  id: string;
  name: string;
  hp: number;
  damageCounters: number;
  imageUrl: string;
  primaryStatus: string;
  stackableStatuses: string[];
  attachedEnergies: CardInfo[];
  equippedTool: CardInfo | null;
  isEx: boolean;
  isMega: boolean;
  stage: string;
  attacks: AttackInfo[];
  /** Number of energy cards that must be discarded to retreat this Pokémon. */
  retreatCost: number;
}

/** The viewing player's own state (full hand visible). */
export interface PlayerState {
  id: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  hand: CardInfo[];
  deckSize: number;
  prizeCardsRemaining: number;
  discardPile: CardInfo[];
  points: number;
}

/** The opponent's state (hand hidden, only its size). */
export interface OpponentState {
  id: string;
  activePokemon: PokemonInPlay | null;
  bench: PokemonInPlay[];
  handSize: number;
  deckSize: number;
  prizeCardsRemaining: number;
  discardPile: CardInfo[];
  points: number;
}

/** A game event surfaced in the log / chat panel. */
export interface GameEvent {
  type: string;
  message: string;
  timestamp?: number | string;
  payload?: Record<string, unknown>;
  /** Player UUID who caused this event; null for system events. */
  actorId?: string | null;
  /** 'me' | 'ai' | 'opponent' — resolved client-side from actorId + isSolo. */
  source?: 'me' | 'ai' | 'opponent';
}

/** Global match state. */
export interface GameState {
  gameId: string;
  gameStatus: GameStatus;
  currentPhase: string;
  currentPlayerId: string;
  turnNumber: number;
  myPlayer: PlayerState | null;
  opponent: OpponentState | null;
  winner: string | null;
  lastEvent: GameEvent | null;
  isSolo: boolean;

  // Turn flags used to gate UI actions.
  energyAttachedThisTurn: boolean;
  retreatedThisTurn: boolean;
  supporterPlayedThisTurn: boolean;
}
