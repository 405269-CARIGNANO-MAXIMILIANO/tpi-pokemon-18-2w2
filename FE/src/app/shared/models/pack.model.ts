export type PackType = 'WELCOME' | 'LEVEL_UP' | 'FREE' | 'BASIC' | 'ADVANCED';
export type PackStatus = 'PENDING' | 'OPENED';

export interface PendingPack {
  packId: string;
  packType: PackType;
  grantedAt: string;
}

export interface PackCard {
  id: string;
  name: string;
  supertype: string;
  subtypes: string[] | null;
  hp: string | null;
  types: string[] | null;
  rarity: string | null;
  images: { small: string; large: string } | null;
}

export interface PackOpenResponse {
  packId: string;
  packType: PackType;
  cardsObtained: PackCard[];
  openedAt: string;
}

export interface PackHistoryEntry {
  packId: string;
  packType: PackType;
  cardsObtained: PackCard[];
  openedAt: string;
}

export interface FreePackStatus {
  available: boolean;
  minutesRemaining: number;
  nextAvailableAt: string | null;
}
