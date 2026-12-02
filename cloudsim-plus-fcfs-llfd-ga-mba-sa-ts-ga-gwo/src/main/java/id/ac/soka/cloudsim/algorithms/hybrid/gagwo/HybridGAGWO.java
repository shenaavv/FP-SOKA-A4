package id.ac.soka.cloudsim.algorithms.hybrid.gagwo;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class HybridGAGWO implements SchedulingAlgorithm {
    private static final int POPULATION_SIZE = 20;
    private static final int ITERATIONS = 32;
    private final Random random = new Random(817);

    @Override
    public String name() {
        return "GA-GWO";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        List<int[]> population = new ArrayList<>();
        population.add(fitness.leastLoadedFirstFitDecreasing());
        while (population.size() < POPULATION_SIZE) {
            population.add(fitness.randomAssignment(random));
        }
        int[] globalBest = population.get(0).clone();
        double globalBestScore = fitness.score(globalBest);
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            population.sort(Comparator.comparingDouble(fitness::score));
            int[] alpha = population.get(0);
            int[] beta = population.get(1);
            int[] delta = population.get(2);
            if (fitness.score(alpha) < globalBestScore) {
                globalBest = alpha.clone();
                globalBestScore = fitness.score(alpha);
            }
            List<int[]> next = new ArrayList<>();
            next.add(alpha.clone());
            double a = 2.0 * (1.0 - (double) iteration / ITERATIONS);
            while (next.size() < POPULATION_SIZE) {
                int[] parent = population.get(random.nextInt(POPULATION_SIZE / 2));
                int[] child = new int[tasks.size()];
                for (int gene = 0; gene < child.length; gene++) {
                    int[][] leaders = {alpha, beta, delta};
                    int leader = random.nextInt(leaders.length);
                    double attraction = Math.abs(2.0 * a * random.nextDouble() - a);
                    child[gene] = attraction < 1.0 ? leaders[leader][gene] : parent[gene];
                    if (random.nextDouble() < 0.01) {
                        List<Integer> options = fitness.compatibleVmIndices(gene);
                        child[gene] = options.get(random.nextInt(options.size()));
                    }
                }
                next.add(child);
            }
            population = next;
        }
        int[] best = population.stream().min(Comparator.comparingDouble(fitness::score)).orElseThrow();
        return fitness.score(best) < globalBestScore ? best.clone() : globalBest;
    }
}
