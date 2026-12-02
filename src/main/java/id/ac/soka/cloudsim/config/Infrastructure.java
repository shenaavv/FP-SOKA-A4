package id.ac.soka.cloudsim.config;

import id.ac.soka.cloudsim.model.HostSpec;
import id.ac.soka.cloudsim.model.VmSpec;

import java.util.List;

public final class Infrastructure {
    public static final int TASK_COUNT = 1_000;
    public static final double MAKESPAN_WEIGHT = 0.5;
    public static final double ENERGY_WEIGHT = 0.5;
    public static final double HOST_IDLE_POWER_WATTS = 175.0;
    public static final double HOST_MAX_POWER_WATTS = 250.0;

    private static final List<HostSpec> HOSTS = List.of(
        new HostSpec(0, 8, 16_384, 1_000_000, 10_000, 1_000),
        new HostSpec(1, 8, 16_384, 1_000_000, 10_000, 1_500),
        new HostSpec(2, 16, 32_768, 2_000_000, 10_000, 2_000),
        new HostSpec(3, 16, 32_768, 2_000_000, 10_000, 2_500)
    );

    private static final List<VmSpec> VMS = List.of(
        new VmSpec(0, 0, 2, 4_096, 100_000, 1_000, 1_000),
        new VmSpec(1, 0, 2, 4_096, 100_000, 1_000, 1_000),
        new VmSpec(2, 1, 4, 8_192, 200_000, 1_500, 1_000),
        new VmSpec(3, 1, 4, 8_192, 200_000, 1_500, 1_000),
        new VmSpec(4, 2, 4, 8_192, 200_000, 2_000, 1_000),
        new VmSpec(5, 2, 4, 8_192, 200_000, 2_000, 1_000),
        new VmSpec(6, 3, 8, 16_384, 500_000, 2_500, 1_000),
        new VmSpec(7, 3, 8, 16_384, 500_000, 2_500, 1_000)
    );

    private Infrastructure() { }

    public static List<HostSpec> hosts() {
        return HOSTS;
    }

    public static List<VmSpec> vms() {
        return VMS;
    }
}
