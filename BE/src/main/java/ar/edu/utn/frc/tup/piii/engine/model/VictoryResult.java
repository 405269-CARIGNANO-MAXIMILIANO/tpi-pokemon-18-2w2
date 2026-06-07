package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class VictoryResult {

    UUID winnerId;
    UUID loserId;
    VictoryReasonEnum reason;
    String detail;
}
