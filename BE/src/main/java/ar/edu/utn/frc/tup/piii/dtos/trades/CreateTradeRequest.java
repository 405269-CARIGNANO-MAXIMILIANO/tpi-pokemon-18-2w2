package ar.edu.utn.frc.tup.piii.dtos.trades;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTradeRequest {

    /**
     * The UUID of the player who will receive the trade offer.
     */
    @NotNull
    private UUID receiverId;

    /**
     * The card ID the offerer is willing to give.
     */
    @NotBlank
    private String offeredCardId;

    /**
     * The card ID the offerer wants to receive.
     */
    @NotBlank
    private String requestedCardId;
}
