export interface Player {
  id?: string;
  username: string;
  email: string;
  avatarUrl: string | null;
  firstLogin?: boolean;
  elo: number;
  rankName: string;
  credits: number;
}

export interface AuthResponse {
  token: string;
  player: Player;
}
