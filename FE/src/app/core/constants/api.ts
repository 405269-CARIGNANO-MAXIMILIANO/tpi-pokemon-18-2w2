const BASE = 'http://localhost:8080';

export const API_ROUTES = {
  auth: {
    login:          `${BASE}/api/auth/login`,
    register:       `${BASE}/api/auth/register`,
    checkUsername:  `${BASE}/api/auth/check-username`,
    changePassword: `${BASE}/api/auth/change-password`,
  },
  players: {
    me:         `${BASE}/api/players/me`,
    collection: (id: string) => `${BASE}/api/v1/players/${id}/cards`,
    stats:      (id: string) => `${BASE}/api/v1/players/${id}/stats`,
    history:    (id: string) => `${BASE}/api/v1/players/${id}/history`,
    decks:      (id: string) => `${BASE}/api/v1/players/${id}/decks`,
  },
  cards:       `${BASE}/api/cards`,
  decks:       `${BASE}/api/decks`,
  packs:       `${BASE}/api/packs`,
  ranking:     `${BASE}/api/ranking`,
  matchmaking: `${BASE}/api/matchmaking`,
  games:       `${BASE}/api/games`,
} as const;

// Keep for backward compatibility
export const API_BASE_URL = `${BASE}/api`;
export const WS_BASE_URL = `${BASE}/ws`;
