export const API_BASE_URL = 'http://localhost:8080/api/v1';

export const API_ENDPOINTS = {
  games: `${API_BASE_URL}/games`,
  decks: `${API_BASE_URL}/decks`,
  cards: `${API_BASE_URL}/cards`,
  players: `${API_BASE_URL}/players`
} as const;

export const WS_BASE_URL = 'ws://localhost:8080/ws';
