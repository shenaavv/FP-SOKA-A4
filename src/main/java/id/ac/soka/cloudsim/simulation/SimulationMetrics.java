package id.ac.soka.cloudsim.simulation;

public record SimulationMetrics(
    String algorithm,
    double makespanSeconds,
    double energyKwh,
    double averageExecutionSeconds,
    double resourceUtilizationPercent,
    double throughputTasksPerSecond,
    double wallClockMillis,
    double normalizedObjective
) {
    public SimulationMetrics withNormalizedObjective(double score) {
        return new SimulationMetrics(algorithm, makespanSeconds, energyKwh, averageExecutionSeconds,
            resourceUtilizationPercent, throughputTasksPerSecond, wallClockMillis, score);
    }
}
