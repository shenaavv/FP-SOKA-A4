# Hasil Perbandingan Penjadwalan Cloud

Dataset: DEMO-SYNTHETIC (Google trace file not found: data/google-cluster-traces.csv)

Objective: 0.5 x makespan relatif + 0.5 x energi relatif terhadap baseline FCFS.
Energi adalah estimasi model daya linear host (175 W idle, 250 W maksimum).

| Algoritma | Makespan (s) | Energi (kWh) | Rata-rata eksekusi (s) | Utilisasi (%) | Throughput (task/s) | Skor objektif |
|---|---:|---:|---:|---:|---:|---:|
| FCFS | 1901.352 | 0.397145 | 9.944 | 26.09 | 0.525941 | 1.000000 |
| LLFD | 1761.260 | 0.372172 | 10.228 | 28.17 | 0.567775 | 0.931719 |
| GA | 1801.620 | 0.379888 | 10.381 | 27.54 | 0.555056 | 0.952047 |
| MBA | 1761.260 | 0.372172 | 10.228 | 28.17 | 0.567775 | 0.931719 |
| SA-TS | 1761.260 | 0.372172 | 10.228 | 28.17 | 0.567775 | 0.931719 |
| GA-GWO | 1709.170 | 0.362052 | 9.746 | 29.03 | 0.585079 | 0.905281 |

