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
    myCards:    `${BASE}/api/players/me/cards`,
    byId:       (id: string) => `${BASE}/api/players/${id}`,
    collection: (id: string) => `${BASE}/api/v1/players/${id}/cards`,
    stats:      (id: string) => `${BASE}/api/v1/players/${id}/stats`,
    history:    (id: string) => `${BASE}/api/v1/players/${id}/history`,
    decks:      (id: string) => `${BASE}/api/v1/players/${id}/decks`,
  },
  cards:       `${BASE}/api/cards`,
  card:        (id: string) => `${BASE}/api/cards/${id}`,
  decks:       `${BASE}/api/decks`,
  packs: {
    pending:          `${BASE}/api/packs/pending`,
    open:             (packId: string) => `${BASE}/api/packs/${packId}/open`,
    claimFree:        `${BASE}/api/packs/claim/free`,
    purchaseBasic:    `${BASE}/api/packs/purchase/basic`,
    purchaseAdvanced: `${BASE}/api/packs/purchase/advanced`,
    freeStatus:       `${BASE}/api/packs/free/status`,
    history:          `${BASE}/api/packs/history`,
  },
  ranking:     `${BASE}/api/ranking`,
  trades: {
    open:    `${BASE}/api/trades/open`,
    myOpen:  `${BASE}/api/trades/open/mine`,
    history: `${BASE}/api/trades/history`,
    create:  `${BASE}/api/trades`,
    accept:  (id: string) => `${BASE}/api/trades/${id}/accept`,
    cancel:  (id: string) => `${BASE}/api/trades/${id}`,
  },
  missions: {
    me:         `${BASE}/api/missions/me`,
    claim:      (id: string) => `${BASE}/api/missions/${id}/claim`,
    claimBonus: (category: string) => `${BASE}/api/missions/bonus/${category}/claim`,
  },
  matchmaking: `${BASE}/api/matchmaking`,
  games:       `${BASE}/api/games`,
  battles: {
    decks: `${BASE}/api/battles/decks`,
    start: `${BASE}/api/battles/start`,
  },
} as const;

// Keep for backward compatibility
export const API_BASE_URL = `${BASE}/api`;
// SockJS handshake endpoint (HTTP scheme — STOMP runs on top of it).
export const WS_BASE_URL = `${BASE}/ws`;
