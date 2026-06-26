import type { Card } from './card.model';
import type { EnergyType } from './energy-type.model';

export interface ValidationIssue {
  code: string;
  message: string;
}

export interface Deck {
  id: string;
  name: string;
  cardCount: number;
  valid?: boolean;
  issues?: ValidationIssue[];
  wins?: number;
  losses?: number;
  cardIds?: string[];
  cards?: DeckCard[];
  energyTypes?: EnergyType[];
}

export interface DeckCard {
  card: Card;
  count: number;
}

export interface DeckRequest {
  name: string;
  cardIds: string[];
}
