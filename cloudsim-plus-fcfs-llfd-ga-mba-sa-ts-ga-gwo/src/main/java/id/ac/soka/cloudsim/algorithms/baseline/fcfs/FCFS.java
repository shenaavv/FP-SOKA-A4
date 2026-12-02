package id.ac.soka.cloudsim.algorithms.baseline.fcfs;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.List;

public final class FCFS implements SchedulingAlgorithm {
    @Override
    public String name() {
        return "FCFS";
    }

    @Override
    public int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness) {
        int[] assignment = new int[tasks.size()];
        int roundRobinCursor = 0;
        for (int taskIndex = 0; taskIndex < tasks.size(); taskIndex++) {
            List<Integer> compatible = fitness.compatibleVmIndices(taskIndex);
            assignment[taskIndex] = compatible.get(roundRobinCursor % compatible.size());
            roundRobinCursor++;
        }
        return assignment;
    }
}
