import type {
  AttackInfo,
  CardInfo,
  GameState,
  OpponentState,
  PlayerState,
  PokemonInPlay,
} from '../../shared/models/game-state.model';
import { CARD_PLACEHOLDER as PLACEHOLDER } from '../../shared/constants/assets';

/**
 * Transforms the raw WebSocket payload (backend GameStateResponseDto and its per-player
 * views) into the {@link GameState} shape the board components consume. Field names are
 * normalized (deckCount → deckSize, handCount → handSize, prizesRemaining →
 * prizeCardsRemaining) and missing fields fall back to safe defaults.
 */
export function adaptGameState(raw: any): GameState {
  return {
    gameId:                  raw.gameId,
    currentPhase:            raw.currentPhase,
    currentPlayerId:         raw.currentPlayerId,
    turnNumber:              raw.turnNumber,
    gameStatus:              raw.gameStatus,
    winner:                  raw.winner ?? null,
    lastEvent:               raw.lastEvent ? { ...raw.lastEvent, actorId: raw.lastEvent.actorId ?? null } : null,
    isSolo:                  raw.isSolo ?? false,
    energyAttachedThisTurn:  raw.energyAttachedThisTurn ?? false,
    retreatedThisTurn:       raw.retreatedThisTurn ?? false,
    supporterPlayedThisTurn: raw.supporterPlayedThisTurn ?? false,

    myPlayer: raw.myPlayer ? adaptPlayerState(raw.myPlayer) : null,
    opponent: raw.opponent ? adaptOpponentState(raw.opponent) : null,
  };
}

function adaptPlayerState(raw: any): PlayerState {
  return {
    id:                  raw.id ?? raw.playerId,
    activePokemon:       raw.activePokemon ? adaptPokemon(raw.activePokemon) : null,
    bench:               (raw.bench ?? []).map(adaptPokemon),
    hand:                (raw.hand ?? []).map(adaptCard),
    deckSize:            raw.deckCount ?? raw.deckSize ?? 0,
    prizeCardsRemaining: raw.prizesRemaining ?? raw.prizeCardsRemaining ?? 0,
    discardPile:         (raw.discardPile ?? []).map(adaptCard),
    points:             raw.points ?? 0,
  };
}

function adaptOpponentState(raw: any): OpponentState {
  return {
    id:                  raw.id ?? raw.playerId,
    activePokemon:       raw.activePokemon ? adaptPokemon(raw.activePokemon) : null,
    bench:               (raw.bench ?? []).map(adaptPokemon),
    handSize:            raw.handCount ?? raw.handSize ?? 0,
    deckSize:            raw.deckCount ?? raw.deckSize ?? 0,
    prizeCardsRemaining: raw.prizesRemaining ?? raw.prizeCardsRemaining ?? 0,
    discardPile:         (raw.discardPile ?? []).map(adaptCard),
    points:             raw.points ?? 0,
  };
}

function adaptPokemon(raw: any): PokemonInPlay {
  return {
    id:                raw.id,
    name:              raw.name,
    hp:                raw.hp ?? raw.maxHp ?? 0,
    damageCounters:    raw.damageCounters ?? 0,
    // imageUrl comes from the pokemontcg.io cache; the backend may send it as a direct
    // field or nested under cardData.images.small.
    imageUrl:          raw.imageUrl ?? raw.cardData?.images?.small ?? PLACEHOLDER,
    primaryStatus:     raw.primaryStatus ?? raw.status ?? 'NONE',
    stackableStatuses: raw.stackableStatuses ?? [],
    attachedEnergies:  (raw.attachedEnergies ?? []).map((e: any) =>
      typeof e === 'string'
        ? { id: e, name: e, imageUrl: '', type: 'ENERGY' } as CardInfo
        : adaptCard(e)
    ),
    equippedTool:      raw.equippedTool ? adaptCard(raw.equippedTool) : null,
    isEx:              raw.ex ?? raw.isEx ?? false,
    isMega:            raw.mega ?? raw.isMega ?? false,
    stage:             raw.stage ?? 'BASIC',
    attacks:           (raw.attacks ?? []).map(adaptAttack),
    retreatCost:       raw.retreatCost ?? 0,
  };
}

function adaptAttack(raw: any): AttackInfo {
  return {
    name:       raw.name,
    damage:     raw.damage ?? 0,
    energyCost: raw.energyCost ?? raw.cost ?? [],
    effectText: raw.effectText ?? raw.text ?? '',
    canUse:     raw.canUse ?? false,
  };
}

function adaptCard(raw: any): CardInfo {
  return {
    id:          raw.id,
    name:        raw.name,
    imageUrl:    raw.imageUrl ?? raw.cardData?.images?.small ?? PLACEHOLDER,
    type:        raw.supertype ?? raw.superType ?? raw.type ?? 'UNKNOWN',
    subtype:     raw.subtype ?? null,
    evolvesFrom: raw.evolvesFrom ?? null,
  };
}
