package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Board preparation phase: each player places their Active Pokemon and up to 5 Bench Pokemon.
 * Mulligan logic runs automatically on entry if a player has no Basic Pokemon.
 * A coin toss determines who takes the first turn. Transitions to DrawPhase once
 * both players confirm their Active Pokemon selection.
 */
public class SetupPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(SetupPhase.class);

    private final MulliganChecker mulliganChecker;
    private final CoinTossService coinTossService;
    private final FieldSetupService fieldSetupService;

    public SetupPhase(MulliganChecker mulliganChecker,
                      CoinTossService coinTossService,
                      FieldSetupService fieldSetupService) {
        this.mulliganChecker = mulliganChecker;
        this.coinTossService = coinTossService;
        this.fieldSetupService = fieldSetupService;
    }

    /**
     * Initiates setup and verifies each player's initial hand.
     * Mulligan execution is deferred until GameState exposes player hands.
     */
    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        log.info("Configuración inicial iniciada — verificando Basic Pokémon en manos de jugadores");
        processMulligans(state);
    }

    /**
     * Finalizes the board after both players confirm their selections:
     * places prize cards and performs the coin toss to determine first player.
     */
    @Override
    public void onExit(GameState state) {
        super.onExit(state);
        fieldSetupService.configureInitialField(state);
        CoinResultEnum flip = coinTossService.tossCoin();
        log.info("Coin toss resultado: {} — empieza {}",
                flip, flip == CoinResultEnum.HEADS ? "jugador 1" : "jugador 2");
        // TODO: register first player in GameState once setFirstPlayer(UUID) is available
    }

    /**
     * Handles Pokemon placement actions. Attack actions are structurally excluded by
     * getValidActions(). Setup transitions to DRAW automatically when fieldSetupService
     * determines both players are ready.
     */
    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        validateAction(state, action);

        ActionTypeEnum type = action.getActionType();

        if (type == ActionTypeEnum.CHOOSE_ACTIVE_POKEMON) {
            return handleChooseActivePokemon(state);
        }
        if (type == ActionTypeEnum.CHOOSE_BENCH_POKEMON) {
            return handleChooseBenchPokemon(state);
        }

        return PhaseResult.failure("Acción no válida en fase SETUP: " + type);
    }

    private PhaseResult handleChooseActivePokemon(GameState state) {
        // TODO: validate chosen Pokemon is BASIC and assign as active in GameState
        // once PlayerAction carries a pokemonId payload
        log.info("Jugador confirmó Pokémon Activo");
        if (fieldSetupService.isSetupComplete(state)) {
            return PhaseResult.successWithTransition(TurnPhaseTypeEnum.DRAW);
        }
        return PhaseResult.success();
    }

    private PhaseResult handleChooseBenchPokemon(GameState state) {
        // TODO: validate chosen Pokemon is BASIC and add to bench in GameState
        // once PlayerAction carries a pokemonId payload
        log.info("Jugador agregó Pokémon a la Banca");
        if (fieldSetupService.isSetupComplete(state)) {
            return PhaseResult.successWithTransition(TurnPhaseTypeEnum.DRAW);
        }
        return PhaseResult.success();
    }

    private void processMulligans(GameState state) {
        // TODO: iterate over player hands once GameState exposes getPlayerHand(UUID playerId)
        // and call mulliganChecker.isMulliganRequired(hand) per player; shuffle + redraw
        // delegated to GameEngineService, audit via mulliganChecker.auditMulligan(...)
        log.debug("Verificación de mulligans pendiente — límite configurado: {}",
                mulliganChecker.calculateMulliganCount());
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(ActionTypeEnum.CHOOSE_ACTIVE_POKEMON, ActionTypeEnum.CHOOSE_BENCH_POKEMON);
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.SETUP;
    }
}
