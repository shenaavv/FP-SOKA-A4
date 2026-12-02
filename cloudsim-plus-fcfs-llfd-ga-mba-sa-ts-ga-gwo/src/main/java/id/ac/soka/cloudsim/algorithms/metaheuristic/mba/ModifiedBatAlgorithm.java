package id.ac.soka.cloudsim.algorithms.metaheuristic.mba;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class ModifiedBatAlgorithm implements SchedulingAlgorithm {
    private static final int BAT_COUNT = 14;
    private static final int ITERATIONS = 350;
    private final Random random = new Random(2025);

    @Override
    public String name() {
        return "MBA";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        List<int[]> bats = new ArrayList<>();
        bats.add(fitness.leastLoadedFirstFitDecreasing());
        while (bats.size() < BAT_COUNT) {
            bats.add(fitness.randomAssignment(random));
        }
        int[] best = bats.stream().min(Comparator.comparingDouble(fitness::score)).orElseThrow().clone();
        double bestScore = fitness.score(best);
        double loudness = 0.8;
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            for (int batIndex = 0; batIndex < bats.size(); batIndex++) {
                int[] candidate = bats.get(batIndex).clone();
                double frequency = random.nextDouble() * 2.0;
                int moves = Math.max(1, (int) Math.ceil(frequency * Math.sqrt(tasks.size()) / 5));
                boolean localPulse = random.nextDouble() < 0.35;
                for (int move = 0; move < moves; move++) {
                    int gene = localPulse ? random.nextInt(candidate.length) : random.nextInt(candidate.length);
                    if (localPulse && random.nextBoolean()) {
                        candidate[gene] = best[gene];
                    } else {
                        List<Integer> options = fitness.compatibleVmIndices(gene);
                        candidate[gene] = options.get(random.nextInt(options.size()));
                    }
                }
                double candidateScore = fitness.score(candidate);
                if (candidateScore < fitness.score(bats.get(batIndex)) || random.nextDouble() < loudness) {
                    bats.set(batIndex, candidate);
                    if (candidateScore < bestScore) {
                        best = candidate.clone();
                        bestScore = candidateScore;
                    }
                }
            }
            loudness *= 0.995;
        }
        return best;
    }
}
