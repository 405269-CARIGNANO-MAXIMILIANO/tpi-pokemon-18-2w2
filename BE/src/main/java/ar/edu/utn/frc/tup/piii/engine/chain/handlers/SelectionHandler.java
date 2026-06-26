package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipelineException;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Step 3 — Resolves the attack target.
 * Default target is the opponent's Active Pokemon. If a defender was already set
 * (e.g. bench-targeting attack), validates it is still in play.
 */
@Component
public class SelectionHandler extends AttackHandler {

    @Override
    public AttackContext handle(AttackContext ctx) {
        if (ctx.getDefender() != null) {
            validateDefenderIsInPlay(ctx);
            return next != null ? next.handle(ctx) : ctx;
        }

        PokemonCard defaultTarget = ctx.getGameState()
            .getOpponentActivePokemon(ctx.getAttacker())
            .orElseThrow(() -> new AttackPipelineException(
                "El oponente no tiene Pokémon Activo.", ctx));

        AttackContext withTarget = ctx.toBuilder().defender(defaultTarget).build();
        return next != null ? next.handle(withTarget) : withTarget;
    }

    private void validateDefenderIsInPlay(AttackContext ctx) {
        // Pokémon ids are card ids (e.g. "xy1-10"), not UUIDs. When the id is not a UUID we
        // trust the defender, which was taken from the live game state by the attack phase.
        UUID defenderUuid = tryParseUuid(ctx.getDefender().getId());
        if (defenderUuid == null) {
            return;
        }
        ctx.getGameState()
            .findPokemonById(defenderUuid)
            .orElseThrow(() -> new AttackPipelineException(
                "El objetivo " + ctx.getDefender().getName() + " no está en juego.", ctx));
    }

    private UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }
}
