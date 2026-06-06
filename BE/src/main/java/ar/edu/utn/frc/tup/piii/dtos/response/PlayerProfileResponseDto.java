package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record PlayerProfileResponseDto(
        UUID id,
        String username,
        LocalDateTime createdAt,
        int level,
        int experience
) {}
