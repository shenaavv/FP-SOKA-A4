package id.ac.soka.cloudsim;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.algorithms.baseline.fcfs.FCFS;
import id.ac.soka.cloudsim.algorithms.heuristic.llfd.LLFD;
import id.ac.soka.cloudsim.algorithms.hybrid.gagwo.HybridGAGWO;
import id.ac.soka.cloudsim.algorithms.hybrid.sats.HybridSATabuSearch;
import id.ac.soka.cloudsim.algorithms.metaheuristic.ga.GeneticAlgorithm;
import id.ac.soka.cloudsim.algorithms.metaheuristic.mba.ModifiedBatAlgorithm;
import id.ac.soka.cloudsim.config.Infrastructure;
import id.ac.soka.cloudsim.data.GoogleClusterTraceLoader;
import id.ac.soka.cloudsim.data.SyntheticWorkload;
import id.ac.soka.cloudsim.logging.EventLog;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.report.ResultsWriter;
import id.ac.soka.cloudsim.simulation.CloudSimRunner;
import id.ac.soka.cloudsim.simulation.SimulationMetrics;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Main {
    private Main() { }

    public static void main(String[] args) throws Exception {
        ch.qos.logback.classic.Logger cloudSimLogger =
            (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(
                org.slf4j.Logger.ROOT_LOGGER_NAME);
        cloudSimLogger.setLevel(ch.qos.logback.classic.Level.ERROR);

        Path datasetPath = Path.of("data/google-cluster-traces.csv");
        int taskCount = Infrastructure.TASK_COUNT;
        for (int i = 0; i < args.length; i++) {
            if ("--dataset".equals(args[i]) && i + 1 < args.length) {
                datasetPath = Path.of(args[++i]);
            } else if ("--tasks".equals(args[i]) && i + 1 < args.length) {
                taskCount = Integer.parseInt(args[++i]);
            } else {
                throw new IllegalArgumentException("Usage: --dataset <csv-path> --tasks <count>");
            }
        }
        if (taskCount <= 0) {
            throw new IllegalArgumentException("Task count must be greater than zero");
        }

        try (EventLog log = new EventLog(Path.of("output", "simulation.log"))) {
            List<Task> tasks;
            String datasetName;
            if (Files.exists(datasetPath)) {
                tasks = GoogleClusterTraceLoader.load(datasetPath, taskCount);
                datasetName = "Google Cluster Workload Trace CSV: " + datasetPath;
                log.info("DATASET_LOADED source=" + datasetPath + " tasks=" + tasks.size());
            } else {
                tasks = SyntheticWorkload.create(taskCount);
                datasetName = "DEMO-SYNTHETIC (Google trace file not found: " + datasetPath + ")";
                log.warning("DATASET_NOT_FOUND path=" + datasetPath
                    + "; using deterministic synthetic demo data (not Google trace data)");
            }

            ScheduleFitness fitness = new ScheduleFitness(tasks, Infrastructure.vms(), Infrastructure.hosts());
            List<SchedulingAlgorithm> algorithms = List.of(
                new FCFS(),
                new LLFD(),
                new GeneticAlgorithm(),
                new ModifiedBatAlgorithm(),
                new HybridSATabuSearch(),
                new HybridGAGWO()
            );
            log.info("BENCHMARK_STARTED dataset=\"" + datasetName + "\" tasks=" + tasks.size()
                + " datacenters=1 hosts=" + Infrastructure.hosts().size()
                + " vms=" + Infrastructure.vms().size());

            CloudSimRunner runner = new CloudSimRunner(log);
            List<SimulationMetrics> results = new ArrayList<>();
            for (SchedulingAlgorithm algorithm : algorithms) {
                results.add(runner.run(
                    algorithm, tasks, Infrastructure.hosts(), Infrastructure.vms(), fitness));
            }
            SimulationMetrics baseline = results.stream()
                .filter(result -> result.algorithm().equals("FCFS"))
                .findFirst()
                .orElseThrow();
            results = results.stream()
                .map(result -> result.withNormalizedObjective(
                    Infrastructure.MAKESPAN_WEIGHT * result.makespanSeconds() / baseline.makespanSeconds()
                        + Infrastructure.ENERGY_WEIGHT * result.energyKwh() / baseline.energyKwh()))
                .toList();
            ResultsWriter.write(results, Path.of("output"), datasetName, tasks.size(), log);
            log.info("BENCHMARK_COMPLETED algorithms=" + results.size());
        }
    }
}
