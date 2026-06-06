package ar.edu.utn.frc.tup.piii.dtos.response;

public record PlayerProgressResponseDto (
        int level,
        int experience,
        int experienceToNext,
        boolean soloModeUnlocked,
        boolean versusModeUnlocked,
        boolean tradeUnlocked
){}
