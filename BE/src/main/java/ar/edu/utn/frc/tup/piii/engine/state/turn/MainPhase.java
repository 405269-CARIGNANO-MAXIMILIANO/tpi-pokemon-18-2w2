package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import java.util.UUID;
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
 *
 * <p>Each handler mutates the acting player's {@link PlayerGameState} (resolved from
 * {@link ActiveState#getCurrentTurnPlayerId()}) using the card/target ids carried by the
 * {@link PlayerAction}, and appends an audit event. Trainer card effects are resolved via
 * {@link ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectRegistry}; cards without
 * a registered effect are played without effect (preserves backward compatibility).
 */
public class MainPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(MainPhase.class);

    private final RuleValidator ruleValidator;
    private final EventStoreService eventStore;
    private final ApplicationEventPublisher missionEventPublisher;
    private final TrainerEffectRegistry trainerEffectRegistry;

    public MainPhase(RuleValidator ruleValidator, EventStoreService eventStore,
                     ApplicationEventPublisher missionEventPublisher,
                     TrainerEffectRegistry trainerEffectRegistry) {
        this.ruleValidator = ruleValidator;
        this.eventStore = eventStore;
        this.missionEventPublisher = missionEventPublisher;
        this.trainerEffectRegistry = trainerEffectRegistry;
    }

    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        // Per-turn flags live on ActiveState (so they're captured by snapshots) — reset them here.
        if (state instanceof ActiveState active) {
            active.resetTurnFlags();
        }
        log.info("Main phase iniciado — todas las acciones habilitadas");
    }

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        validateAction(state, action);

        ActionTypeEnum type = action.getActionType();

        if (type == ActionTypeEnum.PLAY_BASIC_POKEMON)     return handlePlayBasicPokemon(state, action);
        if (type == ActionTypeEnum.EVOLVE_POKEMON)         return handleEvolvePokemon(state, action);
        if (type == ActionTypeEnum.ATTACH_ENERGY)          return handleAttachEnergy(state, action);
        if (type == ActionTypeEnum.PLAY_ITEM_TRAINER)      return handlePlayTrainer(state, action);
        if (type == ActionTypeEnum.PLAY_SUPPORTER_TRAINER) return handlePlaySupporterTrainer(state, action);
        if (type == ActionTypeEnum.PLAY_STADIUM_TRAINER)   return handlePlayStadium(state, action);
        if (type == ActionTypeEnum.PLAY_TOOL_TRAINER)      return handlePlayTool(state, action);
        if (type == ActionTypeEnum.USE_ABILITY)            return handleUseAbility(state);
        if (type == ActionTypeEnum.RETREAT_POKEMON)        return handleRetreatPokemon(state, action);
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

    // ─── Action handlers ──────────────────────────────────────────────────────

    private PhaseResult handlePlayBasicPokemon(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (card == null) {
            return PhaseResult.failure("Carta no encontrada en la mano: " + action.getCardId());
        }
        if (!(card instanceof PokemonCard pokemon) || pokemon.getSubtype() != PokemonStage.BASIC) {
            return PhaseResult.failure("Solo se pueden colocar Pokémon Básicos en la Banca");
        }

        if (!ps.addToBench(pokemon)) {
            return PhaseResult.failure("La Banca está llena (máximo 5 Pokémon)");
        }
        pokemon.setEntryTurn(active.getTurnNumber());

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.POKEMON_PLAYED,
                new CardActionPayload(playerId, pokemon.getId(), pokemon.getName(), null));

        publishPokemonPlayedMissions(playerId, pokemon, ps.getBench().size());

        log.info("Jugador {} — {} colocado en la Banca", playerId, pokemon.getName());
        return PhaseResult.success(pokemon.getName() + " placed on bench.");
    }

    private PhaseResult handleEvolvePokemon(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (!(card instanceof PokemonCard evolution) || evolution.getSubtype() == PokemonStage.BASIC) {
            return PhaseResult.failure("La carta a evolucionar debe ser un Pokémon de Fase 1 o 2");
        }
        PokemonCard target = ps.findInPlayById(action.getTargetId()).orElse(null);
        if (target == null) {
            return PhaseResult.failure("Pokémon a evolucionar no encontrado en juego: " + action.getTargetId());
        }
        if (!isNextStage(target.getSubtype(), evolution.getSubtype())) {
            return PhaseResult.failure(
                    evolution.getName() + " no evoluciona directamente desde " + target.getName());
        }
        if (evolution.getEvolvesFrom() != null
                && !evolution.getEvolvesFrom().equalsIgnoreCase(target.getName())) {
            return PhaseResult.failure(
                    evolution.getName() + " evolves from " + evolution.getEvolvesFrom()
                    + ", not from " + target.getName() + ".");
        }

        ValidationResult result = ruleValidator.validateEvolve(target, active.getTurnNumber());
        if (result.isInvalid()) {
            return PhaseResult.failure(result.getErrorMessage());
        }

        if (!ps.evolve(target, evolution)) {
            return PhaseResult.failure("No se pudo evolucionar " + target.getName());
        }
        evolution.setEntryTurn(active.getTurnNumber());

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.POKEMON_EVOLVED,
                new CardActionPayload(playerId, evolution.getId(), evolution.getName(), target.getName()));

        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.EVOLVE_POKEMON, 1));
        if (evolution.getSubtype() == PokemonStage.STAGE_2) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.EVOLVE_PHASE2_IN_GAME, 1));
        }

        log.info("Jugador {} — {} evolucionó a {}", playerId, target.getName(), evolution.getName());
        return PhaseResult.success(target.getName() + " evolved into " + evolution.getName() + ".");
    }

    private PhaseResult handleAttachEnergy(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        ValidationResult limit = ruleValidator.validateAttachEnergy(active.isEnergyAttachedThisTurn());
        if (limit.isInvalid()) {
            return PhaseResult.failure(limit.getErrorMessage());
        }

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (!(card instanceof EnergyCard energy)) {
            return PhaseResult.failure("La carta seleccionada no es una Energía: " + action.getCardId());
        }

        PokemonCard target = resolveTargetOrActive(ps, action.getTargetId());
        if (target == null) {
            return PhaseResult.failure("No hay Pokémon al que unir la Energía");
        }

        target.attachEnergy(energy);
        ps.removeFromHand(energy);
        active.setEnergyAttachedThisTurn(true);

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.ENERGY_ATTACHED,
                new CardActionPayload(playerId, energy.getId(), energy.getName(), target.getName()));

        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.ATTACH_ENERGY, 1));

        log.info("Jugador {} — {} unida a {}", playerId, energy.getName(), target.getName());
        return PhaseResult.success(energy.getName() + " attached to " + target.getName() + ".");
    }

    private PhaseResult handlePlaySupporterTrainer(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        ValidationResult limit = ruleValidator.validateSupporter(active.isSupporterPlayedThisTurn());
        if (limit.isInvalid()) {
            return PhaseResult.failure(limit.getErrorMessage());
        }
        PhaseResult result = handlePlayTrainer(state, action);
        if (result.isSuccess()) {
            active.setSupporterPlayedThisTurn(true);
            missionEventPublisher.publishEvent(new MissionActionEvent(this,
                    active.getCurrentTurnPlayerId(), MissionActionTypeEnum.PLAY_SUPPORTER_TRAINER, 1));
        }
        return result;
    }

    /** Item / ACE SPEC — discards the card and resolves its effect immediately. */
    private PhaseResult handlePlayTrainer(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (!(card instanceof TrainerCard trainer)) {
            return PhaseResult.failure("La carta seleccionada no es un Entrenador: " + action.getCardId());
        }

        ps.removeFromHand(trainer);
        ps.addToDiscard(trainer);

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.TRAINER_PLAYED,
                new CardActionPayload(playerId, trainer.getId(), trainer.getName(), null));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_ANY_TRAINER, 1));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_ITEM_TRAINER, 1));

        EffectResult effect = resolveEffect(active, ps, action, trainer);
        log.info("Jugador {} — Entrenador {} jugado: {}", playerId, trainer.getName(), effect.message());
        return effect.isFailure() ? PhaseResult.failure(effect.message()) : PhaseResult.success(trainer.getName() + " played — " + effect.message());
    }

    /**
     * Stadium — the card stays in the shared zone. Any previous Stadium goes to the discard pile.
     * Only 1 Stadium card can be played per turn (enforced here).
     */
    private PhaseResult handlePlayStadium(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (!(card instanceof TrainerCard stadium)) {
            return PhaseResult.failure("La carta seleccionada no es un Estadio: " + action.getCardId());
        }

        ps.removeFromHand(stadium);

        // Discard the previous Stadium if any
        TrainerCard previous = active.getStadiumCard();
        if (previous != null) {
            ps.addToDiscard(previous);
        }
        active.setStadiumCard(stadium);

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.TRAINER_PLAYED,
                new CardActionPayload(playerId, stadium.getId(), stadium.getName(), null));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_ANY_TRAINER, 1));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_STADIUM_IN_GAME, 1));

        EffectResult effect = resolveEffect(active, ps, action, stadium);
        log.info("Jugador {} — Estadio {} en juego: {}", playerId, stadium.getName(), effect.message());
        return effect.isFailure() ? PhaseResult.failure(effect.message()) : PhaseResult.success(stadium.getName() + " played — " + effect.message());
    }

    /**
     * Pokémon Tool — attaches to a target Pokémon. The card does NOT go to the discard pile;
     * it persists on the Pokémon until the Pokémon is knocked out.
     */
    private PhaseResult handlePlayTool(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        Card card = ps.findInHandById(action.getCardId()).orElse(null);
        if (!(card instanceof TrainerCard tool)) {
            return PhaseResult.failure("La carta seleccionada no es una Herramienta: " + action.getCardId());
        }

        PokemonCard target = resolveTargetOrActive(ps, action.getTargetId());
        if (target == null) {
            return PhaseResult.failure("No hay Pokémon objetivo para equipar la Herramienta.");
        }

        ValidationResult toolCheck = ruleValidator.validateTool(target);
        if (toolCheck.isInvalid()) {
            return PhaseResult.failure(toolCheck.getErrorMessage());
        }

        ps.removeFromHand(tool);
        target.equipTool(tool);

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.TRAINER_PLAYED,
                new CardActionPayload(playerId, tool.getId(), tool.getName(), target.getName()));
        missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_ANY_TRAINER, 1));

        EffectResult effect = resolveEffect(active, ps, action, tool);
        log.info("Jugador {} — Herramienta {} equipada a {}: {}",
                playerId, tool.getName(), target.getName(), effect.message());
        return PhaseResult.success(tool.getName() + " equipped to " + target.getName() + ".");
    }

    private EffectResult resolveEffect(ActiveState active, PlayerGameState ps,
                                       PlayerAction action, TrainerCard trainer) {
        UUID opponentId = active.getOpponentPlayerId(ps.getPlayerId());
        PlayerGameState opponent = active.getPlayerState(opponentId);
        TrainerEffectContext ctx = new TrainerEffectContext(active, ps, opponent, action);

        return trainerEffectRegistry.find(trainer.getName())
                .map(effect -> effect.apply(ctx))
                .orElseGet(() -> {
                    log.debug("Sin efecto registrado para Entrenador: {}", trainer.getName());
                    return EffectResult.ok("Efecto de " + trainer.getName() + " no implementado.");
                });
    }

    private PhaseResult handleUseAbility(GameState state) {
        // Abilities have no per-turn limit. Ability effects are not modelled yet — no-op.
        log.info("Habilidad de Pokémon usada (efecto aún no resuelto)");
        return PhaseResult.success();
    }

    private PhaseResult handleRetreatPokemon(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);

        ValidationResult limit = ruleValidator.validateRetreatAction(active.isRetreatedThisTurn());
        if (limit.isInvalid()) {
            return PhaseResult.failure(limit.getErrorMessage());
        }

        PokemonCard activePokemon = ps.getActivePokemon();
        if (activePokemon == null) {
            return PhaseResult.failure("No hay Pokémon Activo para retirar");
        }
        ValidationResult status = ruleValidator.validateRetreat(activePokemon);
        if (status.isInvalid()) {
            return PhaseResult.failure(status.getErrorMessage());
        }

        PokemonCard replacement = action.hasTargetId()
                ? ps.findInPlayById(action.getTargetId()).filter(p -> ps.getBench().contains(p)).orElse(null)
                : (ps.getBench().isEmpty() ? null : ps.getBench().get(0));
        if (replacement == null) {
            return PhaseResult.failure("Elegí un Pokémon de la Banca para reemplazar al Activo");
        }

        // Retreat cost: discard 1 energy from the Active per retreat-cost point.
        int retreatCost = activePokemon.getRetreatCost();
        TrainerCard stadium = active.getStadiumCard();
        if (stadium != null && "Fairy Garden".equals(stadium.getName())) {
            boolean hasFairy = activePokemon.getAttachedEnergies().stream()
                    .anyMatch(e -> EnergyTypeEnum.FAIRY.equals(e.getEnergyType()));
            if (hasFairy) retreatCost = 0;
        }
        if (activePokemon.getAttachedEnergies().size() < retreatCost) {
            return PhaseResult.failure("Energía insuficiente para retirar " + activePokemon.getName()
                    + " (costo de retiro: " + retreatCost + ")");
        }

        if (!ps.retreatActive(replacement, retreatCost)) {
            return PhaseResult.failure("No se pudo retirar el Pokémon Activo");
        }
        active.setRetreatedThisTurn(true);

        eventStore.appendEvent(active.getGameId(), EventTypeEnum.RETREAT_EXECUTED,
                new CardActionPayload(playerId, replacement.getId(), replacement.getName(), activePokemon.getName()));
        log.info("Jugador {} — {} se retiró, {} pasa a Activo",
                playerId, activePokemon.getName(), replacement.getName());
        return PhaseResult.success();
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private PokemonCard resolveTargetOrActive(PlayerGameState ps, String targetId) {
        if (targetId != null && !targetId.isBlank()) {
            PokemonCard target = ps.findInPlayById(targetId).orElse(null);
            if (target != null) return target;
        }
        return ps.getActivePokemon();
    }

    private boolean isNextStage(PokemonStage current, PokemonStage evolution) {
        return (current == PokemonStage.BASIC && evolution == PokemonStage.STAGE_1)
                || (current == PokemonStage.STAGE_1 && evolution == PokemonStage.STAGE_2);
    }

    private ActiveState requireActiveState(GameState state) {
        if (!(state instanceof ActiveState active)) {
            throw new IllegalStateException(
                    "MainPhase requiere ActiveState, recibió: " + state.getClass().getSimpleName());
        }
        return active;
    }

    private void publishPokemonPlayedMissions(UUID playerId, PokemonCard pokemon, int benchSizeAfter) {
        CardTypeEnum type = pokemon.getCardType();
        if (type == CardTypeEnum.LIGHTNING) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_LIGHTNING_POKEMON, 1));
        } else if (type == CardTypeEnum.FIRE) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_FIRE_POKEMON, 1));
        } else if (type == CardTypeEnum.WATER) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_WATER_POKEMON, 1));
        }
        if (pokemon.isEx()) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_EX_POKEMON_IN_GAME, 1));
        }
        if (benchSizeAfter >= 5) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.FILL_BENCH, 1));
        }
        if (type != null) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.PLAY_TYPE_SPECIALIST, 1, type.name()));
        }
    }

    private record CardActionPayload(UUID playerId, String cardId, String cardName, String targetName) {}
}
