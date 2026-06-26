export type TradeStatus = 'OPEN' | 'COMPLETED' | 'INCOMPLETE' | 'CANCELLED';

export interface Trade {
  id: string;
  offererId: string;
  receiverId: string | null;
  offeredCardId: string;
  requestedCardId: string;
  status: TradeStatus;
  createdAt: string;
  resolvedAt: string | null;
}

export interface TradeListResponse {
  trades: Trade[];
}

export interface CreateTradeRequest {
  offeredCardId: string;
  requestedCardId: string;
}
