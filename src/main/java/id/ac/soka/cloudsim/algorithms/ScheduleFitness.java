package id.ac.soka.cloudsim.algorithms;

import id.ac.soka.cloudsim.config.Infrastructure;
import id.ac.soka.cloudsim.model.HostSpec;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public final class ScheduleFitness {
    private final List<Task> tasks;
    private final List<VmSpec> vms;
    private final List<HostSpec> hosts;
    private final List<Integer>[] compatible;
    private final double referenceMakespan;
    private final double referenceEnergy;

    @SuppressWarnings("unchecked")
    public ScheduleFitness(List<Task> tasks, List<VmSpec> vms, List<HostSpec> hosts) {
        this.tasks = tasks;
        this.vms = vms;
        this.hosts = hosts;
        compatible = new List[tasks.size()];
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            compatible[i] = new ArrayList<>();
            for (int vmIndex = 0; vmIndex < vms.size(); vmIndex++) {
                VmSpec vm = vms.get(vmIndex);
                if (task.pes() <= vm.pes() && task.ramMb() <= vm.ramMb()) {
                    compatible[i].add(vmIndex);
                }
            }
            if (compatible[i].isEmpty()) {
                throw new IllegalArgumentException("Task " + task.id() + " exceeds every VM's CPU/RAM capacity");
            }
        }
        int[] baseline = new int[tasks.size()];
        int cursor = 0;
        for (int taskIndex = 0; taskIndex < tasks.size(); taskIndex++) {
            List<Integer> options = compatible[taskIndex];
            int chosen = options.get(0);
            for (int option : options) {
                if (option >= cursor) {
                    chosen = option;
                    break;
                }
            }
            baseline[taskIndex] = chosen;
            cursor = (chosen + 1) % vms.size();
        }
        double[] baselineMetrics = rawMetrics(baseline);
        referenceMakespan = Math.max(1.0, baselineMetrics[0]);
        referenceEnergy = Math.max(1e-9, baselineMetrics[1]);
    }

    public List<Integer> compatibleVmIndices(int taskIndex) {
        return compatible[taskIndex];
    }

    public double score(int[] assignment) {
        if (assignment.length != tasks.size()) {
            return Double.POSITIVE_INFINITY;
        }
        for (int i = 0; i < assignment.length; i++) {
            if (!compatible[i].contains(assignment[i])) {
                return Double.POSITIVE_INFINITY;
            }
        }
        double[] metrics = rawMetrics(assignment);
        return Infrastructure.MAKESPAN_WEIGHT * metrics[0] / referenceMakespan
            + Infrastructure.ENERGY_WEIGHT * metrics[1] / referenceEnergy;
    }

    public int[] randomAssignment(Random random) {
        int[] assignment = new int[tasks.size()];
        for (int i = 0; i < assignment.length; i++) {
            List<Integer> options = compatible[i];
            assignment[i] = options.get(random.nextInt(options.size()));
        }
        return assignment;
    }

    public int[] leastLoadedFirstFitDecreasing() {
        int[] assignment = new int[tasks.size()];
        Arrays.fill(assignment, -1);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            order.add(i);
        }
        order.sort((left, right) -> Long.compare(
            tasks.get(right).lengthMi() * tasks.get(right).pes(),
            tasks.get(left).lengthMi() * tasks.get(left).pes()
        ));
        for (int taskIndex : order) {
            int bestVm = -1;
            double bestProjectedFinish = Double.POSITIVE_INFINITY;
            for (int vmIndex : compatible[taskIndex]) {
                double projectedFinish = estimateVmMakespan(assignment, vmIndex, taskIndex);
                if (projectedFinish < bestProjectedFinish) {
                    bestProjectedFinish = projectedFinish;
                    bestVm = vmIndex;
                }
            }
            assignment[taskIndex] = bestVm;
        }
        return assignment;
    }

    private double[] rawMetrics(int[] assignment) {
        double[] vmMakespan = new double[vms.size()];
        double[] hostWork = new double[hosts.size()];
        for (int i = 0; i < assignment.length; i++) {
            int vmIndex = assignment[i];
            Task task = tasks.get(i);
            double work = (double) task.lengthMi() * task.pes();
            hostWork[vms.get(vmIndex).hostId()] += work;
        }
        double makespan = 0;
        for (int vmIndex = 0; vmIndex < vms.size(); vmIndex++) {
            vmMakespan[vmIndex] = estimateVmMakespan(assignment, vmIndex, -1);
            makespan = Math.max(makespan, vmMakespan[vmIndex]);
        }
        makespan = Math.max(makespan, 1e-9);
        double energyKwh = 0;
        for (HostSpec host : hosts) {
            double hostCapacity = (double) host.pes() * host.mipsPerPe();
            double utilization = Math.min(1.0, hostWork[host.id()] / (hostCapacity * makespan));
            double watts = Infrastructure.HOST_IDLE_POWER_WATTS
                + (Infrastructure.HOST_MAX_POWER_WATTS - Infrastructure.HOST_IDLE_POWER_WATTS) * utilization;
            energyKwh += watts * makespan / 3_600_000.0;
        }
        return new double[]{makespan, energyKwh};
    }

    private double estimateVmMakespan(int[] assignment, int vmIndex, int additionalTaskIndex) {
        VmSpec vm = vms.get(vmIndex);
        PriorityQueue<RunningTask> running = new PriorityQueue<>((left, right) ->
            Double.compare(left.finishSeconds(), right.finishSeconds()));
        double now = 0;
        double usedRamMb = 0;
        int usedPes = 0;
        double finish = 0;

        for (int taskIndex = 0; taskIndex <= tasks.size(); taskIndex++) {
            boolean includeTask = taskIndex < tasks.size() && assignment[taskIndex] == vmIndex;
            if (taskIndex == additionalTaskIndex) {
                includeTask = true;
            }
            if (!includeTask) {
                continue;
            }
            Task task = tasks.get(taskIndex);
            while (true) {
                while (!running.isEmpty() && running.peek().finishSeconds() <= now) {
                    RunningTask completed = running.remove();
                    usedPes -= completed.pes();
                    usedRamMb -= completed.ramMb();
                }
                if (usedPes + task.pes() <= vm.pes() && usedRamMb + task.ramMb() <= vm.ramMb()) {
                    double taskFinish = now + (double) task.lengthMi() / vm.mips();
                    running.add(new RunningTask(taskFinish, task.pes(), task.ramMb()));
                    usedPes += task.pes();
                    usedRamMb += task.ramMb();
                    finish = Math.max(finish, taskFinish);
                    break;
                }
                if (running.isEmpty()) {
                    return Double.POSITIVE_INFINITY;
                }
                now = running.peek().finishSeconds();
            }
        }
        return finish;
    }

    private record RunningTask(double finishSeconds, int pes, int ramMb) { }
}
