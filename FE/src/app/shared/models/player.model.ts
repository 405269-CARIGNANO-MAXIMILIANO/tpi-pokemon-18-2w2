import type { Card } from './card.model';

export interface PlayerCard {
  card: Card | null;
  quantity: number;
  obtainedAt: string;
}

export interface Player {
  id: string;
  username: string;
  email: string;
  avatarUrl?: string;
  rankName: string;
  elo: number;
  credits: number;
}

export interface PlayerProgress {
  level: number;
  experience: number;
  experienceToNext: number;
  elo?: number;
  soloModeUnlocked?: boolean;
  versusModeUnlocked?: boolean;
}

export interface UpdatePlayerRequest {
  username: string;
  email: string;
  avatarUrl?: string;
}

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
