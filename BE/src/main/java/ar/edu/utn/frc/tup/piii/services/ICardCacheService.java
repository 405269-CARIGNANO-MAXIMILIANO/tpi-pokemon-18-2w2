package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;

import java.util.List;

public interface ICardCacheService {
    List<CardResponseDto> searchCards(String name);
}
