package ar.edu.utn.frc.tup.piii.dtos.response;

/**
 * A card from the player's collection, including how many copies they own.
 */
public record PlayerCollectionCardDto(CardResponseDto card, int quantity) {}
