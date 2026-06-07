package ar.edu.utn.frc.tup.piii.engine.model;

public record DistributionStats(
    int total,
    int heads,
    int tails,
    double headsPct,
    double tailsPct,
    double biasScore
) {}
