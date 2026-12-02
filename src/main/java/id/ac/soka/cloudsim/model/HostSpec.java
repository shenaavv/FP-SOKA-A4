package id.ac.soka.cloudsim.model;

public record HostSpec(int id, int pes, int ramMb, long storageMb, long bandwidthMbps, long mipsPerPe) {
    public HostSpec {
        if (id < 0 || pes <= 0 || ramMb <= 0 || storageMb <= 0 || bandwidthMbps <= 0 || mipsPerPe <= 0) {
            throw new IllegalArgumentException("Invalid host configuration");
        }
    }
}
