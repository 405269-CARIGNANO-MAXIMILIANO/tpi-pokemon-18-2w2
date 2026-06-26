export type BattleMode = 'SOLO' | 'VERSUS' | 'RANDOM';

export interface BattleSession {
  gameId: string;
  playerId: string;
  mode: BattleMode;
  opponentName?: string;
}
