package id.ac.soka.cloudsim.algorithms.heuristic.llfd;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.List;

public final class LLFD implements SchedulingAlgorithm {
    @Override
    public String name() {
        return "LLFD";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        return fitness.leastLoadedFirstFitDecreasing();
    }
}
