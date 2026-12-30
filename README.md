# KosKita — Cari kos tanpa takut tertipu.

Aplikasi Android pencarian kos yang aman dan terverifikasi untuk mahasiswa pendatang.
Dibangun dengan **Kotlin + Jetpack Compose (Material 3)**, arsitektur **MVVM**, dan **Firebase**
(Authentication dan Cloud Firestore — cukup paket gratis Spark). 

---

## 1. Ringkasan analisis dokumen

| Aktor | Fitur utama (sesuai use case di laporan) |
|---|---|
| **Mahasiswa** | Mencari & memfilter kos, memeriksa status verifikasi, menjadwalkan survei, mengonfirmasi hasil survei (pembayaran DP di luar aplikasi **setelah** survei), melaporkan iklan, memberi ulasan |
| **Pemilik kos** | Mendaftarkan kos, mengunggah dokumen verifikasi, memperbarui ketersediaan, menerima/menolak jadwal survei |
| **Admin** | Memverifikasi pemilik, memverifikasi kos, menindak laporan, menonaktifkan iklan palsu, mengelola pengguna & kos |

Tiga pembeda inti dari laporan diterapkan: **(1)** lencana *Terverifikasi* hanya dari admin,
**(2)** laporan & ulasan penghuni, **(3)** alur **survei sebelum pembayaran** — aplikasi sengaja
**tidak** memiliki fitur pembayaran DP otomatis.

---

## 2. Teknologi & versi

| Komponen | Versi |
|---|---|
| Android Gradle Plugin | 8.7.3 (Gradle wrapper 8.11.1) |
| Kotlin | 2.1.0 (+ Compose Compiler plugin) |
| Compose BOM | 2024.12.01 (Material 3) |
| Navigation Compose | 2.8.5 |
| Lifecycle / ViewModel | 2.8.7 |
| Firebase BoM | 33.7.0 (Auth, Firestore) |
| Coil (gambar) | 2.7.0 |
| Coroutines | 1.9.0 |
| minSdk / targetSdk | 26 (Android 8.0) / 35 |
| JDK | 17 (bawaan Android Studio) |

Semua versi diatur di `gradle/libs.versions.toml`.

---

## 3. Menjalankan aplikasi

Aplikasi sudah terhubung ke project Firebase **koskita-c4cb0** melalui `app/google-services.json`.
Semua akun dan data (kos, survei, laporan, ulasan) tersimpan permanen di Cloud Firestore.

1. Buka folder `KosKita-UII` di Android Studio → tunggu *Gradle Sync*.
2. Jalankan di emulator (API 26+) atau HP dengan tombol **Run ▶**, atau buat APK (lihat bawah).
3. Daftar akun lewat tombol **Daftar** sebagai Mahasiswa atau Pemilik Kos.

### Membuat akun admin
Registrasi hanya mengizinkan Mahasiswa atau Pemilik (Security Rules menolak peran `ADMIN`):
1. Daftar akun biasa melalui aplikasi.
2. Firebase console → **Firestore → users → {uid akun itu}** → ubah field `role` menjadi `ADMIN`.
3. Logout lalu login ulang.

### Alur pengisian data pertama kali
1. **Pemilik** mendaftar → Dashboard → **Isi 4 kos contoh (sekitar UII)** atau **+ Tambah Kos** → kirim **Verifikasi identitas**.
2. **Admin** → tab **Verifikasi** → setujui pemilik → setujui kos (lencana Terverifikasi muncul).
3. **Mahasiswa** mendaftar → cari kos → **Jadwalkan Survei**; pemilik menerima/menyelesaikan survei.

### Unit test
```bash
./gradlew test
```
28 pengujian mencakup validasi input, filter pencarian, transisi status survei, dan **aturan hak akses**
(mis. pemilik tidak bisa memverifikasi kos sendiri, mahasiswa tidak bisa mengubah laporan, ulasan
hanya untuk penghuni).

### Build APK
- Android Studio: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**, atau
- Terminal: `./gradlew assembleDebug` → hasil di `app/build/outputs/apk/debug/app-debug.apk`.

---

## 4. Menghubungkan Firebase

1. Buka [console.firebase.google.com](https://console.firebase.google.com) → **Add project** → beri nama `KosKita`.
2. **Add app → Android**, package name: `com.koskita.app`. Unduh **`google-services.json`** dan
   letakkan di folder **`app/`**. (File ini sudah masuk `.gitignore`.)
3. **Authentication → Sign-in method** → aktifkan **Email/Password**.
4. **Firestore Database → Create database** (mode *production*, region `asia-southeast2` Jakarta).
5. **Tidak perlu mengaktifkan Storage.** Firebase Storage kini wajib paket Blaze (kartu kredit), jadi foto kos, KTP, dan bukti laporan dikecilkan lalu disimpan langsung di Firestore.
6. Pasang Security Rules — pilih salah satu:
   - Console: salin isi `firebase/firestore.rules` ke *Firestore → Rules*, lalu **Publish**.
   - CLI: `npm i -g firebase-tools` → `firebase login` → `firebase use --add` → `firebase deploy --only firestore:rules`.
7. Sync Gradle lalu jalankan ulang. Plugin `google-services` otomatis aktif karena file JSON tersedia,
   dan `AppContainer` beralih ke repository Firebase (Logcat: `Mode Firebase aktif`).

### Membuat akun admin
Registrasi di aplikasi hanya mengizinkan Mahasiswa atau Pemilik (rules menolak peran `ADMIN`). Untuk admin:
1. Daftar akun biasa melalui aplikasi.
2. Di Firestore console buka `users/{uid}` → ubah field `role` menjadi `ADMIN`.
3. Login ulang.

### Data awal di Firebase
Database dimulai kosong. Daftarkan pemilik, tambah kos,
lalu verifikasi lewat akun admin.

### Indeks Firestore
Query sengaja memakai filter kesetaraan dan pengurutan di sisi aplikasi, sehingga **tidak membutuhkan
composite index**. Bila Logcat menampilkan tautan pembuatan indeks, klik tautan tersebut.

---

## 5. Arsitektur

```
UI (Compose screens)  →  ViewModel (StateFlow / state)  →  Repository (interface)
                                                             ├── data/local  : Fake* (hanya untuk unit test) + DummyData (kos contoh)
                                                             └── data/remote : Firebase*
```
- **DI sederhana**: `di/AppContainer.kt` memilih implementasi lokal atau Firebase saat aplikasi mulai.
- **Navigasi**: `ui/navigation/KosKitaNavHost.kt` — satu NavHost, bottom bar berbeda per peran,
  `RoleGate` mencegah peran lain membuka halaman yang bukan miliknya.
- **Aturan bisnis bersama** (`utils/`): `Validators`, `KosRules`, `SurveyRules`, `KosFilter` dipakai oleh repository lokal dan Firebase.

### Struktur folder
```
app/src/main/java/com/koskita/app
├── KosKitaApp.kt, MainActivity.kt
├── di/                AppContainer
├── data/
│   ├── model/         Models.kt, Enums.kt
│   ├── repository/    9 interface repository + RepositoryGuards
│   ├── local/         FakeDatabase, DummyData, Fake*Repository, AppPreferences
│   └── remote/        Firebase*Repository, FirestoreMappers
├── ui/
│   ├── components/    Common, KosCards, StatusChips
│   ├── navigation/    Routes, BottomBar, KosKitaNavHost
│   ├── screens/       auth, home, search, detail, survey, report, review, owner, admin, profile
│   └── theme/         Color, Type, Theme
├── viewmodel/         ViewModel per fitur + AppViewModelProvider
└── utils/             Validators, Formatters, KosFilter, KosRules, SurveyRules, AppException
firebase/              firestore.rules (storage.rules hanya arsip, tidak dipakai)
```

### Koleksi Firestore
`users`, `owners`, `kos`, `verification`, `survey_requests`, `reports`, `reviews`, `favorites`, `notifications`.
Semua dokumen memiliki ID unik dan `createdAt`/`updatedAt` (epoch ms). Status memakai enum:
verifikasi `PENDING/VERIFIED/REJECTED`, survei `PENDING/ACCEPTED/REJECTED/COMPLETED`,
laporan `PENDING/REVIEWED/RESOLVED/REJECTED`.

Relasi: `kos.ownerId → users`, `owners/{uid}` = profil verifikasi pemilik, `survey_requests` menyimpan
`studentId`, `ownerId`, `kosId`; `reviews/{kosId}_{userId}` merujuk `surveyId` yang SELESAI;
`favorites/{userId}_{kosId}`.

---

## 6. Keamanan yang diterapkan
- Validasi input di UI **dan** di repository.
- Role-based access control berlapis: UI (`RoleGate`), repository (`requireRole`), dan **Firestore Security Rules**.
- Pemilik tidak dapat memverifikasi kos sendiri; hanya admin yang mengubah status verifikasi.
- Lencana *Terverifikasi* hanya tampil bila `verificationStatus == VERIFIED` **dan** kos aktif.
- Admin hanya bisa memverifikasi kos setelah identitas pemiliknya terverifikasi.
- Mengubah nama/alamat/lokasi/foto kos yang sudah terverifikasi mengembalikan status ke `PENDING`.
- Hanya pemilik terkait yang dapat mengedit kos; laporan hanya dapat diubah admin.
- Foto KTP disimpan di koleksi privat `id_documents` (hanya pemilik & admin); NIK lengkap tidak disimpan (hanya 4 digit terakhir).
- Password dikelola sepenuhnya oleh Firebase Authentication.
- Tidak ada kredensial rahasia di source code.

---

## 7. Status & keterbatasan (jujur)
- ✅ Tahap 1–8 telah diimplementasikan dalam kode: semua halaman, integrasi Firebase, rules, dan unit test.
- ✅ Lapisan data (model, repository lokal, aturan bisnis) **sudah dikompilasi dan 28 unit test lulus**.
- ⚠️ Kode UI Compose dan repository Firebase **belum dikompilasi/diuji di emulator** karena lingkungan
  pembuatan tidak memiliki Android SDK. Jalankan *Build → Make Project* di Android Studio terlebih dahulu;
  bila ada error kompilasi kecil, perbaiki sesuai pesan error (biasanya import atau nama ikon).
- ⚠️ Integrasi Firebase belum diuji terhadap project Firebase sungguhan.
- Agregat rating kos diperbarui dari aplikasi dalam transaksi bersama ulasan (dibatasi rules). Untuk
  produksi, pindahkan ke **Cloud Functions**.
- Notifikasi bersifat in-app (koleksi `notifications`), belum push notification (FCM).
- Lokasi diisi sebagai koordinat manual + tombol "Lihat lokasi di peta" (membuka aplikasi peta); belum ada peta tertanam.

### Pekerjaan berikutnya yang disarankan
1. Build & uji di emulator, perbaiki error kompilasi bila ada.
2. Hubungkan Firebase dan uji alur lengkap tiga peran.
3. Cloud Functions untuk rating & notifikasi push (FCM).
4. Instrumented UI test (Compose testing) untuk alur survei dan verifikasi.
5. Keystore rilis sendiri sebelum distribusi APK.
