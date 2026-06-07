# Trade Module Implementation Plan

## Objective

Implement the Trades module that allows players to exchange cards with other players.

Only players with level >= 15 can create trade offers.

---

# Endpoints

## Get player trades

GET /api/trades

### Controller
TradeController.getTrades()

### Service
TradeService.getPlayerTrades()

### Description
Returns all trades related to the authenticated player.

Include:
- Pending trades
- Accepted trades
- Rejected trades
- Cancelled trades

---

## Create trade offer

POST /api/trades

### Controller
TradeController.createTrade()

### Service
TradeService.createTradeOffer()

### Description
Creates a new trade offer.

### Validations

1. Authenticated player must exist.
2. Player level must be >= 15.
3. Receiver player must exist.
4. Offerer and receiver cannot be the same player.
5. Offerer must own the offered card.
6. Receiver must own the requested card.
7. Both cards must currently belong to the corresponding players.
8. Trade starts with status PENDING.

### Result

Persist new Trade entity and return TradeResponse.

---

## Accept trade

POST /api/trades/{id}/accept

### Controller
TradeController.acceptTrade()

### Service
TradeService.acceptTrade()

### Description
Accepts a pending trade.

### Validations

1. Trade must exist.
2. Trade status must be PENDING.
3. Authenticated player must be the receiver.
4. Offerer still owns offered_card_id.
5. Receiver still owns requested_card_id.

### Business Logic

Execute atomically:

1. Remove offered card from offerer collection.
2. Add offered card to receiver collection.
3. Remove requested card from receiver collection.
4. Add requested card to offerer collection.
5. Update trade status to ACCEPTED.
6. Set resolved_at timestamp.

### Result

Return updated TradeResponse.

### Important

Operation must be transactional.

---

## Reject trade

POST /api/trades/{id}/reject

### Controller
TradeController.rejectTrade()

### Service
TradeService.rejectTrade()

### Description
Rejects a pending trade.

### Validations

1. Trade must exist.
2. Trade status must be PENDING.
3. Authenticated player must be the receiver.

### Business Logic

- Update status to REJECTED.
- Set resolved_at timestamp.

---

## Cancel trade

DELETE /api/trades/{id}

### Controller
TradeController.cancelTrade()

### Service
TradeService.cancelTrade()

### Description
Cancels a trade created by the authenticated player.

### Validations

1. Trade must exist.
2. Trade status must be PENDING.
3. Authenticated player must be the offerer.

### Business Logic

- Update status to CANCELLED.
- Set resolved_at timestamp.

---

# Entity

## Trade

Fields:

- UUID id
- UUID offererId
- UUID receiverId
- String offeredCardId
- String requestedCardId
- TradeStatus status
- LocalDateTime createdAt
- LocalDateTime resolvedAt

---

# Enum

## TradeStatus

Values:

- PENDING
- ACCEPTED
- REJECTED
- CANCELLED

---

# DTOs

## CreateTradeRequest

Fields:

- UUID receiverId
- String offeredCardId
- String requestedCardId

---

## TradeResponse

Fields:

- UUID id
- UUID offererId
- UUID receiverId
- String offeredCardId
- String requestedCardId
- String status
- LocalDateTime createdAt
- LocalDateTime resolvedAt

---

## TradeListResponse

Fields:

- List<TradeResponse> trades

---

# Repository Layer

## TradeRepository

Required methods:

- findById(UUID id)
- save(Trade trade)
- findByOffererId(UUID playerId)
- findByReceiverId(UUID playerId)
- findTradesForPlayer(UUID playerId)

---

## PlayerCollectionRepository

Required methods:

- existsCardOwnedByPlayer(UUID playerId, String cardId)
- transferCard(UUID fromPlayerId, UUID toPlayerId, String cardId)

If transferCard does not exist, perform update operations manually inside service.

---

# Security

Authenticated player should be obtained from JWT.

Actions allowed:

| Action | Allowed User |
|----------|----------|
| Create Trade | Offerer |
| Accept Trade | Receiver |
| Reject Trade | Receiver |
| Cancel Trade | Offerer |

---

# Transaction Requirements

acceptTrade() must be annotated with:

@Transactional

Reason:
Card ownership updates and trade status update must succeed or fail together.

---

# Suggested Implementation Order

1. Create TradeStatus enum.
2. Create Trade entity.
3. Create DTOs.
4. Create TradeRepository.
5. Create Controller endpoints.
6. Implement createTradeOffer().
7. Implement getPlayerTrades().
8. Implement rejectTrade().
9. Implement cancelTrade().
10. Implement acceptTrade() with transaction support.
11. Add validations and exception handling.
12. Test complete trade lifecycle:
    - Create
    - Accept
    - Reject
    - Cancel