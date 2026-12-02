package id.ac.soka.cloudsim.algorithms;

import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.List;

public interface SchedulingAlgorithm {
    String name();

    int[] schedule(List<Task> tasks, List<VmSpec> vms, ScheduleFitness fitness);

}
