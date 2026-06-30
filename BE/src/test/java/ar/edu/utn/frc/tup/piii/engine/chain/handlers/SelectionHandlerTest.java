package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipelineException;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SelectionHandlerTest {

    private static final UUID ATTACKER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DEFENDER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Mock
    private GameState gameState;

    private SelectionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new SelectionHandler();
    }

    @Test
    void noExplicitTarget_usesOpponentActivePokemon() {
        PokemonCard attacker = pokemon(ATTACKER_ID, CardTypeEnum.FIRE);
        PokemonCard opponent = pokemon(DEFENDER_ID, CardTypeEnum.WATER);
        AttackContext ctx = contextWithoutDefender(attacker, gameState);

        when(gameState.getOpponentActivePokemon(attacker)).thenReturn(Optional.of(opponent));

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDefender()).isSameAs(opponent);
    }

    @Test
    void explicitTarget_validatesIsInPlay() {
        PokemonCard attacker = pokemon(ATTACKER_ID, CardTypeEnum.FIRE);
        PokemonCard defender = pokemon(DEFENDER_ID, CardTypeEnum.WATER);
        AttackContext ctx = contextWithDefender(attacker, defender, gameState);

        when(gameState.findPokemonById(DEFENDER_ID)).thenReturn(Optional.of(defender));

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDefender()).isSameAs(defender);
    }

    @Test
    void explicitTarget_notInPlay_throwsException() {
        PokemonCard attacker = pokemon(ATTACKER_ID, CardTypeEnum.FIRE);
        PokemonCard defender = pokemon(DEFENDER_ID, CardTypeEnum.WATER);
        AttackContext ctx = contextWithDefender(attacker, defender, gameState);

        when(gameState.findPokemonById(DEFENDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("no está en juego");
    }

    @Test
    void noActivePokemon_throwsException() {
        PokemonCard attacker = pokemon(ATTACKER_ID, CardTypeEnum.FIRE);
        AttackContext ctx = contextWithoutDefender(attacker, gameState);

        when(gameState.getOpponentActivePokemon(attacker)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackPipelineException.class)
            .hasMessageContaining("no tiene Pokémon Activo");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(UUID id, CardTypeEnum type) {
        return new PokemonCard(
            id.toString(), "Pokemon-" + id, type, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack attack() {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        return new Attack("Ember", 30, cost, null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext contextWithoutDefender(PokemonCard attacker, GameState gs) {
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack())
            .gameState(gs)
            .build();
    }

    private AttackContext contextWithDefender(PokemonCard attacker, PokemonCard defender, GameState gs) {
        return AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack())
            .gameState(gs)
            .build();
    }

    @Test
    void explicitTarget_withNonUuidId_skipsValidation_andPasses() {
        // When the defender's id is not a UUID (e.g. a plain card id like "xy1-10"),
        // validateDefenderIsInPlay should return without querying gameState.
        PokemonCard attacker = pokemon(ATTACKER_ID, CardTypeEnum.FIRE);
        PokemonCard defenderNonUuid = new ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard(
            "xy1-10", "Bulbasaur", CardTypeEnum.GRASS, List.of(), false,
            60, List.of(), null, null, ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage.BASIC);
        AttackContext ctx = contextWithDefender(attacker, defenderNonUuid, gameState);

        // No mock interaction needed — tryParseUuid returns null → no gameState call
        AttackContext result = handler.handle(ctx);

        assertThat(result.getDefender()).isSameAs(defenderNonUuid);
    }
}
