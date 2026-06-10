package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Optional actions phase (any order, all optional).
 *
 * Turn flags enforce per-turn limits:
 * - energyAttachedThisTurn:    only 1 Energy attachment allowed per turn
 * - retreatedThisTurn:         only 1 retreat allowed per turn
 * - supporterPlayedThisTurn:   only 1 Supporter allowed per turn
 *
 * Items and Abilities have no per-turn limit.
 * Flags are reset via resetTurnFlags() on each onEnter call.
 * END_TURN transitions to ATTACK phase where the player may attack or skip.
 */
public class MainPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(MainPhase.class);

    private final RuleValidator ruleValidator;

    private boolean energyAttachedThisTurn;
    private boolean retreatedThisTurn;
    private boolean supporterPlayedThisTurn;

    public MainPhase(RuleValidator ruleValidator) {
        this.ruleValidator = ruleValidator;
    }

    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        resetTurnFlags();
        log.info("Main phase iniciado — todas las acciones habilitadas");
    }

    /** Resets per-turn flags. Called automatically on onEnter for each new turn. */
    public void resetTurnFlags() {
        energyAttachedThisTurn = false;
        retreatedThisTurn = false;
        supporterPlayedThisTurn = false;
        log.debug("Flags de turno reseteados (energy={}, retreat={}, supporter={})",
                energyAttachedThisTurn, retreatedThisTurn, supporterPlayedThisTurn);
    }

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        validateAction(state, action);

        ActionTypeEnum type = action.getActionType();

        if (type == ActionTypeEnum.PLAY_BASIC_POKEMON)    return handlePlayBasicPokemon(state);
        if (type == ActionTypeEnum.EVOLVE_POKEMON)        return handleEvolvePokemon(state);
        if (type == ActionTypeEnum.ATTACH_ENERGY)         return handleAttachEnergy(state);
        if (type == ActionTypeEnum.PLAY_ITEM_TRAINER)     return handlePlayItemTrainer(state);
        if (type == ActionTypeEnum.PLAY_SUPPORTER_TRAINER) return handlePlaySupporterTrainer(state);
        if (type == ActionTypeEnum.PLAY_STADIUM_TRAINER)  return handlePlayStadiumTrainer(state);
        if (type == ActionTypeEnum.PLAY_TOOL_TRAINER)     return handlePlayToolTrainer(state);
        if (type == ActionTypeEnum.USE_ABILITY)           return handleUseAbility(state);
        if (type == ActionTypeEnum.RETREAT_POKEMON)       return handleRetreatPokemon(state);
        if (type == ActionTypeEnum.END_TURN) {
            log.info("Jugador termina Main phase — transicionando a ATTACK");
            return PhaseResult.successWithTransition(TurnPhaseTypeEnum.ATTACK);
        }

        return PhaseResult.failure("Acción no válida en Main phase: " + type);
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(
                ActionTypeEnum.PLAY_BASIC_POKEMON,
                ActionTypeEnum.EVOLVE_POKEMON,
                ActionTypeEnum.ATTACH_ENERGY,
                ActionTypeEnum.PLAY_ITEM_TRAINER,
                ActionTypeEnum.PLAY_SUPPORTER_TRAINER,
                ActionTypeEnum.PLAY_STADIUM_TRAINER,
                ActionTypeEnum.PLAY_TOOL_TRAINER,
                ActionTypeEnum.USE_ABILITY,
                ActionTypeEnum.RETREAT_POKEMON,
                ActionTypeEnum.END_TURN
        );
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.MAIN;
    }

    private PhaseResult handlePlayBasicPokemon(GameState state) {
        // TODO: retrieve chosen Basic Pokemon from PlayerAction.cardId once payload is available
        // TODO: validate card is SuperType=POKEMON / subtype=BASIC
        // TODO: call GameState.addToBench(playerId, pokemon) and pokemon.setEntryTurn(currentTurn)
        log.info("Pokémon Básico colocado en Banca");
        return PhaseResult.success();
    }

    private PhaseResult handleEvolvePokemon(GameState state) {
        // TODO: retrieve target PokemonCard from PlayerAction.cardId once available
        // TODO: call ruleValidator.validateEvolve(target, currentTurn) once GameState exposes currentTurn
        // ValidationResult result = ruleValidator.validateEvolve(target, currentTurn);
        // if (result.isInvalid()) return PhaseResult.failure(result.getErrorMessage());
        // TODO: replace target card on bench/active with evolution card
        log.info("Pokémon evolucionado");
        return PhaseResult.success();
    }

    private PhaseResult handleAttachEnergy(GameState state) {
        ValidationResult result = ruleValidator.validateAttachEnergy(energyAttachedThisTurn);
        if (result.isInvalid()) {
            log.warn("Attach energy rechazado: {}", result.getErrorMessage());
            return PhaseResult.failure(result.getErrorMessage());
        }
        // TODO: retrieve energy card and target Pokemon from PlayerAction once payload is available
        // TODO: call target.attachEnergy(energyCard) via GameState
        energyAttachedThisTurn = true;
        log.info("Energía unida — energyAttachedThisTurn = true");
        return PhaseResult.success();
    }

    private PhaseResult handlePlayItemTrainer(GameState state) {
        // Items have no per-turn limit.
        // TODO: retrieve TrainerCard from PlayerAction.cardId and dispatch to ItemEffectStrategy.execute()
        // once the strategy interface defines its execute(context) method (PTCG-57)
        log.info("Item Trainer jugado");
        return PhaseResult.success();
    }

    private PhaseResult handlePlaySupporterTrainer(GameState state) {
        ValidationResult result = ruleValidator.validateSupporter(supporterPlayedThisTurn);
        if (result.isInvalid()) {
            log.warn("Supporter rechazado: {}", result.getErrorMessage());
            return PhaseResult.failure(result.getErrorMessage());
        }
        // TODO: dispatch to SupporterEffectStrategy.execute() once method is defined (PTCG-57)
        supporterPlayedThisTurn = true;
        log.info("Partidario jugado — supporterPlayedThisTurn = true");
        return PhaseResult.success();
    }

    private PhaseResult handlePlayStadiumTrainer(GameState state) {
        // Only 1 Stadium active at a time; the new one replaces the existing.
        // No per-turn limit — a player may play a Stadium to replace the current one.
        // TODO: dispatch to StadiumEffectStrategy.execute() and replace existing stadium (PTCG-57)
        log.info("Estadio jugado");
        return PhaseResult.success();
    }

    private PhaseResult handlePlayToolTrainer(GameState state) {
        // Max 1 Tool per Pokemon. Tool stays attached until the Pokemon is discarded.
        // TODO: validate target Pokemon has no Tool already attached via GameState
        // TODO: dispatch to ToolEffectStrategy.onAttach() once method is defined (PTCG-57)
        log.info("Herramienta jugada");
        return PhaseResult.success();
    }

    private PhaseResult handleUseAbility(GameState state) {
        // Abilities have no per-turn limit (unless the ability itself says otherwise).
        // TODO: retrieve ability from PlayerAction.abilityId and validate ownership
        // TODO: execute ability effect
        log.info("Habilidad de Pokémon usada");
        return PhaseResult.success();
    }

    private PhaseResult handleRetreatPokemon(GameState state) {
        ValidationResult limitResult = ruleValidator.validateRetreatAction(retreatedThisTurn);
        if (limitResult.isInvalid()) {
            log.warn("Retiro rechazado (límite de turno): {}", limitResult.getErrorMessage());
            return PhaseResult.failure(limitResult.getErrorMessage());
        }
        // TODO: retrieve active Pokemon from GameState.getActivePokemon(playerId) once available
        // ValidationResult statusResult = ruleValidator.validateRetreat(activePokemon);
        // if (statusResult.isInvalid()) return PhaseResult.failure(statusResult.getErrorMessage());
        // TODO: pay retreat cost (discard energy) and switch active with bench Pokemon
        retreatedThisTurn = true;
        log.info("Pokémon Activo retirado — retreatedThisTurn = true");
        return PhaseResult.success();
    }
}
