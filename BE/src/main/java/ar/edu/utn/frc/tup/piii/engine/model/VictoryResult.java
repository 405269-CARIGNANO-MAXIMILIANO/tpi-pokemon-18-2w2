package ar.edu.utn.frc.tup.piii.engine.model;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class VictoryResult {

    UUID winnerId;
    UUID loserId;
    VictoryReason reason;
    String detail;
}
