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
