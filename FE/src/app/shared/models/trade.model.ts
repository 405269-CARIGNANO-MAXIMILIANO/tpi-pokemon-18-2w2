export type TradeStatus = 'OPEN' | 'COMPLETED' | 'INCOMPLETE' | 'CANCELLED';

export interface TradeCard {
  id: string;
  name: string | null;
  imageUrl: string | null;
}

export interface Trade {
  id: string;
  offererId: string;
  receiverId: string | null;
  offeredCard: TradeCard;
  requestedCard: TradeCard;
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
