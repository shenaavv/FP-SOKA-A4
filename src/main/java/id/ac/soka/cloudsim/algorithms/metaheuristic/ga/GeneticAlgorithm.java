package id.ac.soka.cloudsim.algorithms.metaheuristic.ga;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class GeneticAlgorithm implements SchedulingAlgorithm {
    private static final int POPULATION_SIZE = 18;
    private static final int GENERATIONS = 30;
    private final Random random = new Random(42);

    @Override
    public String name() {
        return "GA";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        List<int[]> population = new ArrayList<>();
        population.add(fitness.leastLoadedFirstFitDecreasing());
        while (population.size() < POPULATION_SIZE) {
            population.add(fitness.randomAssignment(random));
        }
        for (int generation = 0; generation < GENERATIONS; generation++) {
            population.sort(Comparator.comparingDouble(fitness::score));
            List<int[]> next = new ArrayList<>();
            next.add(population.get(0));
            next.add(population.get(1));
            while (next.size() < POPULATION_SIZE) {
                int[] first = tournament(population, fitness);
                int[] second = tournament(population, fitness);
                int[] child = new int[tasks.size()];
                for (int gene = 0; gene < child.length; gene++) {
                    child[gene] = random.nextBoolean() ? first[gene] : second[gene];
                    if (random.nextDouble() < 0.01) {
                        List<Integer> options = fitness.compatibleVmIndices(gene);
                        child[gene] = options.get(random.nextInt(options.size()));
                    }
                }
                next.add(child);
            }
            population = next;
        }
        return population.stream().min(Comparator.comparingDouble(fitness::score)).orElseThrow().clone();
    }

    private int[] tournament(List<int[]> population, ScheduleFitness fitness) {
        int[] best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 3; i++) {
            int[] candidate = population.get(random.nextInt(population.size()));
            double score = fitness.score(candidate);
            if (score < bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }
}
