# ZombieApocalypse

Plugin Paper (Java 25, Paper 26.3) yang mengubah dunia menjadi apocalypse zombie:
zombie sangat banyak, sebagian besar berlari, mengejar dari jauh, dan tidak terbakar matahari.

## Build

Syarat: **JDK 25** (JAVA_HOME menunjuk ke JDK 25).

```bash
# Sekali saja (butuh Gradle terpasang) untuk membuat gradle-wrapper.jar:
gradle wrapper --gradle-version 9.1.0

# Build
./gradlew build            # Windows: gradlew.bat build
```

Hasil: `build/libs/ZombieApocalypse-1.0.0.jar`

Tanpa Gradle lokal: push ke GitHub, workflow `.github/workflows/build.yml` akan membangun jar otomatis
(lihat tab Actions -> Artifacts).

## Pasang

1. Salin jar ke folder `plugins/` server Paper 26.3.
2. Restart server (jangan `/reload`).
3. Edit `plugins/ZombieApocalypse/config.yml`, lalu `/zombieapoc reload`.

## Command

| Command | Fungsi |
|---|---|
| `/zombieapoc status` | level, mode, hari, jumlah zombie, status Blood Moon |
| `/zombieapoc level <1-10>` | manual: level tetap; auto: level awal |
| `/zombieapoc mode <manual\|auto>` | ganti mode level |
| `/zombieapoc horde [start\|stop]` | paksa / hentikan Blood Moon |
| `/zombieapoc speed <pengali>` | pengali kecepatan dasar (zombie baru) |
| `/zombieapoc types` | distribusi dan stat tipe |
| `/zombieapoc clear` | hapus semua zombie milik plugin |
| `/zombieapoc reload` | muat ulang config |

Permission: `zombieapoc.admin` (semua, default op), `zombieapoc.status` (hanya status, default semua pemain).
