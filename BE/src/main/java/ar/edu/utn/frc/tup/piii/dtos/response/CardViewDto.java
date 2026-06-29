package ar.edu.utn.frc.tup.piii.dtos.response;

/**
 * Minimal public view of a card (no hidden game-engine internals).
 */
public record CardViewDto(
        String id,
        String name,
        String superType,
        String cardType,
        String imageUrl,
        String subtype,
        String evolvesFrom
) {
}
