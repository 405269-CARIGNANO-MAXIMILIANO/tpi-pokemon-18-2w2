export const API_BASE_URL = 'http://localhost:8080/api';

export const API_ENDPOINTS = {
  auth:     `${API_BASE_URL}/auth`,
  cards:    `${API_BASE_URL}/cards`,
  decks:    `${API_BASE_URL}/decks`,
  players:  `${API_BASE_URL}/players`,
  games:    `${API_BASE_URL}/games`,
  ranking:  `${API_BASE_URL}/ranking`,
  battles:  `${API_BASE_URL}/battles`,
} as const;

export const WS_BASE_URL = 'http://localhost:8080/ws';
