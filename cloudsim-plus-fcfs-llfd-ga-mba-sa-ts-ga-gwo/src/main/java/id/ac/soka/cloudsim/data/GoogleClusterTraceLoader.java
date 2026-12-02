package id.ac.soka.cloudsim.data;

import id.ac.soka.cloudsim.model.Task;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GoogleClusterTraceLoader {
    private GoogleClusterTraceLoader() { }

    public static List<Task> load(Path path, int limit) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String header = reader.readLine();
            if (header == null) {
                throw new IOException("Dataset CSV is empty: " + path);
            }
            Map<String, Integer> columns = indexColumns(header);
            int idColumn = requiredColumn(columns, "task_id");
            int cpuColumn = requiredColumn(columns, "cpu_cores");
            int memoryColumn = columns.containsKey("memory_mb")
                ? columns.get("memory_mb") : requiredColumn(columns, "memory_gb");
            int lengthColumn = requiredColumn(columns, "length_mi");
            List<Task> tasks = new ArrayList<>(limit);
            String line;
            int sourceRow = 1;
            while (tasks.size() < limit && (line = reader.readLine()) != null) {
                sourceRow++;
                if (line.isBlank()) {
                    continue;
                }
                String[] values = line.split(",", -1);
                try {
                    Long.parseLong(values[idColumn].trim());
                    int pes = (int) Math.ceil(Double.parseDouble(values[cpuColumn].trim()));
                    double memory = Double.parseDouble(values[memoryColumn].trim());
                    int memoryMb = columns.containsKey("memory_mb")
                        ? (int) Math.ceil(memory) : (int) Math.ceil(memory * 1_024);
                    long lengthMi = Math.round(Double.parseDouble(values[lengthColumn].trim()));
                    tasks.add(new Task(tasks.size(), lengthMi, pes, memoryMb));
                } catch (RuntimeException exception) {
                    String sourceTaskId = values.length > idColumn ? values[idColumn].trim() : "unknown";
                    throw new IOException("Invalid task data at CSV row " + sourceRow + " (source task "
                        + sourceTaskId + ")", exception);
                }
            }
            if (tasks.size() != limit) {
                throw new IOException("Dataset contains only " + tasks.size() + " task rows; "
                    + limit + " are required.");
            }
            return List.copyOf(tasks);
        }
    }

    private static Map<String, Integer> indexColumns(String header) {
        String[] names = header.split(",", -1);
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < names.length; i++) {
            columns.put(names[i].trim().toLowerCase(Locale.ROOT), i);
        }
        return columns;
    }

    private static int requiredColumn(Map<String, Integer> columns, String name) throws IOException {
        Integer index = columns.get(name);
        if (index == null) {
            throw new IOException("Required CSV column is missing: " + name);
        }
        return index;
    }
}
