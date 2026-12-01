# My Stream

**My Stream** is a native Android extension-based media client built with **Kotlin**, **Jetpack Compose**, **Room**, and **AndroidX Media3 ExoPlayer**.

It is designed so you can maintain and build the APK **100% for free from an Android phone** using GitHub and GitHub Actions.

---

## Features

- **5-Tab Bottom Navigation:** **Home**, **Search**, **Library**, **Downloads**, and **Settings** with quick access to **এক্সটেনশনসমূহ (Extensions & Repos)**.
- **Pre-Populated Demo Sources & Source Switcher:** Out-of-the-box sample repositories (`My Stream Demo Repo` and `Anime & Open Commons Repo`) featuring **Demo Catalog**, **4K HDHUB (Demo)**, **UHDmovies (Demo)**, **AniVortex (Demo)**, and **Open Cinema Archive (Demo)** so content is ready immediately.
- **Category Filter Pills:** Filter Home and Search by **All**, **মুভিসমূহ** (Movies), **টিভি সিরিজ** (TV Series), **এনিমে** (Anime), and **এশিয়ান নাটক** (Asian Drama).
- **Extensions & Repositories Manager (`এক্সটেনশনসমূহ`):** Add repositories by HTTPS URL or shortcodes (`mystream-demo`, `3737`, `drama-demo`), view extension size badges (e.g., `166 KB`, `218 KB`), toggle or delete extensions, and store 37+ repositories persistently in Room.
- **Safe Compatibility Layer:** Validates API versions, enforces HTTPS, and blocks arbitrary downloaded executable binaries (`.cs3`, `.dex`, `.jar`, `.apk`, `.so`).
- **Instant Global Search:** Debounced search across enabled providers with category filtering, recent search history (individual remove & Clear All), and per-provider error isolation.
- **Offline Downloads & Media3 ExoPlayer:** Download MP4 streams directly to app-private storage via the **Downloads** tab or stream MP4, HLS (`.m3u8`), and DASH (`.mpd`) with fullscreen toggle, audio/subtitle track selector, and retry handling.
- **Library & Customization:** Persisted favorites, continue watching progress, watch history, dark/light theme, and accent color presets.

---

## How to Build an APK from Your Android Phone (Free via GitHub Actions)

1. **Create a GitHub Repository:**
   - Open GitHub in your mobile browser (or GitHub Mobile app) and create a new repository (public or private).
2. **Upload This Project:**
   - Upload all project files (including `.github/workflows/build-apk.yml`, `app/`, `gradle/`, `build.gradle.kts`, `settings.gradle.kts`) to the `main` branch.
3. **Run the Build:**
   - Go to the **Actions** tab in your GitHub repository.
   - Select **Build My Stream Debug APK** (it runs automatically on push, or tap **Run workflow**).
4. **Download & Install the APK:**
   - Once the workflow finishes with a green checkmark, scroll down to **Artifacts** and tap **my-stream-debug-apk**.
   - Unzip the downloaded archive on your phone and tap `app-debug.apk` to install.

---

## Testing the App on Your Phone

1. Launch **My Stream** — **My Stream Demo Repo** and **Anime & Open Commons Repo** are pre-loaded out of the box with playable Creative Commons sample titles.
2. Switch sources directly on **Home** (**All Sources**, **Demo Catalog**, **4K HDHUB (Demo)**, **UHDmovies (Demo)**, **AniVortex (Demo)**) and filter using **All**, **মুভিসমূহ**, **টিভি সিরিজ**, **এনিমে**, and **এশিয়ান নাটক**.
3. Tap **Extensions** (top-right on Home or in **Settings**) to toggle extensions, inspect file size badges, or add `drama-demo` / any compatible HTTPS repository JSON.
4. Open any title to stream in the **Media3 ExoPlayer**, save to **Downloads** for offline playback, or verify **Search** history, **Favorites**, and **Continue Watching** persist across restarts.

---

## Extension API & Hosting Your Own Repository

See [`docs/PROVIDER_API.md`](docs/PROVIDER_API.md) and the JSON templates under [`docs/examples/`](docs/examples/).
