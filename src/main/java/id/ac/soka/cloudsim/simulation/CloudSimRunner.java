package id.ac.soka.cloudsim.simulation;

import id.ac.soka.cloudsim.algorithms.ScheduleFitness;
import id.ac.soka.cloudsim.algorithms.SchedulingAlgorithm;
import id.ac.soka.cloudsim.config.Infrastructure;
import id.ac.soka.cloudsim.logging.EventLog;
import id.ac.soka.cloudsim.model.HostSpec;
import id.ac.soka.cloudsim.model.Task;
import id.ac.soka.cloudsim.model.VmSpec;
import org.cloudsimplus.allocationpolicies.VmAllocationPolicySimple;
import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.power.models.PowerModelHostSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.schedulers.cloudlet.CloudletSchedulerSpaceShared;
import org.cloudsimplus.utilizationmodels.UtilizationModelFull;
import org.cloudsimplus.utilizationmodels.UtilizationModel;
import org.cloudsimplus.utilizationmodels.UtilizationModelDynamic;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CloudSimRunner {
    private final EventLog log;

    public CloudSimRunner(EventLog log) {
        this.log = log;
    }

    public SimulationMetrics run(
        SchedulingAlgorithm algorithm,
        List<Task> tasks,
        List<HostSpec> hostSpecs,
        List<VmSpec> vmSpecs,
        ScheduleFitness fitness
    ) {
        long wallStart = System.nanoTime();
        log.info("ALGORITHM_STARTED name=" + algorithm.name() + " taskCount=" + tasks.size());
        int[] assignment = algorithm.schedule(tasks, vmSpecs, fitness);
        if (assignment.length != tasks.size()) {
            throw new IllegalStateException(algorithm.name() + " returned an invalid assignment length");
        }

        CloudSimPlus simulation = new CloudSimPlus();
        List<HostSimple> hosts = createHosts(hostSpecs);
        Map<Integer, HostSimple> hostsById = hosts.stream().collect(Collectors.toMap(host -> (int) host.getId(), Function.identity()));
        Map<Integer, VmSpec> specsByVmId = vmSpecs.stream().collect(Collectors.toMap(VmSpec::id, Function.identity()));
        VmAllocationPolicySimple allocationPolicy = new VmAllocationPolicySimple((policy, vm) -> {
            VmSpec spec = specsByVmId.get((int) vm.getId());
            return Optional.ofNullable(spec).map(vmSpec -> hostsById.get(vmSpec.hostId()));
        });
        DatacenterSimple datacenter = new DatacenterSimple(simulation, hosts, allocationPolicy);
        DatacenterBrokerSimple broker = new DatacenterBrokerSimple(simulation);
        broker.setVmDestructionDelay(30);
        List<Vm> vms = createVms(vmSpecs);
        List<Cloudlet> cloudlets = createCloudlets(tasks, vms, vmSpecs, assignment);

        log.info("DATACENTER_CREATED count=1 hosts=" + hosts.size());
        for (VmSpec spec : vmSpecs) {
            log.info("VM_REQUESTED id=" + spec.id() + " host=" + spec.hostId()
                + " pes=" + spec.pes() + " ramMb=" + spec.ramMb() + " mips=" + spec.mips());
        }
        log.info("CLOUDLETS_SUBMITTED count=" + cloudlets.size() + " scheduler=SpaceShared");
        broker.submitVmList(vms);
        broker.submitCloudletList(cloudlets);
        simulation.start();

        List<Vm> createdVms = broker.getVmCreatedList();
        for (Vm vm : createdVms) {
            log.info("VM_CREATED id=" + vm.getId() + " host=" + vm.getHost().getId()
                + " status=SUCCESS");
        }
        if (createdVms.size() != vmSpecs.size()) {
            throw new IllegalStateException("Only " + createdVms.size() + " of " + vmSpecs.size()
                + " VMs were created for " + algorithm.name());
        }

        List<Cloudlet> finished = broker.getCloudletFinishedList();
        if (finished.size() != tasks.size()) {
            throw new IllegalStateException("Only " + finished.size() + " of " + tasks.size()
                + " cloudlets finished for " + algorithm.name());
        }
        SimulationMetrics metrics = measure(algorithm.name(), finished, tasks, vmSpecs, hostSpecs,
            System.nanoTime() - wallStart, 0);
        log.info("CLOUDLETS_FINISHED count=" + finished.size() + " algorithm=" + algorithm.name());
        log.info("ALGORITHM_COMPLETED name=" + algorithm.name()
            + " makespanSeconds=" + "%.3f".formatted(metrics.makespanSeconds())
            + " energyKwh=" + "%.6f".formatted(metrics.energyKwh()));
        return metrics;
    }

    private List<HostSimple> createHosts(List<HostSpec> specs) {
        List<HostSimple> hosts = new ArrayList<>();
        for (HostSpec spec : specs) {
            List<Pe> pes = new ArrayList<>();
            for (int peId = 0; peId < spec.pes(); peId++) {
                pes.add(new PeSimple(peId, spec.mipsPerPe(), new org.cloudsimplus.provisioners.PeProvisionerSimple()));
            }
            HostSimple host = new HostSimple(spec.ramMb(), spec.bandwidthMbps(), spec.storageMb(), pes);
            host.setId(spec.id());
            host.setPowerModel(new PowerModelHostSimple(
                Infrastructure.HOST_MAX_POWER_WATTS,
                Infrastructure.HOST_IDLE_POWER_WATTS
            ));
            hosts.add(host);
        }
        return hosts;
    }

    private List<Vm> createVms(List<VmSpec> specs) {
        List<Vm> vms = new ArrayList<>();
        for (VmSpec spec : specs) {
            VmSimple vm = new VmSimple(spec.mips(), spec.pes());
            vm.setId(spec.id());
            vm.setRam(spec.ramMb()).setBw(spec.bandwidthMbps()).setSize(spec.storageMb());
            vm.setCloudletScheduler(new CloudletSchedulerSpaceShared());
            vms.add(vm);
        }
        return vms;
    }

    private List<Cloudlet> createCloudlets(List<Task> tasks, List<Vm> vms, List<VmSpec> vmSpecs, int[] assignment) {
        List<Cloudlet> cloudlets = new ArrayList<>(tasks.size());
        for (int index = 0; index < tasks.size(); index++) {
            Task task = tasks.get(index);
            VmSpec vmSpec = vmSpecs.get(assignment[index]);
            CloudletSimple cloudlet = new CloudletSimple(task.lengthMi(), task.pes());
            cloudlet.setId(task.id());
            cloudlet.setUtilizationModelCpu(new UtilizationModelFull());
            double ramUtilization = (double) task.ramMb() / vmSpec.ramMb();
            UtilizationModelDynamic ramModel = new UtilizationModelDynamic(ramUtilization);
            ramModel.setUtilizationUpdateFunction(model -> ramUtilization);
            cloudlet.setUtilizationModelRam(ramModel);
            cloudlet.setUtilizationModelBw(UtilizationModel.NULL);
            cloudlet.setVm(vms.get(assignment[index]));
            cloudlets.add(cloudlet);
        }
        return cloudlets;
    }

    private SimulationMetrics measure(
        String algorithm,
        List<Cloudlet> finished,
        List<Task> tasks,
        List<VmSpec> vmSpecs,
        List<HostSpec> hostSpecs,
        long elapsedNanos,
        double normalizedObjective
    ) {
        Map<Integer, VmSpec> vmById = vmSpecs.stream().collect(Collectors.toMap(VmSpec::id, Function.identity()));
        Map<Integer, HostSpec> hostById = hostSpecs.stream().collect(Collectors.toMap(HostSpec::id, Function.identity()));
        Map<Integer, Double> hostWork = new HashMap<>();
        double makespan = 0;
        double executionTimeSum = 0;
        double totalWorkMi = 0;
        for (Cloudlet cloudlet : finished) {
            double executionSeconds = Math.max(0, cloudlet.getFinishTime() - cloudlet.getStartTime());
            makespan = Math.max(makespan, cloudlet.getFinishTime());
            executionTimeSum += executionSeconds;
            VmSpec vm = vmById.get((int) cloudlet.getVm().getId());
            Task task = tasks.get((int) cloudlet.getId());
            double taskWorkMi = (double) task.lengthMi() * task.pes();
            totalWorkMi += taskWorkMi;
            hostWork.merge(vm.hostId(), taskWorkMi, Double::sum);
        }
        makespan = Math.max(makespan, 1e-9);
        double totalHostMips = 0;
        for (HostSpec host : hostSpecs) {
            totalHostMips += (double) host.pes() * host.mipsPerPe();
        }
        double utilizationPercent = 100.0 * totalWorkMi / Math.max(totalHostMips * makespan, 1e-9);
        double energyKwh = 0;
        for (HostSpec host : hostSpecs) {
            double utilization = hostWork.getOrDefault(host.id(), 0.0)
                / (host.pes() * host.mipsPerPe() * makespan);
            utilization = Math.max(0, Math.min(1, utilization));
            double watts = Infrastructure.HOST_IDLE_POWER_WATTS
                + (Infrastructure.HOST_MAX_POWER_WATTS - Infrastructure.HOST_IDLE_POWER_WATTS) * utilization;
            energyKwh += watts * makespan / 3_600_000.0;
        }
        return new SimulationMetrics(
            algorithm,
            makespan,
            energyKwh,
            executionTimeSum / finished.size(),
            utilizationPercent,
            finished.size() / makespan,
            elapsedNanos / 1_000_000.0,
            normalizedObjective
        );
    }
}
