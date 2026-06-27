package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

public record PlayerSummaryDto(
        UUID id,
        String username
) {}
