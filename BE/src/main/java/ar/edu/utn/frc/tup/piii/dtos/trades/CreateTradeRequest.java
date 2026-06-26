package ar.edu.utn.frc.tup.piii.dtos.trades;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTradeRequest {

    /**
     * The card ID the creator is willing to give (must be owned by the creator).
     */
    @NotBlank
    private String offeredCardId;

    /**
     * The card ID the creator wants to receive.
     */
    @NotBlank
    private String requestedCardId;
}
