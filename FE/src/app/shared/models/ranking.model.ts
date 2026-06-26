export interface RankingEntry {
  position: number;
  playerId: string;
  username: string;
  avatarUrl: string | null;
  elo: number;
  rankName: string;
  wins: number;
  losses: number;
}
