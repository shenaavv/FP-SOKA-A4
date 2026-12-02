package id.ac.soka.cloudsim.algorithms.hybrid.sats;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

public final class HybridSATabuSearch implements SchedulingAlgorithm {
    private static final int ITERATIONS = 600;
    private static final int TABU_TENURE = 25;
    private final Random random = new Random(903);

    @Override
    public String name() {
        return "SA-TS";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        int[] current = fitness.leastLoadedFirstFitDecreasing();
        int[] best = current.clone();
        double currentScore = fitness.score(current);
        double bestScore = currentScore;
        Set<String> tabu = new java.util.HashSet<>();
        Queue<String> tabuOrder = new ArrayDeque<>();
        double temperature = 0.08;

        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            int[] candidate = current.clone();
            Move move = changeOneTask(candidate, fitness);
            double candidateScore = fitness.score(candidate);
            boolean aspiration = candidateScore < bestScore;
            boolean isTabu = tabu.contains(move.taskIndex() + ":" + move.toVm());
            double delta = candidateScore - currentScore;
            boolean annealAccept = delta <= 0 || random.nextDouble() < Math.exp(-delta / Math.max(temperature, 1e-8));
            if ((!isTabu || aspiration) && annealAccept) {
                current = candidate;
                currentScore = candidateScore;
                String reverseMove = move.taskIndex() + ":" + move.fromVm();
                tabu.add(reverseMove);
                tabuOrder.add(reverseMove);
                if (tabuOrder.size() > TABU_TENURE) {
                    tabu.remove(tabuOrder.remove());
                }
                if (candidateScore < bestScore) {
                    best = candidate.clone();
                    bestScore = candidateScore;
                }
            }
            temperature *= 0.992;
        }
        return best;
    }

    private Move changeOneTask(int[] assignment, ScheduleFitness fitness) {
        int taskIndex = random.nextInt(assignment.length);
        List<Integer> options = fitness.compatibleVmIndices(taskIndex);
        if (options.size() > 1) {
            int previous = assignment[taskIndex];
            List<Integer> alternatives = options.stream().filter(vm -> vm != previous).toList();
            int next = alternatives.get(random.nextInt(alternatives.size()));
            assignment[taskIndex] = next;
            return new Move(taskIndex, previous, next);
        }
        return new Move(taskIndex, assignment[taskIndex], assignment[taskIndex]);
    }

    private record Move(int taskIndex, int fromVm, int toVm) { }
}
