# Architecture Decision Records (NimeWave)

### ADR-001: Penanganan Technical Identifiers, Package/Bundle ID, URL Scheme, dan Atribusi Upstream pada Rebranding Nuvio → NimeWave
- **Status:** Accepted
- **Konteks:**  
  Repository fork Nuvio memiliki keterikatan teknis yang kuat terhadap nama `nuvio` di beberapa lapisan non-UI:
  1. `settings.gradle.kts` menetapkan `rootProject.name = "Nuvio"`, yang menghasilkan package Compose Resources `nuvio.composeapp.generated.resources.Res` yang diimpor oleh ratusan file Kotlin.
  2. `androidApp/build.gradle.kts` (`com.nuvio.app`, `com.nuviodebug.com`), `iosApp/Configuration/Config.xcconfig` & `project.pbxproj` (`com.nuvio.app`, `com.nuvio.media`, `DownloadsWidgetExtension`), `composeApp/build.gradle.kts` (`iosFrameworkBundleId`), dan `baselineprofile` terikat pada bundle/application ID tersebut.
  3. OAuth callback dan deep link (`TraktConfig`, `SimklConfig`, `InfusePlayback`, `AppUrlBridge`, `AndroidManifest.xml`, `Info.plist`) menggunakan scheme `nuvio://` dan domain backend resmi `nuvio.tv` / `api.nuvio.tv`.
  4. Penyimpanan lokal (`SharedPreferences` `nuvio_*` di Android, `NSUserDefaults` di iOS) dan protokol server (`PlexClient`, `MediaBrowserClient`, `SiloClient`, `UsenetSources`, `ServerDiscovery`) diuji oleh unit test dan protokol pihak ketiga.
  5. Proyek upstream berlisensi GNU GPL v3.0 (`LICENSE`, `LicensesAttributionsPage.kt`).
- **Keputusan:**  
  1. Mengganti **seluruh identitas yang terlihat pengguna** menjadi `NimeWave` pada Android (`strings.xml` seluruh varian), iOS (`PRODUCT_NAME`, `NSLocalNetworkUsageDescription`, `LaunchBackground`), seluruh 32 locale `composeResources/values*/`, fallback string UI Kotlin (`LocalizedUiText`, `LibraryRepository`, `PartyRepository`, `TrackingProviderCards`, `AppUpdater`), serta seluruh aset app icon, splash logo, dan brand wordmark dari `nimewave-dev-kit/assets/app-icon/appicon.jpg`.
  2. **Mempertahankan** `rootProject.name = "Nuvio"`, `package com.nuvio.app.*`, `applicationId`, `bundleId`, URL scheme `nuvio://`, nama file `SharedPreferences`/`NSUserDefaults`, header klien protokol (`Plex`/`MediaBrowser`/`Usenet`), domain backend aktual (`nuvio.tv`/`api.nuvio.tv` pada string yang merujuk ke URL/server aktual), serta atribusi lisensi upstream (`Nuvio Mobile`, `Nuvio Usenet engine`, `NuvioTV` pada petunjuk format profil `.stream-ranking`).
- **Alasan:**  
  Sesuai matriks keputusan pada `02-REBRANDING-AND-IDENTITY.md` (Section 3), mempertahankan referensi teknis internal menjaga stabilitas kompilasi Compose Resources, kompatibilitas OAuth/deep-link/widget extension, keutuhan migrasi/cleaner penyimpanan lokal, kepatuhan lisensi GPL v3.0, serta mencegah kerusakan ratusan import dan test eksisting.
- **Dampak / Keterbatasan:**  
  - Jika di masa depan NimeWave akan dirilis ke Google Play / App Store dengan akun developer baru dan backend/OAuth client milik NimeWave sendiri, `applicationId`, `PRODUCT_BUNDLE_IDENTIFIER`, `DownloadsWidgetExtension` bundle ID, dan scheme `nuvio://` perlu dimigrasikan serentak bersama registrasi OAuth baru (`TRAKT_REDIRECT_URI`, `SIMKL_REDIRECT_URI`) dan keystore signing.
  - Pada Android Adaptive Icons (`mipmap-anydpi-v26/*.xml`), tag `<monochrome>` dihapus dan `ic_launcher_foreground.png` di-inset `72%` di atas latar `#0B0D12` agar icon penuh-warna `appicon.jpg` tidak terpotong oleh mask launcher dan tidak menjadi siluet solid pada Android 13+ themed icons.

---

### ADR-002: Pencarian Anime, Film, dan Tokusatsu Melalui Pipeline Bawaan Nuvio
- **Status:** Accepted
- **Konteks:**  
  NimeWave mensyaratkan agar konten **Anime**, **Film**, dan **Tokusatsu** dapat ditemukan melalui sistem pencarian bawaan tanpa membuat 3 menu atau 3 halaman kategori terpisah (`04-CONTENT-SEARCH-AND-SHORTS-SPEC.md`). Hasil audit menunjukkan bahwa `SearchRepository.buildSearchRequests()` sudah mengirim kueri ke seluruh katalog addon Stremio yang memiliki extra `search` (termasuk `movie`, `series`, `anime`, `tv`, maupun tipe lain), namun belum ada addon/provider bawaan khusus Tokusatsu di repository, serta label/normalisasi tipe `"tokusatsu"` belum dikenali di `LocalizedUiText`, `SearchDiscoverContent`, `TmdbService`, dan `PluginModels`.
- **Keputusan:**  
  1. Mempertahankan `SearchScreen` dan `SearchRepository` tanpa menambah tab/halaman kategori untuk Anime, Film, maupun Tokusatsu.
  2. Menambahkan dukungan tipe `"tokusatsu"` (serta alias `"film"`) di `LocalizedUiText.localizedMediaTypeLabel`, `SearchDiscoverContent.displayTypeLabel`, `SearchRepository.typeSortKey`, `TmdbService.normalizeMediaType` (dipetakan ke `"tv"` untuk lookup TMDB), dan `PluginModels.normalizePluginType` (dipetakan ke `"tv"` untuk kompatibilitas scraper).
  3. Menyediakan titik ekstensi `ExternalSearchProvider` + `SearchProviderRegistry` yang terintegrasi ke `SearchRepository.search(...)`, tanpa menanamkan data pencarian palsu/hardcoded.
- **Alasan:**  
  Setiap addon Stremio maupun provider eksternal Tokusatsu yang didaftarkan nanti langsung muncul di hasil pencarian bawaan NimeWave dengan label, pengurutan, dan resolusi metadata/stream yang konsisten.
- **Dampak / Keterbatasan:**  
  Repository Nuvio bersifat *bring-your-own-sources*; hasil pencarian Tokusatsu aktual di aplikasi tetap bergantung pada addon Stremio yang dipasang pengguna atau implementasi nyata `ExternalSearchProvider` yang didaftarkan ke `SearchProviderRegistry`.

---

### ADR-003: Arsitektur Menu `Shorts` (Short Drama) Terisolasi dengan Kontrak Data Jujur
- **Status:** Accepted
- **Konteks:**  
  `04-CONTENT-SEARCH-AND-SHORTS-SPEC.md` mewajibkan penambahan 1 menu navigasi `Shorts` khusus untuk *short drama* dengan halaman dan katalog yang terisolasi dari katalog utama dan pencarian utama Nuvio. Hasil audit memastikan belum ada sumber data, endpoint API, atau modul *short drama* di repository Nuvio.
- **Keputusan:**  
  1. Menambahkan `AppScreenTab.Shorts` (beserta bridging iOS `NativeNavigationTab.Shorts` dan `NuvioAppTab.shorts` di `ContentView.swift`, serta vector icon `sidebar_shorts.xml`).
  2. Memisahkan dengan tegas layer kontrak data (`ShortsContract.kt`: `ShortDramaItem`, `ShortsLoadResult`, `ShortsProvider`, `ShortsProviderRegistry`), layer state (`ShortsRepository.kt`), dan layer UI (`ShortsScreen.kt` dengan grid poster vertikal `2:3` dan sheet pratinjau detail).
  3. Mengisolasi penuh `ShortsRepository` dari `HomeRepository`, `LibraryRepository`, dan `SearchRepository` (serta membersihkan state-nya di `LocalAccountDataCleaner.wipe()`).
  4. Karena belum ada *provider* aktif, `ShortsProviderRegistry.current()` bernilai `null` secara default sehingga `ShortsScreen` menampilkan *provider-unavailable state* yang jujur dengan aksi pemulihan nyata (`Check again` → `ShortsRepository.refresh(force = true)`), tanpa menyisipkan daftar *short drama* fiktif.
- **Alasan:**  
  Mematuhi larangan keras *anti-mock / no fake provider* dan menjaga agar saat API/provider *short drama* resmi tersedia nanti, cukup mendaftarkan implementasi `ShortsProvider` ke `ShortsProviderRegistry.register(...)` tanpa mengubah kode UI.
- **Dampak / Keterbatasan:**  
  Halaman `Shorts` siap digunakan secara visual dan arsitektural, tetapi belum menampilkan katalog drama nyata sampai ada implementasi `ShortsProvider` yang terhubung ke sumber data sah.
