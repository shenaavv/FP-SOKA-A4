# FINAL PROJECT SOKA A KELOMPOK 4

## Anggota Tim

| No | Nama                   | NRP        |
| -- | ---------------------- | ---------- |
| 1  | Kanafira Vanesha Putri | 5027241010 |
| 2  | Tiara Putri Prasetya   | 5027241013 |
| 3  | Dina Rahmadani         | 5027241065 |
| 4  | Zahra Khaalishah       | 5027241070 |
| 5  | S. Farhan Baig         | 5027241097 |

## CloudSim Plus Task Scheduling Benchmark

Benchmark project untuk membandingkan algoritma LLFD, GA, Modified Bat Algorithm
(MBA), Hybrid Simulated Annealing–Tabu Search (SA-TS), Hybrid Genetic Algorithm–
Grey Wolf Optimization (GA-GWO), dan baseline FCFS pada workload 1.000 task.

## Infrastruktur simulasi

- 1 datacenter dengan 4 host heterogen.
- 8 VM (2 VM per host), mengikuti CPU, RAM, storage, dan MIPS pada design project.
- Task independen (Bag-of-Tasks); setiap task memiliki panjang MI dan kebutuhan PE/RAM.
- Tujuan: meminimalkan makespan dan estimasi energi dengan bobot 0,5 masing-masing.
- Metrik: makespan, energi, rata-rata waktu eksekusi, utilisasi resource, throughput,
  dan skor objektif ternormalisasi.

## Menjalankan benchmark

Memerlukan JDK 17+ dan Maven 3.8+:

```bash
chmod +x run.sh
./run.sh
```

Default membaca `data/google-cluster-traces.csv`, yaitu subset 1.000 task yang
disertakan dari Google ClusterData 2011 trace. Format CSV workload yang sudah
dinormalisasi:

```csv
task_id,cpu_cores,memory_mb,length_mi
1,1,1024,50000
```

`memory_gb` dapat digunakan sebagai pengganti `memory_mb`. Untuk membuat ulang
subset dari shard resmi yang sama, jalankan:

```bash
python3 scripts/prepare-google-cluster-trace.py
```

Skrip mengambil `task_events/part-00000-of-00500.csv.gz` dari bucket publik
`clusterdata-2011-2` dan memilih 1.000 task unik yang memiliki event selesai
serta kebutuhan CPU dan memori valid, tersebar merata menurut waktu mulai di
antara task valid pada shard tersebut. Trace mencatat resource request sebagai
fraksi kapasitas mesin; untuk simulasi, CPU diskalakan terhadap VM terbesar
(8 core), memori terhadap RAM VM terbesar (16.384 MiB), dan panjang task
diturunkan dari durasi eksekusi tercatat × fraksi CPU × 8 core × 1.000 MIPS/core.
Karena itu, CSV adalah workload hasil normalisasi dari trace, bukan kolom MI
yang diukur langsung oleh Google.

Dataset resmi tersedia di [Google Cluster Data](https://github.com/google/cluster-data)
di bawah lisensi CC-BY 4.0; dataset turunan ini bersumber dari bucket
[`clusterdata-2011-2`](https://storage.googleapis.com/clusterdata-2011-2/task_events/part-00000-of-00500.csv.gz).
Berikan atribusi kepada John Wilkes dan Charles Reiss serta Google Cluster Data
saat menggunakan atau membagikan dataset tersebut.

Jika mengganti dataset, letakkan 1.000 baris task valid di file tersebut atau
tentukan input lain:

```bash
./run.sh --dataset /path/to/google-cluster-traces.csv --tasks 1000
```

Jika CSV tidak tersedia, runner memakai workload sintetis deterministik untuk
memverifikasi implementasi. Log dan laporan menandainya sebagai `DEMO-SYNTHETIC`;
hasil tersebut bukan hasil pengukuran Google trace.

## Hasil dan log

- `output/simulation.log`: log tampil di terminal dan disimpan ke file, termasuk
  permintaan VM dan setiap event `VM_CREATED ... status=SUCCESS`.
- `output/comparison.md`: satu tabel perbandingan semua algoritma.
- `output/comparison.csv`: hasil numerik yang sama untuk analisis lanjutan.
- `output/metadata.json`: dataset dan informasi run untuk dashboard.

### Dashboard web

```bash
https://shenaavv.github.io/FP-SOKA-A4/web/index.html
```

Setelah simulasi selesai, jalankan server lokal:

```bash
./web.sh
```

Buka <http://127.0.0.1:8000/web/> di browser. Dashboard menampilkan ringkasan
dataset, tabel perbandingan, grafik makespan, energi, throughput, serta log
simulasi terbaru. Data diperbarui otomatis setiap beberapa detik. Tekan `Ctrl+C`
di terminal untuk menghentikan server. Untuk menggunakan port lain:

```bash
PORT=8080 ./web.sh
```

CloudSim Plus tidak menyediakan kelas bernama `CloudletSchedulerFCFS`; baseline
FCFS memakai scheduler `CloudletSchedulerSpaceShared` bawaannya (antrian FIFO),
mengurutkan task sesuai input, lalu membagikannya round-robin ke VM kompatibel.
Semua metode memakai scheduler eksekusi yang sama agar perbedaan hasil berasal
dari pemetaan task ke VM.
Energi merupakan estimasi model daya host linear (175 W idle–250 W maksimum),
bukan pembacaan energi perangkat keras.

## Struktur algoritma

Kode CloudSim dan konfigurasi Maven berada di
`cloudsim-plus-fcfs-llfd-ga-mba-sa-ts-ga-gwo/`.
Dataset, hasil simulasi, dashboard, dan dokumentasi tetap berada di root proyek.

```text
cloudsim-plus-fcfs-llfd-ga-mba-sa-ts-ga-gwo/src/main/java/id/ac/soka/cloudsim/algorithms/
├── baseline/fcfs/FCFS.java
├── heuristic/llfd/LLFD.java
├── metaheuristic/ga/GeneticAlgorithm.java
├── metaheuristic/mba/ModifiedBatAlgorithm.java
├── hybrid/sats/HybridSATabuSearch.java
└── hybrid/gagwo/HybridGAGWO.java
```
