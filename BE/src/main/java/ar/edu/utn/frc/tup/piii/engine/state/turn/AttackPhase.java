package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * PTCG-54 — Attack phase.
 *
 * Manages the attack resolution for the active player's Pokémon:
 * - Validates the attacker can attack (not Asleep/Paralyzed, enough energy)
 * - Builds an AttackContext from the current GameState
 * - Executes the 7-step AttackPipeline (chain of responsibility)
 * - Processes KO results and checks victory conditions
 * - Transitions to BETWEEN_TURNS or GAME_OVER
 *
 * Valid actions:
 *   USE_ATTACK  — run the pipeline; always ends the turn
 *   SKIP_ATTACK — pass without attacking; transitions to BETWEEN_TURNS
 */
public class AttackPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(AttackPhase.class);

    private final AttackPipeline attackPipeline;
    private final KnockoutProcessor knockoutProcessor;
    private final VictoryConditionChecker victoryConditionChecker;
    private final RuleValidator ruleValidator;
    private final EnergyValidator energyValidator;
    private final EventStoreService eventStore;
    private final GameEventPublisherInterface eventPublisher;
    private final ApplicationEventPublisher missionEventPublisher;

    public AttackPhase(AttackPipeline attackPipeline,
                       KnockoutProcessor knockoutProcessor,
                       VictoryConditionChecker victoryConditionChecker,
                       RuleValidator ruleValidator,
                       EnergyValidator energyValidator,
                       EventStoreService eventStore,
                       GameEventPublisherInterface eventPublisher,
                       ApplicationEventPublisher missionEventPublisher) {
        this.attackPipeline = attackPipeline;
        this.knockoutProcessor = knockoutProcessor;
        this.victoryConditionChecker = victoryConditionChecker;
        this.ruleValidator = ruleValidator;
        this.energyValidator = energyValidator;
        this.eventStore = eventStore;
        this.eventPublisher = eventPublisher;
        this.missionEventPublisher = missionEventPublisher;
    }

    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        ActiveState active = requireActiveState(state);
        UUID currentPlayerId = active.getCurrentTurnPlayerId();

        eventPublisher.publish(new TurnPhaseEvent(
                active.getGameId(), currentPlayerId, TurnPhaseTypeEnum.ATTACK));

        active.getActivePokemon(currentPlayerId).ifPresent(attacker ->
                log.info("ATTACK phase — atacante: {} (status: {})",
                        attacker.getName(), attacker.getPrimaryStatus()));
    }

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        ActiveState active = requireActiveState(state);
        // Official rule: the player who goes first cannot attack on turn 1.
        if (action.getActionType() == ActionTypeEnum.USE_ATTACK && active.getTurnNumber() == 1) {
            return PhaseResult.failure("El jugador que empieza no puede atacar en el primer turno.");
        }
        validateAction(state, action);

        ActionTypeEnum type = action.getActionType();

        if (type == ActionTypeEnum.SKIP_ATTACK) {
            log.info("Jugador {} pasó sin atacar", active.getCurrentTurnPlayerId());
            eventStore.appendEvent(active.getGameId(), EventTypeEnum.ATTACK_DECLARED,
                    new SkipPayload(active.getCurrentTurnPlayerId()));
            return PhaseResult.successWithTransition(TurnPhaseTypeEnum.BETWEEN_TURNS);
        }

        if (type == ActionTypeEnum.USE_ATTACK) {
            return handleAttack(active, action);
        }

        return PhaseResult.failure("Acción no válida en ATTACK phase: " + type);
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        if (state instanceof ActiveState active && active.getTurnNumber() == 1) {
            return Set.of(ActionTypeEnum.SKIP_ATTACK);
        }
        return Set.of(ActionTypeEnum.USE_ATTACK, ActionTypeEnum.SKIP_ATTACK);
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.ATTACK;
    }

    // ─── private ─────────────────────────────────────────────────────────────

    private PhaseResult handleAttack(ActiveState state, PlayerAction action) {
        UUID currentPlayerId = state.getCurrentTurnPlayerId();
        UUID opponentId = state.getOpponentPlayerId(currentPlayerId);

        PokemonCard attacker = state.getActivePokemon(currentPlayerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Jugador " + currentPlayerId + " no tiene Pokémon Activo"));

        PokemonCard defender = state.getActivePokemon(opponentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Oponente " + opponentId + " no tiene Pokémon Activo"));

        ValidationResult canAttack = ruleValidator.validateAttack(
                attacker, resolveAttack(attacker, action));
        if (canAttack.isInvalid()) {
            log.warn("Ataque rechazado para {}: {}", attacker.getName(), canAttack.getErrorMessage());
            return PhaseResult.failure(canAttack.getErrorMessage());
        }

        Attack attack = resolveAttack(attacker, action);
        log.info("{} usa {} contra {}", attacker.getName(), attack.getName(), defender.getName());

        AttackContext context = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(state)
                .build();

        AttackContext result = attackPipeline.executeAttack(context);

        // Consume the attack's energy cost — discard the used energy cards
        PlayerGameState actingState = state.getPlayerState(currentPlayerId);
        List<EnergyCard> consumed = energyValidator.consumeEnergyCost(attacker, attack);
        consumed.forEach(actingState::addToDiscard);
        if (!consumed.isEmpty()) {
            log.info("{} consumió {} energía(s) al usar {}", attacker.getName(), consumed.size(), attack.getName());
        }

        eventStore.appendEvent(state.getGameId(), EventTypeEnum.ATTACK_RESOLVED,
                new AttackPayload(currentPlayerId, attacker.getName(),
                        attack.getName(), result.getDamage().intValue()));

        int damage = result.getDamage().intValue();
        if (damage > 0) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, currentPlayerId, MissionActionTypeEnum.DEAL_DAMAGE, damage));
            if (damage >= 120) {
                missionEventPublisher.publishEvent(new MissionActionEvent(this, currentPlayerId, MissionActionTypeEnum.DEAL_SINGLE_HIT_DAMAGE, damage));
            }
        }

        String attackMsg = damage > 0
                ? attacker.getName() + " used " + attack.getName() + " for " + damage + " damage"
                : attacker.getName() + " used " + attack.getName() + " (no damage)";
        return processPostAttack(state, result, attacker, defender,
                currentPlayerId, opponentId, attackMsg);
    }

    private PhaseResult processPostAttack(ActiveState state,
                                          AttackContext result,
                                          PokemonCard attacker,
                                          PokemonCard defender,
                                          UUID currentPlayerId,
                                          UUID opponentId,
                                          String attackMsg) {

        boolean defenderKO = knockoutProcessor.isKnockedOut(result.getDefender());
        boolean attackerKO = knockoutProcessor.isKnockedOut(result.getAttacker());

        java.util.List<String> extraLogs = new java.util.ArrayList<>();

        if (defenderKO) {
            KnockoutResult ko = knockoutProcessor.process(
                    state, result.getDefender(), opponentId, currentPlayerId, state.getGameId());
            log.info("KO! {} derrotado — premios: {}", defender.getName(), ko.getPrizeCardsGranted());
            extraLogs.add(defender.getName() + " was knocked out by " + attacker.getName() + "!");
            String prizeMsg = ko.getPrizeCardsGranted() == 2
                    ? "Drew 2 Prize Cards!"
                    : "Drew a Prize Card!";
            extraLogs.add(prizeMsg);
            if (ko.isGameEnded()) {
                publishWinMissions(state, currentPlayerId);
                return PhaseResult.successWithTransition(TurnPhaseTypeEnum.GAME_OVER, attackMsg + " — KO!", extraLogs);
            }
        }

        if (attackerKO) {
            KnockoutResult ko = knockoutProcessor.process(
                    state, result.getAttacker(), currentPlayerId, opponentId, state.getGameId());
            log.info("Recoil KO! {} derrotado — premios: {}", attacker.getName(), ko.getPrizeCardsGranted());
            extraLogs.add(attacker.getName() + " was knocked out by recoil damage!");
            String prizeMsg = ko.getPrizeCardsGranted() == 2
                    ? "Opponent drew 2 Prize Cards!"
                    : "Opponent drew a Prize Card!";
            extraLogs.add(prizeMsg);
            if (ko.isGameEnded()) {
                publishWinMissions(state, opponentId);
                return PhaseResult.successWithTransition(TurnPhaseTypeEnum.GAME_OVER, attackMsg + " (recoil KO)", extraLogs);
            }
        }

        return PhaseResult.successWithTransition(TurnPhaseTypeEnum.BETWEEN_TURNS, attackMsg, extraLogs);
    }

    private Attack resolveAttack(PokemonCard attacker, PlayerAction action) {
        if (action.hasAttackName()) {
            return attacker.getAttacks().stream()
                    .filter(a -> a.getName().equals(action.getAttackName()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ataque '" + action.getAttackName()
                            + "' no encontrado en " + attacker.getName()));
        }
        if (attacker.getAttacks().isEmpty()) {
            throw new IllegalStateException(attacker.getName() + " no tiene ataques");
        }
        return attacker.getAttacks().get(0);
    }

    private ActiveState requireActiveState(GameState state) {
        if (!(state instanceof ActiveState)) {
            throw new IllegalStateException(
                    "AttackPhase requiere ActiveState, recibió: " + state.getClass().getSimpleName());
        }
        return (ActiveState) state;
    }

    private void publishWinMissions(ActiveState state, UUID winnerId) {
        PlayerGameState winnerState = state.getPlayerState(winnerId);

        if (state.getTurnNumber() < 10) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, winnerId, MissionActionTypeEnum.WIN_FAST, 1));
        }

        PokemonCard activeNow = winnerState.getActivePokemon();
        if (activeNow != null && activeNow.getEffectiveHp() <= 20) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, winnerId, MissionActionTypeEnum.WIN_LOW_HP, 1));
        }

        long distinctTypes = winnerState.getDiscardPile().stream()
                .filter(c -> c instanceof PokemonCard)
                .map(c -> ((PokemonCard) c).getCardType())
                .distinct()
                .count();
        if (winnerState.getActivePokemon() != null) {
            distinctTypes = java.util.stream.Stream.concat(
                    winnerState.getAllPokemon().stream().map(PokemonCard::getCardType),
                    winnerState.getDiscardPile().stream()
                            .filter(c -> c instanceof PokemonCard)
                            .map(c -> ((PokemonCard) c).getCardType())
            ).filter(java.util.Objects::nonNull).distinct().count();
        }
        if (distinctTypes >= 2) {
            missionEventPublisher.publishEvent(new MissionActionEvent(this, winnerId, MissionActionTypeEnum.WIN_MULTI_TYPE_DECK, 1));
        }
    }

    private record SkipPayload(UUID playerId) {}
    private record AttackPayload(UUID playerId, String attackerName, String attackName, int damage) {}
}
