package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MatchmakingStatusDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MatchmakingService")
class MatchmakingServiceImplTest {

    @Mock DeckRepository deckRepository;
    @Mock PlayerRepository playerRepository;
    @Mock GameRepository gameRepository;
    @Mock GameBootstrapService gameBootstrapService;

    @InjectMocks MatchmakingServiceImpl matchmakingService;

    private UUID player1Id;
    private UUID player2Id;
    private UUID deckId1;
    private UUID deckId2;
    private DeckEntity deck1;
    private DeckEntity deck2;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        deckId1   = UUID.randomUUID();
        deckId2   = UUID.randomUUID();

        deck1 = DeckEntity.builder().id(deckId1).playerId(player1Id).name("Ash-Deck").isValid(true).build();
        deck2 = DeckEntity.builder().id(deckId2).playerId(player2Id).name("Misty-Deck").isValid(true).build();
    }

    // ── join ──────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("join")
    class Join {

        @Test
        @DisplayName("Primer jugador en cola → retorna WAITING sin gameId")
        void primerJugador_retornaWaiting() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));

            MatchmakingStatusDto result = matchmakingService.join(player1Id, deckId1);

            assertThat(result.status()).isEqualTo("WAITING");
            assertThat(result.gameId()).isNull();
            verify(gameBootstrapService, never()).startPvpGame(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Segundo jugador empareja con el primero → ambos reciben MATCHED con gameId")
        void segundoJugador_matcheaYCreaPartida() {
            UUID gameId = UUID.randomUUID();
            when(gameRepository.findOngoingGamesByPlayer(any())).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));
            when(deckRepository.findById(deckId2)).thenReturn(Optional.of(deck2));
            when(gameBootstrapService.startPvpGame(
                    eq(player1Id), eq(deck1), eq(player2Id), eq(deck2))).thenReturn(gameId);
            when(playerRepository.findById(player1Id))
                    .thenReturn(Optional.of(PlayerEntity.builder()
                            .id(player1Id).username("ash").passwordHash("x").build()));

            matchmakingService.join(player1Id, deckId1); // entra en cola

            MatchmakingStatusDto result = matchmakingService.join(player2Id, deckId2);

            assertThat(result.status()).isEqualTo("MATCHED");
            assertThat(result.gameId()).isEqualTo(gameId);
            assertThat(result.opponentName()).isEqualTo("ash");
        }

        @Test
        @DisplayName("Mismo jugador se re-une sin oponente → sigue en WAITING")
        void mismoJugadorReentrada_sigueEsperando() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));

            matchmakingService.join(player1Id, deckId1);
            MatchmakingStatusDto second = matchmakingService.join(player1Id, deckId1);

            assertThat(second.status()).isEqualTo("WAITING");
        }

        @Test
        @DisplayName("Jugador con partida PvP en curso → reconecta directamente (MATCHED)")
        void jugadorConPartidaEnCurso_reconecta() {
            UUID ongoingGameId = UUID.randomUUID();
            GameEntity ongoing = GameEntity.builder()
                    .id(ongoingGameId)
                    .player1Id(player1Id)
                    .player2Id(player2Id)
                    .gameState(GameStatusEnum.ACTIVE)
                    .build();
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of(ongoing));

            MatchmakingStatusDto result = matchmakingService.join(player1Id, deckId1);

            assertThat(result.status()).isEqualTo("MATCHED");
            assertThat(result.gameId()).isEqualTo(ongoingGameId);
            verify(deckRepository, never()).findById(any());
        }

        @Test
        @DisplayName("Mazo no encontrado → lanza IllegalArgumentException")
        void mazoNoExiste_lanzaExcepcion() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> matchmakingService.join(player1Id, deckId1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Mazo no encontrado");
        }

        @Test
        @DisplayName("Mazo pertenece a otro jugador → lanza IllegalArgumentException")
        void mazoDeOtroJugador_lanzaExcepcion() {
            DeckEntity wrongDeck = DeckEntity.builder()
                    .id(deckId1).playerId(UUID.randomUUID()).isValid(true).build();
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(wrongDeck));

            assertThatThrownBy(() -> matchmakingService.join(player1Id, deckId1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("El mazo no pertenece al jugador");
        }

        @Test
        @DisplayName("Mazo inválido → lanza IllegalArgumentException con mensaje descriptivo")
        void mazoNoValido_lanzaExcepcion() {
            DeckEntity invalidDeck = DeckEntity.builder()
                    .id(deckId1).playerId(player1Id).name("Roto").isValid(false).build();
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(invalidDeck));

            assertThatThrownBy(() -> matchmakingService.join(player1Id, deckId1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("no es válido");
        }
    }

    // ── status ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("status")
    class Status {

        @Test
        @DisplayName("Jugador en cola que fue emparejado → status retorna MATCHED con gameId")
        void jugadorEmparejado_retornaMatched() {
            UUID gameId = UUID.randomUUID();
            when(gameRepository.findOngoingGamesByPlayer(any())).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));
            when(deckRepository.findById(deckId2)).thenReturn(Optional.of(deck2));
            when(gameBootstrapService.startPvpGame(any(), any(), any(), any())).thenReturn(gameId);
            when(playerRepository.findById(player1Id)).thenReturn(Optional.empty());

            matchmakingService.join(player1Id, deckId1);
            matchmakingService.join(player2Id, deckId2); // empareja y guarda gameId para player1

            MatchmakingStatusDto result = matchmakingService.status(player1Id);

            assertThat(result.status()).isEqualTo("MATCHED");
            assertThat(result.gameId()).isEqualTo(gameId);
        }

        @Test
        @DisplayName("Jugador en cola sin oponente todavía → status retorna WAITING")
        void jugadorEnCola_retornaWaiting() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));

            matchmakingService.join(player1Id, deckId1);
            MatchmakingStatusDto result = matchmakingService.status(player1Id);

            assertThat(result.status()).isEqualTo("WAITING");
        }

        @Test
        @DisplayName("Jugador fuera de cola y sin partida → status retorna NONE")
        void jugadorSinCola_retornaNone() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());

            MatchmakingStatusDto result = matchmakingService.status(player1Id);

            assertThat(result.status()).isEqualTo("NONE");
        }

        @Test
        @DisplayName("Jugador con partida PvP activa detectada en BD → retorna MATCHED")
        void jugadorConPartidaActiva_retornaMatchedPorBD() {
            UUID ongoingGameId = UUID.randomUUID();
            GameEntity ongoing = GameEntity.builder()
                    .id(ongoingGameId)
                    .player1Id(player1Id)
                    .player2Id(player2Id)
                    .gameState(GameStatusEnum.ACTIVE)
                    .build();
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of(ongoing));

            MatchmakingStatusDto result = matchmakingService.status(player1Id);

            assertThat(result.status()).isEqualTo("MATCHED");
            assertThat(result.gameId()).isEqualTo(ongoingGameId);
        }
    }

    // ── cancel ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("cancel")
    class Cancel {

        @Test
        @DisplayName("Jugador en cola cancela → status posterior retorna NONE")
        void cancel_jugadorEnCola_saleDeQueue() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));

            matchmakingService.join(player1Id, deckId1);
            matchmakingService.cancel(player1Id);

            MatchmakingStatusDto result = matchmakingService.status(player1Id);

            assertThat(result.status()).isEqualTo("NONE");
        }

        @Test
        @DisplayName("Jugador que cancela libera el slot para que otro jugador pueda entrar")
        void cancel_liberaSlot_nuevoJugadorPuedeEntrar() {
            when(gameRepository.findOngoingGamesByPlayer(any())).thenReturn(List.of());
            when(deckRepository.findById(deckId1)).thenReturn(Optional.of(deck1));
            when(deckRepository.findById(deckId2)).thenReturn(Optional.of(deck2));

            matchmakingService.join(player1Id, deckId1);
            matchmakingService.cancel(player1Id);

            // Player 2 should enter as the new waiter, not be matched
            MatchmakingStatusDto result = matchmakingService.join(player2Id, deckId2);

            assertThat(result.status()).isEqualTo("WAITING");
            verify(gameBootstrapService, never()).startPvpGame(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Cancelar sin estar en cola no lanza excepción")
        void cancel_sinEstarEnCola_noLanzaExcepcion() {
            when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());

            matchmakingService.cancel(player1Id); // idempotent

            MatchmakingStatusDto result = matchmakingService.status(player1Id);
            assertThat(result.status()).isEqualTo("NONE");
        }
    }
}
