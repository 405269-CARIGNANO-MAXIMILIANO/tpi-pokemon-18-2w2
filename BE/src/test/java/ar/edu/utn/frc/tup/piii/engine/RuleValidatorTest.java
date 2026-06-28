package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("RuleValidator")
class RuleValidatorTest {

    @Mock EnergyValidator energyValidator;
    @Mock StatusEffectManagerService statusEffectManager;

    @InjectMocks RuleValidator ruleValidator;

    private PokemonCard charmander;
    private Attack tackle;

    @BeforeEach
    void setUp() {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        tackle = new Attack("Tackle", 30, cost, null, List.of(), DamageTypeEnum.NORMAL);
        charmander = new PokemonCard("c-001", "Charmander", CardTypeEnum.FIRE,
                List.of(), false, 60, List.of(tackle), null, null, PokemonStage.BASIC);
    }

    // ── validateAttack ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateAttack")
    class ValidateAttack {

        @Test
        @DisplayName("Puede atacar y tiene energía suficiente → resultado válido")
        void puedeAtacar_energiaSuficiente_ok() {
            when(statusEffectManager.canAttack(charmander)).thenReturn(true);
            when(energyValidator.hasEnoughEnergy(charmander, tackle)).thenReturn(true);

            ValidationResult result = ruleValidator.validateAttack(charmander, tackle);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Status impide atacar → error con nombre del Pokémon en el mensaje")
        void statusImpidenAtaque_retornaError() {
            charmander.setPrimaryStatus(StatusEffectEnum.PARALYZED);
            when(statusEffectManager.canAttack(charmander)).thenReturn(false);

            ValidationResult result = ruleValidator.validateAttack(charmander, tackle);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Charmander");
            assertThat(result.getErrorMessage()).contains("no puede atacar");
        }

        @Test
        @DisplayName("Puede atacar pero energía insuficiente → error con nombre del ataque")
        void energiaInsuficiente_retornaError() {
            when(statusEffectManager.canAttack(charmander)).thenReturn(true);
            when(energyValidator.hasEnoughEnergy(charmander, tackle)).thenReturn(false);
            when(energyValidator.getRequiredEnergyTypes(tackle)).thenReturn(Map.of(EnergyTypeEnum.FIRE, 1));
            when(energyValidator.getCurrentEnergyTypes(charmander)).thenReturn(Map.of());

            ValidationResult result = ruleValidator.validateAttack(charmander, tackle);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Energía insuficiente");
            assertThat(result.getErrorMessage()).contains("Tackle");
        }

        @Test
        @DisplayName("ASLEEP impide atacar → el mensaje incluye el status")
        void statusAsleep_mensajeIncluyeStatus() {
            charmander.setPrimaryStatus(StatusEffectEnum.ASLEEP);
            when(statusEffectManager.canAttack(charmander)).thenReturn(false);

            ValidationResult result = ruleValidator.validateAttack(charmander, tackle);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("ASLEEP");
        }
    }

    // ── validateRetreat ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateRetreat")
    class ValidateRetreat {

        @Test
        @DisplayName("Pokémon sin status → puede retirarse")
        void sinStatus_puedeRetirarse() {
            when(statusEffectManager.canRetreat(charmander)).thenReturn(true);

            ValidationResult result = ruleValidator.validateRetreat(charmander);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Status impide retiro → error con nombre del Pokémon")
        void statusImpidenRetiro_retornaError() {
            charmander.setPrimaryStatus(StatusEffectEnum.ASLEEP);
            when(statusEffectManager.canRetreat(charmander)).thenReturn(false);

            ValidationResult result = ruleValidator.validateRetreat(charmander);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Charmander");
            assertThat(result.getErrorMessage()).contains("no puede retirarse");
        }

        @Test
        @DisplayName("PARALYZED impide retiro → el mensaje incluye el status")
        void paralyzed_mensajeIncluyeStatus() {
            charmander.setPrimaryStatus(StatusEffectEnum.PARALYZED);
            when(statusEffectManager.canRetreat(charmander)).thenReturn(false);

            ValidationResult result = ruleValidator.validateRetreat(charmander);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("PARALYZED");
        }
    }

    // ── validateEvolve ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateEvolve")
    class ValidateEvolve {

        @Test
        @DisplayName("entryTurn distinto del turno actual → puede evolucionar")
        void turnoPosterior_puedeEvolucionar() {
            charmander.setEntryTurn(2);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 5);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("entryTurn igual al turno actual → no puede evolucionar")
        void mismoTurno_noPuedeEvolucionar() {
            charmander.setEntryTurn(4);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 4);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Charmander");
            assertThat(result.getErrorMessage()).contains("mismo turno");
        }

        @Test
        @DisplayName("entryTurn = 1 y currentTurn = 1 → no puede evolucionar en turno 1")
        void turnoUno_noPuedeEvolucionar() {
            charmander.setEntryTurn(1);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 1);

            assertThat(result.isValid()).isFalse();
        }

        @Test
        @DisplayName("entryTurn = 0 y currentTurn = 3 → puede evolucionar (turno diferente)")
        void entryTurnCero_turnoDiferente_puedeEvolucionar() {
            charmander.setEntryTurn(0);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 3);

            assertThat(result.isValid()).isTrue();
        }
    }

    // ── validateAttachEnergy ──────────────────────────────────────────────────

    @Nested
    @DisplayName("validateAttachEnergy")
    class ValidateAttachEnergy {

        @Test
        @DisplayName("No adjuntó energía este turno → puede adjuntar")
        void noAdjuntoEnergía_puedeAdjuntar() {
            ValidationResult result = ruleValidator.validateAttachEnergy(false);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Ya adjuntó energía este turno → error")
        void yaAdjuntoEnergia_retornaError() {
            ValidationResult result = ruleValidator.validateAttachEnergy(true);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Ya uniste una Energía este turno");
        }
    }

    // ── validateSupporter ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateSupporter")
    class ValidateSupporter {

        @Test
        @DisplayName("No jugó Partidario este turno → puede jugar")
        void noJugoPartidario_puedeJugar() {
            ValidationResult result = ruleValidator.validateSupporter(false);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Ya jugó Partidario este turno → error")
        void yaJugoPartidario_retornaError() {
            ValidationResult result = ruleValidator.validateSupporter(true);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Ya jugaste un Partidario este turno");
        }
    }

    // ── validateRetreatAction ─────────────────────────────────────────────────

    @Nested
    @DisplayName("validateRetreatAction")
    class ValidateRetreatAction {

        @Test
        @DisplayName("No retiró Pokémon este turno → puede retirarse")
        void noRetiro_puedeRetirar() {
            ValidationResult result = ruleValidator.validateRetreatAction(false);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Ya retiró Pokémon este turno → error")
        void yaRetiro_retornaError() {
            ValidationResult result = ruleValidator.validateRetreatAction(true);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Ya retiraste tu Pokémon Activo este turno");
        }
    }

    // ── validateTrainerPlay ───────────────────────────────────────────────────

    @Nested
    @DisplayName("validateTrainerPlay")
    class ValidateTrainerPlay {

        @Test
        @DisplayName("Supporter no jugado aún → válido")
        void supporterNoJugado_ok() {
            TrainerCard supporter = new TrainerCard(
                    "s-1", "Shauna", List.of(), false,
                    TrainerTypeEnum.SUPPORTER, "Draw 5", false);
            ActiveState state = mock(ActiveState.class);
            when(state.isSupporterPlayedThisTurn()).thenReturn(false);

            ValidationResult result = ruleValidator.validateTrainerPlay(supporter, state);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Supporter ya jugado este turno → error")
        void supporterYaJugado_error() {
            TrainerCard supporter = new TrainerCard(
                    "s-1", "Shauna", List.of(), false,
                    TrainerTypeEnum.SUPPORTER, "Draw 5", false);
            ActiveState state = mock(ActiveState.class);
            when(state.isSupporterPlayedThisTurn()).thenReturn(true);

            ValidationResult result = ruleValidator.validateTrainerPlay(supporter, state);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Partidario");
        }

        @Test
        @DisplayName("Item nunca tiene restricción de turno → siempre válido")
        void item_siempreValido() {
            TrainerCard item = new TrainerCard(
                    "i-1", "Roller Skates", List.of(), false,
                    TrainerTypeEnum.ITEM, "Flip coin", false);
            ActiveState state = mock(ActiveState.class);

            ValidationResult result = ruleValidator.validateTrainerPlay(item, state);

            assertThat(result.isValid()).isTrue();
        }
    }

    // ── validateTool ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateTool")
    class ValidateTool {

        @Test
        @DisplayName("Pokémon sin herramienta → válido")
        void sinHerramienta_ok() {
            ValidationResult result = ruleValidator.validateTool(charmander);
            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("Pokémon ya tiene herramienta equipada → error con nombre del Pokémon")
        void conHerramienta_error() {
            TrainerCard tool = new TrainerCard(
                    "t-1", "Giant Cape", List.of(), false,
                    TrainerTypeEnum.TOOL, "Adds 10 HP", false);
            charmander.equipTool(tool);

            ValidationResult result = ruleValidator.validateTool(charmander);

            assertThat(result.isValid()).isFalse();
            assertThat(result.getErrorMessage()).contains("Charmander");
        }
    }
}
