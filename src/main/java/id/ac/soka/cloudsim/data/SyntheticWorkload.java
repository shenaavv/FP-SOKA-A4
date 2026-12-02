package id.ac.soka.cloudsim.data;

import id.ac.soka.cloudsim.model.Task;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SyntheticWorkload {
    private SyntheticWorkload() { }

    public static List<Task> create(int count) {
        Random random = new Random(20251202L);
        List<Task> tasks = new ArrayList<>(count);
        for (int id = 0; id < count; id++) {
            int pes = 1 + random.nextInt(8);
            int ramMb = 512 + random.nextInt(16_384 - 512 + 1);
            long lengthMi = 2_000 + random.nextLong(18_001);
            tasks.add(new Task(id, lengthMi, pes, ramMb));
        }
        return List.copyOf(tasks);
    }
}
