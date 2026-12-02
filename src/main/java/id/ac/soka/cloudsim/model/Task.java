package id.ac.soka.cloudsim.model;

public record Task(int id, long lengthMi, int pes, int ramMb) {
    public Task {
        if (id < 0 || lengthMi <= 0 || pes <= 0 || ramMb <= 0) {
            throw new IllegalArgumentException("Invalid task resource or length");
        }
    }
}
