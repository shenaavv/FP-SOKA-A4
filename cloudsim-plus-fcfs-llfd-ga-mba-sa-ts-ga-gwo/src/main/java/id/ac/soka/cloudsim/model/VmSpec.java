package id.ac.soka.cloudsim.model;

public record VmSpec(int id, int hostId, int pes, int ramMb, long storageMb, long mips, long bandwidthMbps) {
    public VmSpec {
        if (id < 0 || hostId < 0 || pes <= 0 || ramMb <= 0 || storageMb <= 0 || mips <= 0) {
            throw new IllegalArgumentException("Invalid VM configuration");
        }
    }
}
