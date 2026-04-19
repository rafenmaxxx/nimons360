# K01 / G16 - Nimons360 - IF3210 Tubes 1 Android

## Daftar Isi
1. [Mengenai Nimons360](#mengenai-nimons360)
2. [Library](#library)
3. [Requirement](#requirement)
4. [Instalasi](#instalasi)
5. [How to Run](#how-to-run)
6. [Kelompok](#kelompok)
7. [Antarmuka Aplikasi](#antarmuka-aplikasi)

## Mengenai Nimons360
Nimons360 adalah aplikasi mobile yang berguna untuk melacak keberadaan anggota keluarga. Nimons360 dibuat dengan menggunakan bahasa pemrograman Kotlin. Server Backend Nimons360 menggunakan server yang telah disediakan.### Fitur

| Fitur                  | Penjelasan                                                                                                                    |
|------------------------|-------------------------------------------------------------------------------------------------------------------------------|
| Login                  | Pengguna dapat masuk ke akun valid di aplikasi dengan memasukkan email dan kata sandi                                         |
| Logout                 | Pengguna dapat keluar dari aplikasi                                                                                           |
| Header                 | Menyediakan tombol untuk pergi ke halaman profil                                                                              |
| Profile                | Menampilkan nama dan email pengguna serta menyediakan tombol untuk melakukan edit nama                                        |
| Navigation Bar         | Menyediakan tombol navigasi untuk pergi ke halaman home, map, dan families                                                    |
| Homepage               | Menampilkan daftar family yang sudah dimasuki pengguna dan 5 family acak                                                      |
| Map                    | Menampilkan peta interaktif yang menampilkan posisi pengguna dan anggota family secara live                                   |
| Families               | Menampilkan daftar family yang ada pada aplikasi                                                                              |
| Pin Family             | Pengguna dapat melakukan pin kepada family sehingga pinned family terdapat pada tampilan paling atas halaman families         |
| Create Family          | Pengguna dapat membuat family baru dan akan otomatis tergabung sebagai member pada family yang dibuat                         |
| Detail Family          | Menampilkan detail suatu family beserta anggota family. Mempunyai tombol untuk bergabung dengan family dan keluar dari family |
| Join Family            | Pengguna dapat bergabung dengan family yang ada di aplikasi dengan memasukkan kode family tersebut                            |
| Leave Family           | Pengguna dapat keluar dari family yang dirinya tergabung                                                                      |
| Search & Filter Family | Pengguna dapat melakukan pencarian pada nama family dan melakukan filter untuk "my families"                                  |
| Internet Status        | Menampilkan status internet pengguna lain pada halaman map                                                                    |


## Library
Berikut adalah daftar library yang digunakan dalam proyek ini:
- Jetpack Compose
- Material Components
- Core KTX
- Lifecycle Runtime KTX
- Coroutines
- Retrofit
- Gson Converter
- OkHttp
- Room
- Glide
- AppCompat
- RecyclerView
- MapLibre GL
- MapLibre Annotation
- Osmdroid
- Google Play Services Location
- ViewBinding
- Kotlin Annonation Processing Tool


## Requirement
- **Android Studio**: Hedgehog (2023.1.1) atau versi yang lebih baru.
- **JDK**: Versi 11 atau yang lebih baru.
- **Android SDK**: Compile SDK versi 35.
- **Perangkat**: Android dengan API Level minimal 24 (Android 7.0).

## Instalasi
1. Clone repositori
   ```bash
   git clone https://github.com/username/ms1-k01-por.git
   ```
2. Buka Android Studio
3. Buka proyek yang telah di-clone di Android Studio
4. Tunggu hingga proses **Gradle Sync** selesai

## How to Run
1. Hubungkan perangkat Android fisik atau jalankan Android Emulator
2. Klik tombol **Run** (ikon play hijau) di toolbar Android Studio
3. Jika ingin membuild APK secara manual melalui terminal:
   - **Windows**:
     ```bash
     .\gradlew.bat assembleDebug
     ```
   - **macOS/Linux**:
     ```bash
     ./gradlew assembleDebug
     ```
4. APK hasil build akan berada di direktori `app/build/outputs/apk/debug/`.

## Kelompok
| NIM      | Nama                           | Tugas                                                | Waktu Pengerjaan |
|----------|--------------------------------|------------------------------------------------------|------------------|
| 13523026 | Bertha Soliany Frandi          | Families                                             | 6 hari           |
| 13523031 | Rafen Max Alesssandro          | Map                                                  | 5 hari           |
| 13523054 | Aloisius Adrian Stevan Gunawan | Auth, Header, Navbar, Home, Profile, Network Sensing | 9 hari           |

## Antarmuka Aplikasi
Berikut adalah tangkapan layar dari aplikasi Nimons360:

### Login
<img src="screenshot/sign_in.jpg" alt="Login Screen" width="200" />

### Profile
<p align="left">
    <img src="screenshot/profile.jpg" alt="Profile Screen" width="200" />
    <img src="screenshot/profile_edit.jpg" alt="Edit Profile Screen" width="200" />
    <img src="screenshot/sign_out.jpg" alt="Sign Out Screen" width="200" />
</p>

### Home
<img src="screenshot/home.jpg" alt="Home Screen" width="200" />

### Map
<img src="screenshot/map.jpg" alt="Map Screen" width="200" />

### Map - User Info
<img src="screenshot/map_user_detail.jpg" alt="Map User Info Screen" width="200" />

### Families
<p align="left">
    <img src="screenshot/family.jpg" alt="Families Screen" width="200" />
    <img src="screenshot/family_pinned.jpg" alt="Pinned Families Screen" width="200" />
    <img src="screenshot/family_filter.jpg" alt="Family Filter Screen" width="200" />
</p>

### Detail Family
<img src="screenshot/family_info.jpg" alt="Family Info Screen" width="200" />

### Search Family
<img src="screenshot/family_search.jpg" alt="Family Search Screen" width="200" />

### Create Families
<img src="screenshot/family_create.jpg" alt="Create Family Screen" width="200" />

### Join Family
<p align="left">
    <img src="screenshot/family_join.jpg" alt="Join Family Screen" width="200" />
    <img src="screenshot/family_join_successful.jpg" alt="Success Join Family Screen" width="200" />
</p>

### Leave Family
<img src="screenshot/family_leave.jpg" alt="Leave Family Screen" width="200" />

### Network Sensing
<img src="screenshot/disconnected.jpg" alt="Network Sensing Screen" width="200" />

### Misc
Location permission not allowed:
<img src="screenshot/connection_not_allowed.jpg" alt="Connection Error Screen" width="200" />
