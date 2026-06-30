package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameStateResponseDto;
import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.CardCacheChainService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameStateMapperImplTest {

    @Mock
    CardCacheChainService cardCacheService;

    @Mock
    EnergyValidator energyValidator;

    private GameStateMapperImpl mapper;

    @BeforeEach
    void setUp() {
        mapper = new GameStateMapperImpl(cardCacheService, energyValidator);
    }

    private PokemonCard buildPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private PokemonCard buildPokemonWithAttack(String id, String name) {
        Attack attack = new Attack("Tackle", 20, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(attack), null, null, PokemonStage.BASIC);
    }

    private GameEntity buildEntity(UUID id, UUID p1, UUID p2) {
        return GameEntity.builder()
                .id(id)
                .player1Id(p1)
                .player2Id(p2)
                .gameState(GameStatusEnum.ACTIVE)
                .turnNumber(1)
                .build();
    }

    private PlayerGameState buildPlayerState(UUID playerId, PokemonCard active) {
        PlayerGameState ps = new PlayerGameState(playerId, List.of());
        ps.setActivePokemon(active);
        return ps;
    }

    @Test
    void toView_nullState_returnsViewWithNullPlayers() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        GameStateResponseDto dto = mapper.toView(entity, null, player1, null);

        assertThat(dto).isNotNull();
        assertThat(dto.myPlayer()).isNull();
        assertThat(dto.opponent()).isNull();
        assertThat(dto.currentPhase()).isNull();
    }

    @Test
    void toView_activeState_returnsCorrectViews() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PokemonCard p1Active = buildPokemon("p1-card", "Charmander");
        PokemonCard p2Active = buildPokemon("p2-card", "Squirtle");

        PlayerGameState ps1 = buildPlayerState(player1, p1Active);
        PlayerGameState ps2 = buildPlayerState(player2, p2Active);

        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        when(cardCacheService.getCard(anyString())).thenReturn(Optional.empty());

        GameStateResponseDto dto = mapper.toView(entity, activeState, player1, null);

        assertThat(dto).isNotNull();
        assertThat(dto.myPlayer()).isNotNull();
        assertThat(dto.opponent()).isNotNull();
        assertThat(dto.currentPhase()).isEqualTo("MAIN");
    }

    @Test
    void toView_setupState_returnsSetupPhase() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PlayerGameState ps1 = buildPlayerState(player1, null);
        PlayerGameState ps2 = buildPlayerState(player2, null);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);

        SetupState setupState = new SetupState(gameId, states);

        GameStateResponseDto dto = mapper.toView(entity, setupState, player1, null);

        assertThat(dto.currentPhase()).isNotNull();
    }

    @Test
    void toView_viewerIsPlayer2_opponentIsPlayer1() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PokemonCard p1Active = buildPokemon("p1-card", "Charmander");
        PokemonCard p2Active = buildPokemon("p2-card", "Squirtle");
        PlayerGameState ps1 = buildPlayerState(player1, p1Active);
        PlayerGameState ps2 = buildPlayerState(player2, p2Active);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        when(cardCacheService.getCard(anyString())).thenReturn(Optional.empty());

        // viewer is player2, so opponent is player1
        GameStateResponseDto dto = mapper.toView(entity, activeState, player2, null);

        assertThat(dto.myPlayer()).isNotNull();
        assertThat(dto.myPlayer().playerId()).isEqualTo(player2);
    }

    @Test
    void toView_viewerIdNotInStates_myViewIsNull() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        UUID unknownViewer = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        // null GameState => empty map => viewer not found => null player views
        GameStateResponseDto dto = mapper.toView(entity, null, unknownViewer, null);

        assertThat(dto.myPlayer()).isNull();
        assertThat(dto.opponent()).isNull();
    }

    @Test
    void toView_soloGame_setsIsSoloTrue() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID aiOpponent = GameBootstrapService.AI_OPPONENT_ID;
        GameEntity entity = buildEntity(gameId, player1, aiOpponent);

        GameStateResponseDto dto = mapper.toView(entity, null, player1, null);

        assertThat(dto.isSolo()).isTrue();
    }

    @Test
    void toView_pvpGame_setsIsSoloFalse() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        GameStateResponseDto dto = mapper.toView(entity, null, player1, null);

        assertThat(dto.isSolo()).isFalse();
    }

    @Test
    void toView_nullTurnNumber_defaultsToZero() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = GameEntity.builder()
                .id(gameId).player1Id(player1).player2Id(player2)
                .gameState(GameStatusEnum.ACTIVE)
                .turnNumber(null)
                .build();

        GameStateResponseDto dto = mapper.toView(entity, null, player1, null);

        assertThat(dto.turnNumber()).isEqualTo(0);
    }

    @Test
    void toView_activePokemonNull_pokemonViewIsNull() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PlayerGameState ps1 = buildPlayerState(player1, null); // no active pokemon
        PlayerGameState ps2 = buildPlayerState(player2, null);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        GameStateResponseDto dto = mapper.toView(entity, activeState, player1, null);

        assertThat(dto.myPlayer().activePokemon()).isNull();
    }

    @Test
    void toView_cardWithBasicIdPrefix_imageUrlNull() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PokemonCard basicPokemon = buildPokemon("basic-fire", "Fire Pokemon"); // starts with "basic-"
        PlayerGameState ps1 = buildPlayerState(player1, basicPokemon);
        PlayerGameState ps2 = buildPlayerState(player2, null);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        GameStateResponseDto dto = mapper.toView(entity, activeState, player1, null);

        assertThat(dto.myPlayer().activePokemon().imageUrl()).isNull();
    }

    @Test
    void toView_pokemonWithAttackAndEnergy_mapsCorrectly() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PokemonCard pokemon = buildPokemonWithAttack("xy1-1", "Charizard");
        EnergyCard energy = new EnergyCard("e1", "Fire Energy", List.of(), false,
                EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
        pokemon.attachEnergy(energy);

        PlayerGameState ps1 = buildPlayerState(player1, pokemon);
        PlayerGameState ps2 = buildPlayerState(player2, null);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        when(cardCacheService.getCard("xy1-1")).thenReturn(Optional.empty());
        when(energyValidator.hasEnoughEnergy(any(), any())).thenReturn(false);

        GameStateResponseDto dto = mapper.toView(entity, activeState, player1, null);

        assertThat(dto.myPlayer().activePokemon()).isNotNull();
        assertThat(dto.myPlayer().activePokemon().attachedEnergies()).hasSize(1);
        assertThat(dto.myPlayer().activePokemon().attacks()).hasSize(1);
    }

    @Test
    void toView_cardWithImageFromCache_returnsImageUrl() {
        UUID gameId = UUID.randomUUID();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        GameEntity entity = buildEntity(gameId, player1, player2);

        PokemonCard pokemon = buildPokemon("xy1-100", "Pikachu");
        PlayerGameState ps1 = buildPlayerState(player1, pokemon);
        PlayerGameState ps2 = buildPlayerState(player2, null);
        Map<UUID, PlayerGameState> states = Map.of(player1, ps1, player2, ps2);
        ActiveState activeState = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);

        PokemonTcgCardDto.CardImages images = new PokemonTcgCardDto.CardImages("http://img.example.com/small.jpg", null);
        PokemonTcgCardDto cachedCard = new PokemonTcgCardDto("xy1-100", "Pikachu", "Pokémon",
                List.of("Basic"), "60", List.of("Lightning"), null, List.of(), null, null, null,
                null, null, images);
        when(cardCacheService.getCard("xy1-100")).thenReturn(Optional.of(cachedCard));

        GameStateResponseDto dto = mapper.toView(entity, activeState, player1, null);

        assertThat(dto.myPlayer().activePokemon().imageUrl())
                .isEqualTo("http://img.example.com/small.jpg");
    }
}
