package ar.edu.utn.frc.tup.piii.dtos.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SetData(
        String id,
        String name,
        String series,
        int printedTotal,
        int total,
        String releaseDate
) {}
