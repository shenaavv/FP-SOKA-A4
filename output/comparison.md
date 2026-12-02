# Hasil Perbandingan Penjadwalan Cloud

Dataset: Google Cluster Workload Trace CSV: data/google-cluster-traces.csv

Objective: 0.5 x makespan relatif + 0.5 x energi relatif terhadap baseline FCFS.
Energi adalah estimasi model daya linear host (175 W idle, 250 W maksimum).

| Algoritma | Makespan (s) | Energi (kWh) | Rata-rata eksekusi (s) | Utilisasi (%) | Throughput (task/s) | Skor objektif |
|---|---:|---:|---:|---:|---:|---:|
| FCFS | 12138.834 | 2.608612 | 115.957 | 16.53 | 0.082380 | 1.000000 |
| LLFD | 2586.452 | 0.663494 | 91.346 | 77.58 | 0.386630 | 0.233710 |
| GA | 2586.452 | 0.663494 | 91.346 | 77.58 | 0.386630 | 0.233710 |
| MBA | 2586.452 | 0.663494 | 91.346 | 77.58 | 0.386630 | 0.233710 |
| SA-TS | 2586.452 | 0.663494 | 91.346 | 77.58 | 0.386630 | 0.233710 |
| GA-GWO | 2586.452 | 0.663494 | 91.346 | 77.58 | 0.386630 | 0.233710 |

