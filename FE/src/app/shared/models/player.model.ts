export interface Player {
  id: string;
  name: string;
  email: string;
  avatarUrl?: string;
  rank: string;
  cardCount: number;
  deckCount: number;
}

export interface PlayerStats {
  total: number;
  wins: number;
  losses: number;
  ranking: number;
}

export interface GameHistory {
  id: string;
  opponentName: string;
  result: 'WIN' | 'LOSE';
  date: string;
}
