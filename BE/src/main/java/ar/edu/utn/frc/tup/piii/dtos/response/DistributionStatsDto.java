package ar.edu.utn.frc.tup.piii.engine.coin;

import lombok.AllArgsConstructor;
import lombok.Data;

/*
 * {@code biasScore} 
 */
@Data
@AllArgsConstructor
public class DistributionStatsDto {

    private int totalTosses;
    private int headsCount;
    private int tailsCount;
    private double headsPercentage;
    private double tailsPercentage;
    private double biasScore;
}
