#!/usr/bin/env python3
"""Build the project's normalized workload from Google's public 2011 trace."""

import csv
import gzip
import io
import math
import urllib.request
from collections import defaultdict
from pathlib import Path


SOURCE_URL = (
    "https://storage.googleapis.com/clusterdata-2011-2/"
    "task_events/part-00000-of-00500.csv.gz"
)
OUTPUT_PATH = Path(__file__).resolve().parents[1] / "data" / "google-cluster-traces.csv"
TASK_COUNT = 1_000
MODEL_VM_CORES = 8
MODEL_VM_MEMORY_MB = 16_384
MODEL_MIPS_PER_CORE = 1_000


def main():
    request = urllib.request.Request(
        SOURCE_URL, headers={"User-Agent": "SOKA-A-ClusterTrace-Preparation/1.0"}
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        compressed_trace = response.read()

    events_by_task = defaultdict(list)
    with gzip.GzipFile(fileobj=io.BytesIO(compressed_trace)) as trace:
        reader = csv.reader(io.TextIOWrapper(trace, encoding="utf-8", newline=""))
        for row_number, row in enumerate(reader, start=1):
            if len(row) != 13:
                raise ValueError(
                    f"Unexpected task_events schema at source row {row_number}: "
                    f"expected 13 columns, got {len(row)}"
                )
            task_key = (row[2], row[3])
            events_by_task[task_key].append((row_number, row))

    candidates = []
    for (job_id, task_index), task_events in events_by_task.items():
        task_events.sort(key=lambda item: (int(item[1][0]), item[0]))
        active_since = None
        runtime_us = 0
        finished = False
        cpu_request = memory_request = None
        first_schedule_us = None

        for _, event in task_events:
            timestamp_us = int(event[0])
            event_type = int(event[5])
            if event[9] and event[10]:
                cpu_request = float(event[9])
                memory_request = float(event[10])

            if event_type == 1:
                if active_since is None:
                    active_since = timestamp_us
                    if first_schedule_us is None:
                        first_schedule_us = timestamp_us
            elif event_type in (2, 3, 4, 5, 6):
                if active_since is not None:
                    runtime_us += max(0, timestamp_us - active_since)
                    active_since = None
                if event_type == 4:
                    finished = True

        if (
            finished
            and runtime_us > 0
            and first_schedule_us is not None
            and cpu_request is not None
            and memory_request is not None
            and 0 < cpu_request <= 1
            and 0 < memory_request <= 1
        ):
            candidates.append(
                (
                    first_schedule_us,
                    int(job_id),
                    int(task_index),
                    runtime_us / 1_000_000,
                    cpu_request,
                    memory_request,
                )
            )

    candidates.sort(key=lambda task: task[:3])
    if len(candidates) < TASK_COUNT:
        raise ValueError(
            f"Trace shard has only {len(candidates)} usable completed tasks; "
            f"{TASK_COUNT} are required."
        )

    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    selected_tasks = [
        candidates[round(index * (len(candidates) - 1) / (TASK_COUNT - 1))]
        for index in range(TASK_COUNT)
    ]

    with OUTPUT_PATH.open("w", encoding="utf-8", newline="") as output:
        writer = csv.writer(output, lineterminator="\n")
        writer.writerow(("task_id", "cpu_cores", "memory_mb", "length_mi"))
        for task_id, (_, _, _, runtime_seconds, cpu, memory) in enumerate(
            selected_tasks, start=1
        ):
            cpu_cores = math.ceil(cpu * MODEL_VM_CORES)
            memory_mb = math.ceil(memory * MODEL_VM_MEMORY_MB)
            length_mi = round(
                runtime_seconds * cpu * MODEL_VM_CORES * MODEL_MIPS_PER_CORE
            )
            writer.writerow((task_id, cpu_cores, memory_mb, length_mi))

    print(f"Wrote {TASK_COUNT} tasks from {SOURCE_URL} to {OUTPUT_PATH}")


if __name__ == "__main__":
    main()
