# My Stream Extension API & Compatibility Specification

My Stream separates **host UI / Media3 playback** from **structured media providers**. Providers return pure Kotlin data models (`HomeFeed`, `MediaSummary`, `MediaDetails`, `Episode`, `StreamSource`), never UI views or executable binaries.

---

## 1. Provider Kotlin Interface (`MyStreamProvider`)

Located at `app/src/main/java/com/example/provider/MyStreamExtensionApi.kt`:

- `getCategories(): Result<List<Category>>`
- `getHomeContent(category: String? = null): Result<HomeFeed>`
- `search(query: String): Result<List<MediaSummary>>`
- `getMovieDetails(mediaId: String): Result<MediaDetails>`
- `getEpisodes(seriesId: String): Result<List<Episode>>`
- `getStreamSources(mediaId: String, episodeId: String? = null): Result<List<StreamSource>>`

### Core Data Models
- `Movie` / `Series` / `MediaSummary`
- `Episode`
- `Genre`
- `StreamSource` & `SubtitleTrack`
- `ProviderManifest`
- `RepositoryManifest`

---

## 2. Security & Compatibility Model

My Stream uses a **safe declarative plugin model**:

1. **HTTPS Required:** Repository indexes, JSON feeds, and video streams must use `https://`.
2. **No Untrusted Binary Execution:** External `.cs3`, `.dex`, `.jar`, `.apk`, and `.so` files are **never downloaded or executed**. If a repository index references a `.cs3` binary (e.g. a CloudStream-format `plugins.json` entry), `ProviderCompatibility` inspects its metadata safely and marks it `UNSUPPORTED_BINARY_FORMAT` (`UNTRUSTED_BINARY_BLOCKED`).
3. **API Versioning:** Manifests specify `apiVersion` (currently `1`, supported `1..2`). Unsupported versions are rejected cleanly.
4. **Payload Limits & Timeouts:** Manifest and feed requests use strict OkHttp timeouts (12s connect / 15s read) and a 5 MB payload cap.
5. **Legal Content Only:** Providers must only connect to legally authorized sources. My Stream does not bypass DRM, paywalls, or copyright controls.

---

## 3. Hosting a Compatible Repository (`repo.json`)

You can host static JSON files for free on **GitHub Pages** or **GitHub Raw** (`https://raw.githubusercontent.com/...`).

See:
- `docs/examples/sample-repository.json`
- `docs/examples/sample-feed.json`
