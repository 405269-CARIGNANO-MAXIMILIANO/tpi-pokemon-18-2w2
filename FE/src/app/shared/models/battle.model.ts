export type BattleMode = 'SOLO' | 'VERSUS';

/** Respuesta del backend al iniciar una batalla. */
export interface BattleSession {
  gameId: string;
  playerId: string;
  mode: BattleMode;
  opponentName?: string;
}
