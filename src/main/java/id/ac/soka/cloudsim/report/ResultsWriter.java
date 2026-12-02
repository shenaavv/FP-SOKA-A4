package id.ac.soka.cloudsim.report;

import id.ac.soka.cloudsim.logging.EventLog;
import id.ac.soka.cloudsim.simulation.SimulationMetrics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

public final class ResultsWriter {
    private static final String HEADER =
        "| Algoritma | Makespan (s) | Energi (kWh) | Rata-rata eksekusi (s) | Utilisasi (%) | Throughput (task/s) | Skor objektif |";
    private static final String SEPARATOR =
        "|---|---:|---:|---:|---:|---:|---:|";

    private ResultsWriter() { }

    public static void write(
        List<SimulationMetrics> results,
        Path outputDir,
        String datasetName,
        int taskCount,
        EventLog log
    ) throws IOException {
        Files.createDirectories(outputDir);
        String table = buildTable(results);
        Files.writeString(outputDir.resolve("comparison.md"), """
            # Hasil Perbandingan Penjadwalan Cloud

            Dataset: %s

            Objective: 0.5 x makespan relatif + 0.5 x energi relatif terhadap baseline FCFS.
            Energi adalah estimasi model daya linear host (175 W idle, 250 W maksimum).

            %s
            """.formatted(datasetName, table));
        StringBuilder csv = new StringBuilder(
            "algorithm,makespan_seconds,energy_kwh,average_execution_seconds,resource_utilization_percent,"
                + "throughput_tasks_per_second,wall_clock_millis,normalized_objective\n");
        for (SimulationMetrics result : results) {
            csv.append(String.format(Locale.ROOT, "%s,%.6f,%.9f,%.6f,%.4f,%.8f,%.3f,%.8f%n",
                result.algorithm(), result.makespanSeconds(), result.energyKwh(),
                result.averageExecutionSeconds(), result.resourceUtilizationPercent(),
                result.throughputTasksPerSecond(), result.wallClockMillis(), result.normalizedObjective()));
        }
        Files.writeString(outputDir.resolve("comparison.csv"), csv);
        Files.writeString(outputDir.resolve("metadata.json"), """
            {
              "dataset": "%s",
              "taskCount": %d,
              "algorithmCount": %d,
              "generatedAt": "%s"
            }
            """.formatted(escapeJson(datasetName), taskCount, results.size(), Instant.now()));
        log.info("RESULT_TABLE\n" + table.replace("\n", "\n  "));
        log.info("RESULT_FILES markdown=" + outputDir.resolve("comparison.md")
            + " csv=" + outputDir.resolve("comparison.csv")
            + " metadata=" + outputDir.resolve("metadata.json"));
    }

    private static String buildTable(List<SimulationMetrics> results) {
        StringBuilder table = new StringBuilder(HEADER).append('\n').append(SEPARATOR).append('\n');
        for (SimulationMetrics result : results) {
            table.append(String.format(Locale.ROOT,
                "| %s | %.3f | %.6f | %.3f | %.2f | %.6f | %.6f |%n",
                result.algorithm(), result.makespanSeconds(), result.energyKwh(),
                result.averageExecutionSeconds(), result.resourceUtilizationPercent(),
                result.throughputTasksPerSecond(), result.normalizedObjective()));
        }
        return table.toString();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }
}
