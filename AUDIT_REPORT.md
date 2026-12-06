# AUDIT REPORT — Nuvio Baseline for NimeWave

> **Tanggal Audit:** 2026-12-06  
> **Scope Fase 1:** Audit faktual seluruh repository Nuvio (`c:\Users\ACER\NuvioMobile`) sebelum modifikasi kode apa pun (**Gate 1**).  
> **Catatan Lokasi Dev Kit:** Folder `nimewave-dev-kit/` tidak berada di root workspace `c:\Users\ACER\NuvioMobile\nimewave-dev-kit/`, melainkan ditemukan di `C:\Users\ACER\Downloads\nimewave-dev-kit\nimewave-dev-kit\` (termasuk aset resmi `assets\app-icon\appicon.jpg` berukuran `2048x2048` JPEG).

---

## 1. Ringkasan Tech Stack & Arsitektur

- **Framework & Bahasa:**
  - **Kotlin Multiplatform (KMP)** + **Compose Multiplatform (CMP)** (`composeApp/build.gradle.kts`, `gradle/libs.versions.toml`).
  - Versi inti dari `gradle/libs.versions.toml`: Kotlin `2.4.10`, Compose Multiplatform `1.13.0`, Material3 `1.13.0`, Android Gradle Plugin `9.2.0`, Android `compileSdk = 37` (minor `1`), `minSdk = 24`, `targetSdk = 36`.
  - Target platform di `composeApp/build.gradle.kts`: **Android** (`androidApp` + `composeApp`), **iOS** (`iosArm64`, `iosSimulatorArm64` + Xcode project `iosApp/` dengan SwiftUI host), serta terdapat source set parsial `desktopMain` (4 file utilitas di `composeApp/src/desktopMain/kotlin/`).
  - Flavor distribusi: Android (`full` dan `playstore` di `androidApp/build.gradle.kts` & `composeApp/build.gradle.kts`), iOS (`full` dan `appstore` via `NUVIO_IOS_DISTRIBUTION`).
- **State Management & Networking:**
  - **State Management:** Singleton Repository objects menggunakan `kotlinx.coroutines` + `MutableStateFlow` / `StateFlow` dan `collectAsStateWithLifecycle()` di layer Compose (`SearchRepository`, `AddonRepository`, `HomeRepository`, `ThemeSettingsRepository`, `ProfileRepository`, `PluginRepository`, dll.), tanpa library DI eksternal seperti Hilt/Koin.
  - **Networking:** `Ktor` `3.4.1` (`ktor-client-okhttp` di Android, `ktor-client-darwin` di iOS), `kotlinx.serialization.json` `1.10.0`, dan `supabase-kt` `3.4.1` (`postgrest-kt`, `auth-kt`, `functions-kt`, `storage-kt`, `realtime-kt`) untuk backend sinkronisasi/auth (`SupabaseProvider.kt`, `ServerConfiguration.kt`).
- **Sistem Styling/Theming:**
  - Compose Material 3 (`darkColorScheme`) yang dibungkus oleh `NuvioTheme` (`composeApp/src/commonMain/kotlin/com/nuvio/app/core/ui/Theme.kt`).
  - Token terpusat di `NuvioTokens`, `NuvioThemeTokens` (`MaterialTheme.nuvio` di `Tokens.kt`), `ThemeColors` (`ThemeColors.kt`), `AppTheme` (`AppTheme.kt`), `NuvioTypeScale` (`TypeScale.kt`), dan dukungan tema kustom (`CustomThemeColors.kt`, `ThemeSettingsRepository.kt`). Default aktif saat ini adalah `AppTheme.WHITE`.

---

## 2. Temuan 13 Area Audit

### 1. Struktur Direktori
Root repository (`settings.gradle.kts`) mencakup 3 modul Gradle (`:composeApp`, `:androidApp`, `:baselineprofile`) serta folder native dan aset pendukung:
- `androidApp/` — Entry point aplikasi Android (`src/main/AndroidManifest.xml`, `src/main/kotlin/com/nuvio/app/launcher/AppIconActivities.kt`, flavor `full/` & `playstore/`, `debug/`, `benchmark/`, `androidTest/`).
- `composeApp/` — Modul KMP utama:
  - `src/commonMain/kotlin/com/nuvio/app/` — Root UI (`App.kt`, `MainAppContent.kt`, `MainTabsDestination.kt`, `RootTabHost.kt`, `AppShellComponents.kt`, `AppScreenTab.kt`, `LaunchScreen.kt`), `core/`, `navigation/`, dan 34 folder `features/` (`addons`, `audiosync`, `auth`, `autosync`, `calendar`, `catalog`, `cloud`, `collection`, `debrid`, `details`, `downloads`, `home`, `library`, `mdblist`, `membership`, `notifications`, `p2p`, `party`, `player`, `plugins`, `profiles`, `search`, `servers`, `settings`, `shuffle`, `simkl`, `streams`, `tmdb`, `tracking`, `trailer`, `trakt`, `updater`, `usenet`, `watched`, `watching`, `watchprogress`).
  - `src/commonMain/composeResources/` — Drawables, fonts (`jetbrains_sans_*.ttf`), licenses, dan `values*/strings*.xml` (32 direktori locale).
  - `src/androidMain/`, `src/androidFull/`, `src/androidPlaystore/`, `src/androidHostTest/`, `src/androidFullHostTest/`
  - `src/iosMain/`, `src/iosFull/`, `src/iosAppStore/`, `src/iosTest/`
  - `src/fullCommonMain/` — Kode bersama khusus distribusi `full` (plugin scraper JS runtime, trailer extractor).
  - `src/desktopMain/` — Implementasi spesifik desktop minimal (4 file).
- `iosApp/` — Project Xcode (`iosApp.xcodeproj/project.pbxproj`, `Configuration/Config.xcconfig`, `Configuration/Version.xcconfig`, `iosApp/ContentView.swift`, `iosApp/iOSApp.swift`, `iosApp/Info.plist`, `Assets.xcassets/`, `DownloadsWidgetExtension/`).
- `baselineprofile/`, `assets/`, `native/`, `libass-android/`, `MPVKit/`, `scripts/`, `testFixtures/`, `vendor/`, `Docs/`.

### 2. Framework & Teknologi
- **Bahasa:** Kotlin `2.4.10` (`gradle/libs.versions.toml`), Swift / Objective-C (`iosApp/iosApp/`).
- **UI Framework:** Compose Multiplatform `1.13.0` + Material 3 `1.13.0` di `commonMain`; SwiftUI + UIKit hosting bridge (`RootComposeViewController`, `NativeNavComposeView`) di `iosApp/iosApp/ContentView.swift`.
- **Build System:** Gradle Kotlin DSL (`build.gradle.kts`, `settings.gradle.kts`, `gradlew` / `gradlew.bat`, `gradle.properties`), `org.gradle.configuration-cache=true`, `org.gradle.caching=true`.
- **Package Manager / Version Catalog:** Gradle Version Catalog (`gradle/libs.versions.toml`).
- **Runtime Eksekusi Plugin & Native:** QuickJS (`quickjs-kt` / `libs/quickjs-kt-android-1.0.5-nuvio.aar` pada flavor `full`), `ksoup` `0.2.6`, Media3 ExoPlayer `1.8.0` + `mpv-android-lib` `0.2.2` + `nuvio-libass-release.aar` + `sherpa-onnx` `1.13.8` (`composeApp/build.gradle.kts`).

### 3. Arsitektur Aplikasi
- **Pola Layering:** Feature-first modular monolith di `composeApp/src/commonMain/kotlin/com/nuvio/app/features/<feature>/` ditambah layer lintas fitur di `core/` (`auth`, `build`, `concurrent`, `deeplink`, `format`, `i18n`, `network`, `poster`, `storage`, `sync`, `time`, `tracking`, `ui`).
- **Alur Data:**
  1. **Sumber Data:** Addon Stremio (`AddonRepository`, `AddonManifestParser`, `fetchCatalogPage` di `CatalogData.kt`), Media Server pribadi (`ServerRepository`, `ServerCatalog`, `PlexProvider`, `JellyfinProvider`, `EmbyProvider`, `SiloProvider`), TMDB enrichment (`TmdbService`, `TmdbMetadataService`), serta Plugin JS lokal (`PluginRepository` — hanya aktif pada build `full` melalui `AppFeaturePolicy.pluginsEnabled`).
  2. **Repository / State Holder:** Object singleton (`HomeRepository`, `SearchRepository`, `CatalogRepository`, `MetaDetailsRepository`, `LibraryRepository`) memproses fetching asinkron di `CoroutineScope(SupervisorJob() + Dispatchers.Default)` dan mengekspos `StateFlow<*UiState>`.
  3. **UI Render:** Composable screen (`HomeScreen.kt`, `SearchScreen.kt`, `LibraryScreen.kt`, `SettingsScreen.kt`) mengobservasi `StateFlow` lewat `collectAsStateWithLifecycle()` dan mendelegasikan aksi navigasi ke `MainAppContent.kt` / `AppShellComponents.kt`.

### 4. Sistem Navigasi
- **Library Routing:** `androidx.navigation3` (`org.jetbrains.androidx.navigation3:navigation3-ui:1.2.0`) dengan `rememberNavBackStack` dan `NavDisplay` di `MainAppContent.kt` (baris 223, 1350–1600), dibungkus oleh `NuvioNavigator` (`navigation/NuvioNavigator.kt`).
- **Daftar Route (`navigation/Routes.kt`):** `TabsRoute`, `DetailRoute`, `PersonDetailRoute`, `EntityBrowseRoute`, `SettingsPageRoute`, `HomescreenSettingsRoute`, `MetaScreenSettingsRoute`, `ContinueWatchingSettingsRoute`, `PartyRoute`, `DownloadsRoute`, `CalendarRoute`, `DownloadShowRoute`, `AddonsSettingsRoute`, `PluginsSettingsRoute`, `AccountSettingsRoute`, `SupportersContributorsSettingsRoute`, `LicensesAttributionsSettingsRoute`, `CollectionsRoute`, `CollectionEditorRoute`, `CollectionEditorPageRoute`, `FolderDetailRoute`, `StreamRoute`, `CatalogRoute`, `PlayerRoute`.
- **Tab/Menu Utama Saat Ini (`AppScreenTab.kt`):**
  1. `Home`
  2. `Search`
  3. `Library`
  4. `Settings` (berfungsi sebagai tab Profile/Settings dengan `ProfileSwitcherTab`)
- **Mekanisme Host Tab & Dual-Path iOS:**
  - Di Compose (`MainTabsDestination.kt` & `AppShellComponents.kt`), `AppTabHost` menggunakan `RootTabHost` (`RootTabHost.kt`) yang menjaga state dan lifecycle per tab (`SaveableStateHolder`), serta merender `NuvioClassicNavigationBar` atau `FloatingNavigationBar` (`NavigationBar.kt`, `FloatingNavigationBar.kt`).
  - Di iOS (`iosApp/iosApp/ContentView.swift`), ketika `useNativeNavigation = true`, SwiftUI memiliki enum paralel `NuvioAppTab` (baris 324–361) dan `AppNavigationCoordinator` (baris 632–755) dengan `TabNavigationCoordinator` per tab.
  - **Cara Menambah Halaman `Shorts`:**
    1. Tambahkan `Shorts` ke `enum class AppScreenTab` (`AppScreenTab.kt`), `NativeNavigationTab` (`NativeTabBridge.kt`), dan `NuvioAppTab` (`iosApp/iosApp/ContentView.swift` jika native tab iOS diaktifkan).
    2. Daftarkan item navigasi di `floatingNavigationItems` dan `NuvioClassicNavigationBar` (`MainTabsDestination.kt`), serta mapping `when (tab)` di `AppTabHost` (`AppShellComponents.kt`) dan `handleRootTabClick` (`MainAppContent.kt`).
    3. Jika `Shorts` memiliki halaman detail/player terisolasi atau parameter khusus, daftarkan `AppRoute` baru di `navigation/Routes.kt` dan entry-nya di `NavDisplay` (`MainAppContent.kt`).

### 5. Sistem Pencarian
- **Komponen UI (`features/search/SearchScreen.kt`):**
  - Sticky header berisi `NuvioScreenHeader` dan `NuvioInputField`.
  - Saat `query.isBlank()`: menampilkan `SearchRecentSection` (jika focused & ada riwayat dari `SearchHistoryRepository`) dan `discoverContent(...)` (`SearchDiscoverContent.kt`) dengan filter chip `Type`, `Catalog`, `Genre` serta infinite scroll pagination.
  - Saat `query.isNotBlank()`: debounce `350ms` (`delay(350)` di baris 166) lalu memanggil `SearchRepository.search(query, addons)`.
- **Mekanisme Query ke Provider (`features/search/SearchRepository.kt`):**
  - **Addon Stremio:** `buildSearchRequests` (baris 432–452) memfilter semua catalog pada `activeAddons` yang memenuhi `catalog.supportsSearch()` (memiliki extra `name == "search"` dan tidak memiliki extra wajib lain selain `"search"`, baris 659–661). **Penting:** Tidak ada filter hardcoded yang membuang `type` tertentu di `buildSearchRequests` — semua `catalog.type` milik addon yang mendukung `search` ikut dikirim ke `fetchCatalogPage(..., search = query)`.
  - **Media Server:** `ServerCatalog.searchTargets()` (`ServerCatalog.kt` baris 66–71, 219) hanya mencari `SEARCH_KINDS = listOf(ServerMediaKind.MOVIE, ServerMediaKind.SERIES)` pada server yang terhubung (Plex/Jellyfin/Emby/Silo).
  - **Plugin JS lokal (`PluginRepository`):** Tidak dipanggil saat pencarian katalog; plugin JS hanya dieksekusi untuk resolving stream berdasarkan `tmdbId` pada halaman detail/stream.
  - **TMDB (`TmdbService` / `TmdbMetadataService`):** Dipakai untuk enrichment metadata/artwork/person/more-like-this, **bukan** sebagai sumber pencarian utama di `SearchScreen`.
- **Format Hasil Pencarian:** `SearchUiState(isLoading, sections: List<HomeCatalogSection>, emptyStateReason, errorMessage)`. Setiap catalog addon/server yang mengembalikan item non-kosong dirender sebagai `HomeCatalogRowSection` horizontal.
- **Label Tipe Media (`SearchDiscoverContent.kt` baris 254–262 & `core/i18n/LocalizedUiText.kt` baris 58–68):** Saat ini hanya mengenal `"movie"`, `"series"`, `"anime"`, `"channel"`, `"tv"` (tipe lain di-fallback kapitalisasi huruf pertama).

### 6. Sistem Katalog & Metadata
- **Skema Media Utama:**
  - `MetaPreview` (`features/home/HomeModels.kt` baris 7–30): `id`, `type`, `name`, `poster`, `banner`, `logo`, `posterShape` (`Poster`, `Square`, `Landscape`), `description`, `releaseInfo`, `rawReleaseDate`, `popularity`, `voteCount`, `imdbRating`, `genres`, `rawPosterUrl`, `landscapePoster`, `rawLandscapePosterUrl`, `runtime`, `status`, `ageRating`, `language`, `externalRatings`.
  - `HomeCatalogSection` (`HomeModels.kt` baris 40–49): `key`, `title`, `subtitle`, `addonName`, `target: CatalogTarget`, `items: List<MetaPreview>`, `availableItemCount`, `hasMore`.
  - `CatalogTarget` (`features/catalog/CatalogTarget.kt`): `Addon`, `Library`, `Server`, `CollectionSource`.
- **Pagination (`features/catalog/CatalogData.kt`):**
  - `CATALOG_PAGE_SIZE = 100`, `fetchCatalogPage` memakai parameter `skip` dan `deduplicatedHttpGetText`, `nextCatalogPaginationState` menangani deduplikasi halaman dan batas halaman duplikat (`DUPLICATE_CATALOG_PAGE_ADVANCE_LIMIT = 3`).
- **Komponen Grid/Rail:**
  - Rail horizontal: `NuvioShelfSection` (`core/ui/ShelfComponents.kt`), `HomeCatalogRowSection` (`features/home/components/HomeCatalogSection.kt`).
  - Grid responsif: `PosterGridRow` (`features/home/components/PosterGrid.kt`) dengan `posterGridColumnCountForWidth(...)`.
  - Kartu: `NuvioPosterCard` (`core/ui/ShelfComponents.kt`) & `HomePosterCard` (`features/home/components/HomePosterCard.kt`).

### 7. Sistem Provider & Sumber Konten
- **Arsitektur Sumber Konten:** Nuvio **tidak membawa katalog/konten bawaan (built-in) secara hardcoded**; seluruh katalog dan pencarian berasal dari:
  1. **Stremio Addons** (`AddonRepository`, `AddonManifestParser`, `CatalogData.kt`): Mendukung tipe konten apa pun yang dideklarasikan manifest addon (`movie`, `series`, `anime`, `tv`, `channel`, atau tipe kustom lain).
  2. **Media Servers** (`features/servers/`): Plex, Jellyfin, Emby, Silo (untuk koleksi pribadi pengguna).
  3. **Local JS Plugins** (`features/plugins/` — build `full` saja): Scraper stream JS berbasis `tmdbId`, `mediaType` (`movie`, `tv`, `series`), `season`, `episode`.
  4. **Metadata Enrichment:** TMDB API (`TmdbService.kt`, `TmdbMetadataService.kt` — membutuhkan API key pengguna atau `TMDB_API_KEY` saat build di `TmdbConfig.kt`), IMDb ratings, Trakt, Simkl, MDBList, IntroDB.
- **Status Dukungan Konten Target NimeWave:**
  - **Anime & Film:** Sudah didukung secara arsitektural apabila pengguna memasang addon Stremio yang menyediakan katalog/pencarian `movie`/`anime` (atau melalui Media Server / TMDB enrichment untuk `movie`/`tv`). Tidak ada addon katalog default yang tertanam di kode.
  - **Tokusatsu:** Tidak ada provider, parser khusus, atau preset katalog Tokusatsu bawaan di repository. Pencarian Tokusatsu bergantung pada addon Stremio yang mendukung query judul Tokusatsu (sering bertipe `series`/`movie`/`tv`/`anime` atau tanpa type filter khusus). `localizedMediaTypeLabel` dan `typeSortKey` (`SearchRepository.kt` baris 699–705) juga belum mengenali tipe `"tokusatsu"` secara eksplisit jika ada addon yang memakainya.
  - **Short Drama (`Shorts`):** **Tidak ditemukan sama sekali** di repository Nuvio (baik di `features/`, `AddonManifestParser`, `PluginRepository`, maupun `ServerCatalog`).
- **Mekanisme Error / Fallback:** `SearchEmptyStateCard` (`SearchScreen.kt`), `DiscoverEmptyStateCard` (`SearchDiscoverContent.kt`), `NuvioNetworkOfflineCard` (`core/ui/NetworkOfflineCard.kt`), dan `SupabaseEndpointConfig` fallback URL (`SupabaseEndpointConfig.kt`).

### 8. Sistem Penyimpanan Data
- **Mekanisme Lokal:** Tidak menggunakan SQLite/Room; seluruh penyimpanan lokal menggunakan **platform key-value preferences + file cache**:
  - **Android:** `SharedPreferences` (`Context.MODE_PRIVATE`) terpisah per modul, seluruhnya memakai prefix nama file `nuvio_*` (tercatat lengkap di `composeApp/src/androidMain/kotlin/com/nuvio/app/core/storage/PlatformLocalAccountDataCleaner.android.kt` baris 8–42, mis. `nuvio_addons`, `nuvio_library`, `nuvio_theme_settings`, `nuvio_auth`, `nuvio_watch_progress`, `nuvio_search_history`, `nuvio_discover_selection`, dll.) plus direktori `nuvio_plugin_scrapers` di `filesDir` (baris 59).
  - **iOS:** `NSUserDefaults.standardUserDefaults` dengan key per fitur dan `ProfileScopedKey` (`<baseKey>_<profileId>`) — daftar lengkap di `composeApp/src/iosMain/kotlin/com/nuvio/app/core/storage/PlatformLocalAccountDataCleaner.ios.kt` baris 11–74.
- **Sync Cloud Opsional:** `SyncManager` & `SupabaseProvider` menyinkronkan profil, addons, library, watched, dan watch progress ke backend Supabase bila user login non-anonim.

### 9. Komponen UI yang Tersedia
- **Theme & Tokens:** `Theme.kt` (`NuvioTheme`), `Tokens.kt` (`NuvioTokens`, `NuvioThemeTokens`, `MaterialTheme.nuvio`), `ThemeColors.kt` (13 preset palette: `Gold`, `Jade`, `RoseGold`, `ArcticBlue`, `Graphite`, `Crimson`, `Ocean`, `Violet`, `Emerald`, `Amber`, `Rose`, `White` + `CustomThemeColors.kt`), `TypeScale.kt` (`NuvioTypeScale`).
- **Komponen Bersama (`core/ui/`):**
  - Screen & Layout: `NuvioScreen`, `NuvioScreenHeader`, `NuvioSurfaceCard`, `NuvioReorderableList`.
  - Cards & Rails: `NuvioShelfSection`, `NuvioShelfSectionHeader`, `NuvioPosterCard` (`ShelfComponents.kt`), `HomePosterCard`, `PosterGridRow`.
  - Input & Filter: `NuvioInputField` (`Components.kt`), `NuvioDropdownChip` (`DropdownChip.kt`), `Chip.kt`, `Slider.kt`.
  - Navigation: `NuvioClassicNavigationBar`, `NuvioNavigationBar` (`NavigationBar.kt`), `FloatingNavigationBar` (`FloatingNavigationBar.kt`).
  - Overlays & Feedback: `BottomSheet.kt`, `NativeBottomSheet.kt`, `Dialog.kt`, `FloatingPrompt.kt`, `Menu.kt`, `PosterActionSheet.kt`, `PosterZoomActionOverlay.kt`, `NuvioToastHost` (`Components.kt`), `NuvioLoadingIndicator` (`LoadingIndicator.kt`).
  - Loading / Empty / Error: `SkeletonBlock`, `SkeletonPoster`, `SkeletonPosterRow`, `skeleton()` shimmer (`Skeleton.kt`, `Shimmer.kt`), `HomeSkeletonHero`, `HomeSkeletonRow` (`HomeSkeletonLoading.kt`), `HomeEmptyStateCard` (`HomeStateCards.kt`), `NuvioNetworkOfflineCard` (`NetworkOfflineCard.kt`).
- **Keluarga Ikon:** Campuran `compose.materialIconsExtended` (`Icons.Filled.*`, `Icons.Rounded.*`, `Icons.AutoMirrored.*`) dan custom vector XML/SVG di `composeResources/drawable/` (`sidebar_home.xml`, `sidebar_search.xml`, `sidebar_library.xml`, `sidebar_settings.xml`, `ic_player_*.svg`) yang diakses via `AppIconPainter.kt` / `painterResource`.

### 10. Asset & Resource Aplikasi
- **App Icon Resmi NimeWave (Sumber):** `C:\Users\ACER\Downloads\nimewave-dev-kit\nimewave-dev-kit\assets\app-icon\appicon.jpg` (`2048x2048` JPEG — tersedia, bukan kosong).
- **Target App Icon Android (`composeApp/src/androidMain/res/`):**
  - Adaptive icon XML: `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, serta 6 varian tema opsional (`ic_launcher_arctic_blue.xml`, `ic_launcher_copper.xml`, `ic_launcher_emerald.xml`, `ic_launcher_gold.xml`, `ic_launcher_graphite.xml`, `ic_launcher_rose_gold.xml`).
  - Bitmap `.webp` di `mipmap-mdpi`, `mipmap-hdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi`, `mipmap-xxxhdpi` (`ic_launcher.webp`, `ic_launcher_round.webp`, `ic_launcher_foreground.webp`, `ic_launcher_monochrome.webp`, serta varian tema).
  - Splash logo Android: `drawable-nodpi/ic_splash_logo*.webp` & `values-v31/themes.xml`.
- **Target App Icon iOS (`iosApp/iosApp/Assets.xcassets/`):**
  - `AppIcon.appiconset/app-icon-1024.png` (`Contents.json` mendefinisikan default, dark, tinted `1024x1024`) serta 6 `AppIcon*.appiconset` varian alternatif.
  - `LaunchBackground.colorset/Contents.json` (saat ini RGB `0x0D0D0D`, perlu disesuaikan ke `#0B0D12`).
  - `NuvioTabHome.imageset`, `NuvioTabSearch.imageset`, `NuvioTabLibrary.imageset`, `NuvioTabProfile.imageset`.
- **In-App Wordmark & Preview (`composeApp/src/commonMain/composeResources/drawable/`):**
  - `app_icon_*.png` (7 file) dan `app_logo_wordmark*.png` (8 file) yang dipakai oleh `AppBrandWordmark.kt` (`LaunchScreen.kt` & `MemberBrandWordmark.kt`).
- **Fonts:** `jetbrains_sans_regular.ttf`, `jetbrains_sans_semibold.ttf`, `jetbrains_sans_bold.ttf` di `composeResources/font/`.
- **Localization (`composeResources/values*/`):** 32 direktori bahasa (`values` default Inggris + 31 terjemahan termasuk `values-id` dan `values-in`), dengan 10 file XML di `values/` (`strings.xml`, `audio_sync_strings.xml`, `autosync_strings.xml`, `autosync_toast_strings.xml`, `strings_mdblist.xml`, `strings_party.xml`, `strings_pip.xml`, `strings_ratings.xml`, `strings_servers.xml`, `strings_usenet.xml`).

### 11. Konfigurasi Build & Metadata Aplikasi
- **Root Gradle:** `settings.gradle.kts` (`rootProject.name = "Nuvio"`), `gradle.properties`.
- **Android Manifest & App Config:**
  - `androidApp/build.gradle.kts`: `namespace = "com.nuvio.android"`, `defaultConfig.applicationId = "com.nuvio.app"`, `androidComponents` overrides `com.nuviodebug.com` untuk buildType `debug`/`benchmark`.
  - `androidApp/src/main/AndroidManifest.xml`: `android:label="@string/app_name"`, `android:theme="@style/Theme.Nuvio"`, deep link schemes `nuvio`, `stremio`, dan `https://nuvio.tv/party/`.
  - `composeApp/src/androidMain/res/values/strings.xml`: `<string name="app_name">Nuvio</string>`.
  - `androidApp/src/debug/res/values/strings.xml`: `Nuvio Debug`.
  - `androidApp/src/benchmark/res/values/strings.xml`: `Nuvio Benchmark`.
  - `composeApp/build.gradle.kts`: `android.namespace = "com.nuvio.app"`, `iosFrameworkBundleId = "com.nuvio.media"`, generator `GenerateRuntimeConfigsTask` (baris 22–215) untuk `SupabaseConfig`, `TmdbConfig`, `TraktConfig` (`nuvio://auth/trakt`), `SimklConfig` (`nuvio://auth/simkl`, `APP_NAME = "nuvio"`), `AppVersionConfig` (diambil dari `iosApp/Configuration/Version.xcconfig`: `MARKETING_VERSION=1.1.0-beta.5`, `CURRENT_PROJECT_VERSION=163`), `CommunityConfig`.
- **iOS Config:**
  - `iosApp/Configuration/Config.xcconfig`: `PRODUCT_NAME=Nuvio`, `PRODUCT_BUNDLE_IDENTIFIER=com.nuvio.app.Nuvio$(TEAM_ID)`.
  - `iosApp/iosApp.xcodeproj/project.pbxproj`: `com.nuvio.app` / `com.nuvio.media` / `com.nuvio.app.DownloadsWidgetExtension` / `com.nuvio.media.DownloadsWidgetExtension`.
  - `iosApp/iosApp/Info.plist`: `CFBundleURLSchemes` (`nuvio`, `stremio`), `NSLocalNetworkUsageDescription` menyebut `"Nuvio connects to media servers on your local network."`.
- **Distribusi AltStore (`store.json`, `store-beta.json`):** Metadata rilis upstream Nuvio.

### 12. Dependency
Dari `gradle/libs.versions.toml` dan `composeApp/build.gradle.kts`:
- **UI & Navigasi:** `compose.runtime`, `compose.foundation`, `compose.material3` (`1.13.0`), `compose.materialIconsExtended`, `androidx-navigation3-ui` (`1.2.0`), `androidx-lifecycle-viewmodelCompose` & `runtimeCompose` (`2.11.0`), `reorderable` (`3.0.0`), `androidx-core-splashscreen` (`1.0.1`).
- **Image Loading & Palette:** `coil-compose`, `coil-network-ktor3`, `coil-network-cache-control`, `coil-svg`, `coil-gif` (`3.6.3`), `kmpalette-core` (`4.0.0-beta02`).
- **Blur / Transparansi:** `dev.chrisbanes.haze:haze:1.7.3` (dipakai di `NavigationBar.kt`, `MainAppContent.kt`, `MainTabsDestination.kt`).
- **Networking, Backend & Parsing:** `ktor-client-okhttp` / `ktor-client-darwin` (`3.4.1`), `kotlinx-serialization-json` (`1.10.0`), `supabase-*` (`3.4.1`), `ksoup` (`0.2.6`, HTML parsing pada flavor `full`), `quickjs-kt` (eksekusi JS plugin pada flavor `full`), `kermit` (`2.0.5`, logging), `sentry-android` (`8.47.0`).
- **Media Playback (jangan dimodifikasi sesuai Out-of-Scope):** Android Media3 ExoPlayer (`1.8.0`), `mpv-android-lib` (`0.2.2`), `nuvio-libass-release.aar`, `sherpa-onnx` (`1.13.8`), `NuvioEngine.xcframework` (iOS full).
- **Batasan Penting:** Flavor `playstore` / `appstore` menonaktifkan `quickjs-kt` dan `ksoup` (`AppFeaturePolicy.pluginsEnabled == false`); fitur apapun yang ingin berjalan di kedua distribusi harus berada di `commonMain` tanpa bergantung pada QuickJS.

### 13. Sistem yang Berpotensi Digunakan Kembali
Komponen dan infrastruktur Nuvio yang dapat langsung dipakai ulang untuk **Tokusatsu** dan **`Shorts`**:
1. **Image Pipeline (`App.kt`, `coil3`):** `SingletonImageLoader` dengan disk/memory cache, `SvgDecoder`, dan `KtorNetworkFetcherFactory`.
2. **UI Cards & Grids:** `NuvioPosterCard` (`core/ui/ShelfComponents.kt`), `HomePosterCard` (`features/home/components/HomePosterCard.kt`), `PosterGridRow` (`features/home/components/PosterGrid.kt`), `NuvioShelfSection`.
3. **4 UI State Primitives:** `SkeletonBlock` / `SkeletonPoster` / `SkeletonPosterRow` (`core/ui/Skeleton.kt`), `HomeEmptyStateCard` (`features/home/components/HomeStateCards.kt`), `NuvioNetworkOfflineCard` (`core/ui/NetworkOfflineCard.kt`), `NuvioLoadingIndicator` (`core/ui/LoadingIndicator.kt`).
4. **Screen Chrome & Navigation:** `NuvioScreen`, `NuvioScreenHeader`, `NuvioInputField`, `NuvioDropdownChip`, `ScreenActivityEffect`, `NuvioNavigator`, `RootTabHost`.
5. **Networking & Addon Infrastructure:** `httpGetText` / `fetchAddonResponseText`, `SearchRepository` pipeline, `MetaPreview` model, `DetailRoute` (untuk membuka item hasil pencarian Tokusatsu atau item `Shorts` jika kompatibel dengan kontrak detail/meta).

---

## 3. Inventaris Referensi Branding vs. Referensi Teknis

### A. Target Rebranding (`Nuvio` -> `NimeWave`)
1. **Nama Aplikasi & Manifest OS:**
   - `composeApp/src/androidMain/res/values/strings.xml` baris 2 (`<string name="app_name">Nuvio</string>`)
   - `androidApp/src/debug/res/values/strings.xml` baris 3 (`Nuvio Debug`)
   - `androidApp/src/benchmark/res/values/strings.xml` baris 3 (`Nuvio Benchmark`)
   - `iosApp/Configuration/Config.xcconfig` baris 5 (`PRODUCT_NAME=Nuvio`)
   - `iosApp/iosApp/Info.plist` baris 55 (`NSLocalNetworkUsageDescription`: `"Nuvio connects to media servers on your local network."`)
2. **String UI & Localization (`composeApp/src/commonMain/composeResources/`):**
   - `values/strings.xml`: baris `8, 50, 52, 57, 63, 170, 543, 550, 589, 593, 595, 597, 599, 601, 603, 605, 607, 619, 689, 882, 913, 1037, 1040, 1041, 1042, 1048, 1382, 1383, 1387, 1390, 1431, 1433, 1441, 1443, 1445, 1447, 1449, 1453, 1455, 1457, 1628, 1809, 1823` (`app_brand_name`), `1827, 2310, 2421` — serta seluruh terjemahan di 31 folder `values-*` lainnya (plus file `strings_*.xml` lain bila menyebut `Nuvio`).
   - Hardcoded fallback UI strings di Kotlin:
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/core/i18n/LocalizedUiText.kt` baris 189 (`"Nuvio is playing in Picture in Picture mode"`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/library/LibraryRepository.kt` baris 764 (`DEFAULT_LOCAL_LIBRARY_TAB_TITLE = "Nuvio Library"`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/party/PartyRepository.kt` baris 695 (`DEFAULT_NAME = "Nuvio"`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings/TrackingProviderCards.kt` baris 127 (`NUVIO("Nuvio")`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/usenet/StreamRankingEditing.kt` baris 171–172 (`"This is not a Nuvio sorting profile"`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/updater/AppUpdater.kt` baris 292, 301 (`"Nuvio 9.9.9"`, `"Nuvio-debug-preview.apk"`)
     - `composeApp/src/commonMain/kotlin/com/nuvio/app/features/servers/mediabrowser/MediaBrowserClient.kt` baris 85, `MediaBrowserProvider.kt` baris 595, `PlexClient.kt` baris 96, `SiloClient.kt` baris 47 & 53 (identitas nama aplikasi yang terlihat di dashboard Media Server pengguna — perlu dievaluasi, aman diganti ke `NimeWave`).
3. **Aset Visual Icon, Splash & Wordmark:**
   - Android icons: `composeApp/src/androidMain/res/mipmap-*` (`ic_launcher*`), `drawable-nodpi/ic_splash_logo*.webp`, `values/colors.xml` (`#0D0D0D` -> `#0B0D12`), `values-v31/themes.xml` & `values/themes.xml`.
   - iOS icons & launch color: `iosApp/iosApp/Assets.xcassets/AppIcon*.appiconset/*`, `LaunchBackground.colorset/Contents.json`.
   - In-app branding drawables: `composeApp/src/commonMain/composeResources/drawable/app_icon_*.png` dan `app_logo_wordmark*.png` (dipakai `AppBrandWordmark.kt` di `LaunchScreen.kt` dan footer `AboutSettingsPage.kt`).
4. **Build / Metadata Lainnya (Evaluasi + ADR sebelum ubah):**
   - `settings.gradle.kts` (`rootProject.name = "Nuvio"`), `androidApp/build.gradle.kts` (`applicationId = "com.nuvio.app"`), `iosApp/Configuration/Config.xcconfig` (`PRODUCT_BUNDLE_IDENTIFIER`), `composeApp/build.gradle.kts` (`iosFrameworkBundleId`), `AndroidManifest.xml` & `Info.plist` URL scheme (`nuvio://` di `AppUrlBridge.kt` / `InfusePlayback.kt` / `TraktConfig` / `SimklConfig`).

### B. Referensi Teknis Dilindungi (Jangan Diubah Sembarangan)
- **Package & Simbol Kotlin Internal:** `package com.nuvio.app.*`, `NuvioApplication`, `NuvioTheme`, `NuvioTokens`, `NuvioScreen`, `NuvioPosterCard`, `NuvioNavigator`, `NuvioAppTab`, `NuvioComposeHost` — mengubah massal berisiko memutus import, cinterop Swift/Objective-C (`AppKt`, `MainViewControllerKt`), ProGuard rules (`composeApp/proguard-rules.pro`), baseline profiles (`baseline-prof.txt`), dan ratusan unit/UI test.
- **Storage Keys & SharedPreferences:** Seluruh nama `SharedPreferences` (`nuvio_addons`, `nuvio_library`, `nuvio_theme_settings`, `nuvio_auth`, dll. di `PlatformLocalAccountDataCleaner.android.kt`) dan key `NSUserDefaults` (`PlatformLocalAccountDataCleaner.ios.kt`) serta tabel Supabase (`addons`, RPC `sync_push_addons`). Mengubahnya tanpa migrasi akan menghapus data pengguna atau memutus `LocalAccountDataCleaner`.
- **Protokol & Endpoint Backend/Upstream:**
  - `ServerDiscovery.kt` (`/.well-known/nuvio`, `payload.service == "nuvio"`, `https://api.nuvio.tv`), `SupabaseEndpointConfig.kt` (`?nuvio_realtime=1`), `AsrModelFiles.kt` (`https://github.com/NuvioMedia/speech-models/...`), `composeApp/libs/nuvio-libass-release.aar`, `libnuvio_usenet.so`, `quickjs-kt-android-1.0.5-nuvio.aar`, `nuvioengine.def`.
  - Deep link callback auth (`nuvio://auth/trakt`, `nuvio://auth/simkl`, `nuvio://external-player/infuse/...`) dan `stremio://` scheme untuk kompatibilitas addon.
- **Atribusi & Lisensi Upstream GPL v3.0:** `LICENSE`, `LicensesAttributionsPage.kt` (`https://github.com/NuvioMedia/NuvioMobile`, `nuvio-usenet-engine`), serta link `nuvio.tv` pada halaman legal/kebijakan/FAQ upstream sampai diganti domain resmi NimeWave (perlu dicatat di ADR).

---

## 4. Matriks Klasifikasi 5 Kategori

| Kebutuhan NimeWave | Kategori (1–5) | Lokasi Terkait | Rencana Aksi / Keterbatasan |
|---|---|---|---|
| **Rebranding & App Icon** | **2. Perlu Dimodifikasi** | `strings.xml` (32 locale), `AndroidManifest.xml`, `Info.plist`, `Config.xcconfig`, `mipmap-*`, `AppIcon.appiconset`, `app_icon_*.png`, `app_logo_wordmark*.png`, `colors.xml`, `LaunchBackground.colorset` | Ganti seluruh string user-facing `Nuvio` -> `NimeWave`, pasang aset resmi `appicon.jpg` (`2048x2048`) ke seluruh target icon Android & iOS, update splash background ke `#0B0D12`. Keputusan `applicationId` / `bundleId` / URL scheme dicatat di ADR. |
| **Design System (Dark + Orange)** | **2. Perlu Dimodifikasi** | `core/ui/Theme.kt`, `Tokens.kt`, `ThemeColors.kt`, `AppTheme.kt`, `ThemeSettingsRepository.kt`, `SearchScreen.kt`, `NavigationBar.kt` | Fondasi dark theme & token system sudah ada (`NuvioTokens`, `NuvioThemeTokens`), namun default aktif adalah `AppTheme.WHITE` dengan background `#0D0D0D` dan token belum memetakan 12 kategori NimeWave (`#0B0D12`, `#11141C`, `#161A24`, `#1E2433`, `#FF6B1A`, `#FFB347`, scrim/translucent bar). Modifikasi sistem token & jadikan tema NimeWave Dark+Orange sebagai default. |
| **Pencarian Anime & Film** | **1. Sudah Tersedia** *(dengan catatan provider)* | `features/search/SearchScreen.kt`, `SearchRepository.kt`, `CatalogData.kt`, `AddonRepository.kt`, `ServerCatalog.kt`, `LocalizedUiText.kt` | Jalur pencarian bawaan sudah mengirim query ke seluruh catalog addon Stremio yang punya extra `search` (termasuk `movie`, `series`, `anime`, `tv`) serta `ServerCatalog` (`MOVIE`, `SERIES`). Hanya tampilannya yang perlu disesuaikan ke Design System NimeWave. Catatan: hasil nyata bergantung pada addon yang terpasang oleh pengguna. |
| **Dukungan & Pencarian Tokusatsu** | **4. Butuh Integrasi Tambahan** *(atau **5** jika tanpa addon eksternal)* | `features/search/SearchRepository.kt`, `SearchDiscoverContent.kt`, `core/i18n/LocalizedUiText.kt`, `features/addons/AddonRepository.kt` | Jalur pencarian Nuvio tidak memblokir tipe konten Tokusatsu jika addon terpasang mengembalikan hasil untuk query seperti *Kamen Rider* / *Ultraman* / *Super Sentai*. Namun, belum ada addon/provider katalog Tokusatsu bawaan di repo, dan label/sort tipe `"tokusatsu"` belum dikenali di `localizedMediaTypeLabel` / `typeSortKey` / `displayTypeLabel`. Perlu perluasan normalisasi metadata/tipe + dokumentasi titik integrasi addon/provider tanpa mock data. |
| **Menu & Katalog Shorts** | **3. Belum Tersedia** (UI & Contract) + **5. Belum Memungkinkan** (Sumber Data Aktual) | `AppScreenTab.kt`, `MainTabsDestination.kt`, `AppShellComponents.kt`, `MainAppContent.kt`, `navigation/Routes.kt`, `iosApp/iosApp/ContentView.swift` | Tidak ada fitur, UI, model, maupun provider/API *short drama* di repo Nuvio. UI `ShortsScreen` + navigation entry (`Shorts`) + isolated store/repository contract (`ShortsRepository` / `ShortsProvider`) dapat dibangun di atas arsitektur Nuvio (Kategori 3), namun karena tidak ada sumber data/API *short drama* di repo, modul ini harus menampilkan *provider-unavailable / empty state* yang jujur tanpa data palsu (Kategori 5 untuk data aktual). |

---

## 5. Keterbatasan Aktual & Risiko

1. **Tidak Ada Provider / API Bawaan untuk `Shorts` (Short Drama):**
   - Audit seluruh `composeApp/src/` memastikan tidak ada modul, endpoint, parser, maupun plugin untuk *short drama*. Sesuai aturan anti-halusinasi dan anti-mock (`00-MASTER-INSTRUCTIONS.md` & `04-CONTENT-SEARCH-AND-SHORTS-SPEC.md`), halaman `Shorts` wajib dipisahkan antara UI Layer dan Data Contract (`ShortsProvider` / `ShortsRepository`) dengan *empty/unavailable state* yang jelas, **bukan** daftar *short drama* hardcoded.
2. **Tidak Ada Provider Bawaan Khusus Tokusatsu:**
   - Nuvio adalah *bring-your-own-sources* client (berbasis addon Stremio / Media Server). Repository tidak menyertakan URL addon default atau API scraper Tokusatsu bawaan. Jika belum ada addon yang terpasang atau tidak ada addon yang mengindeks Tokusatsu, pencarian tidak akan mengembalikan konten Tokusatsu secara otomatis; titik integrasi berada di `AddonRepository` / `SearchRepository` / `CatalogData`.
3. **TMDB API Key Kosong secara Default:**
   - `TmdbConfig.API_KEY` dihasilkan saat build dari `local.properties` / environment variable `TMDB_API_KEY` (`composeApp/build.gradle.kts` baris 52, 96, 332), dan `TmdbSettings.enabled` default-nya `false` (`TmdbSettings.kt` baris 4–5). Fitur metadata TMDB bergantung pada konfigurasi API key pengguna/build.
4. **Dual-Path Navigasi iOS (`ContentView.swift` vs `MainTabsDestination.kt`):**
   - Menambah tab `Shorts` hanya di Kotlin (`AppScreenTab`, `MainTabsDestination`) berisiko tidak sinkron pada iOS jika mode `useNativeNavigation` aktif di `iosApp/iosApp/ContentView.swift` (`NuvioAppTab`, `AppNavigationCoordinator`). Perubahan tab wajib memperhatikan kedua sisi (atau didokumentasikan di ADR), dan build/verifikasi iOS membutuhkan macOS + Xcode.
5. **Risiko Perubahan `applicationId`, `bundleId`, dan URL Scheme:**
   - Mengubah `com.nuvio.app` / `com.nuvio.media` dan scheme `nuvio://` berdampak pada callback auth (`TraktConfig`, `SimklConfig`), Watch Party deep links (`https://nuvio.tv/party/`), Android `FileProvider` authority, iOS `DownloadsWidgetExtension` group/bundle ID, serta signing keystore. Keputusan ini harus dievaluasi hati-hati dan dicatat dalam ADR sebelum dieksekusi di Fase 2.
6. **Ketidaksesuaian Lokasi `nimewave-dev-kit/`:**
   - Prompt merujuk ke `nimewave-dev-kit/` di dalam workspace, namun folder tersebut saat ini berada di `C:\Users\ACER\Downloads\nimewave-dev-kit\nimewave-dev-kit\`. Pada Fase 2, aset `appicon.jpg` harus diambil dari lokasi tersebut (atau disalin oleh pemilik project ke root workspace sesuai panduan setup).
