package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;

import java.util.UUID;

public interface GameBootstrapService {

    /** Fixed AI opponent (seeded player + deck). */
    UUID AI_OPPONENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    UUID startSoloGame(UUID playerId, DeckEntity playerDeck);

    UUID startPvpGame(UUID player1Id, DeckEntity deck1, UUID player2Id, DeckEntity deck2);
}
