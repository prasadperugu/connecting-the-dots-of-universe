# Connecting The Dots Of Universe

An offline-first, 3-tab Android app built with **Kotlin**, **Jetpack Compose**, and modern Android architecture — designed as a real-world implementation of Mobile System Design principles (layered architecture, Single Source of Truth, optimistic writes, cursor pagination, and resilient offline sync).

---

## Features

- **Cosmos Feed (Tab 1):** Live space news via Spaceflight News API v4 with category filtering (`All`, `NASA`, `Webb`, `Missions`), featured hero card, cursor-based infinite scrolling, shimmer loading skeletons, and offline fallback.
- **Prasad's Desk (Tab 2):** Live Medium stories from [`@prasadperugu`](https://medium.com/@prasadperugu) via RSS with an in-app HTML reader and persistent bookmarking.
- **Constellation Studio (Tab 3):** Interactive Compose `Canvas` supporting **Freehand sketching**, **Connect Dots** star maps, and **Notes** with 5 cosmic colors, Undo/Redo, and auto-clearing Save to Room.
- **Favorites Vault:** Unified Room-backed saved hub aggregating bookmarked **Space articles**, **Author stories**, and **Canvas sketches** — protected from cache eviction.
- **Smart Predictive Back (`NavigationEvent`):** Unsaved draft prompts on Studio (both Back gesture and tab switches), non-Cosmos tabs return to Cosmos before exiting.
- **Custom Interstellar "STAY" Adaptive Icon:** Vector adaptive launcher icon inspired by the Morse code (`• • • / — / • — / — • — —`) connected as a constellation, with Android 13+ monochrome themed icon support.

---

## Architecture & Tech Stack (`f-v1-androidLibraries`)

| Layer | Technology |
|---|---|
| **UI & Theme** | Jetpack Compose, Material 3 (Deep Cosmic Editorial), Edge-to-Edge, Shimmer skeletons |
| **Navigation & Back** | Type-safe Navigation Compose (`@Serializable` routes) + `androidx.navigationevent.compose` |
| **DI** | Hilt (`@HiltAndroidApp`, `@HiltViewModel`, `@Binds`, `@Provides`, custom Qualifiers) |
| **Networking** | Retrofit 3 + OkHttp 5 + `kotlinx.serialization` (host-scoped `AuthInterceptor`, single-flight 401 `TokenRefreshAuthenticator`, separate non-auth `ImageOkHttpClient` for Coil & Medium RSS) |
| **Local Storage (SSOT)** | Room (`posts`, `user_interactions`, `author_articles`, `canvas_notes`) + DataStore Preferences |
| **Offline Sync** | Optimistic updates + ordered `autoGenerate` FIFO queue + exponential backoff via WorkManager (`@HiltWorker`) |
| **Cache Eviction** | Hybrid 15-day TTL, 50-post minimum retention floor, and LRU via `last_viewed_at` |
| **Rich Content** | Memoized native HTML-to-`AnnotatedString` renderer with XSS sanitization + HTML toolbar editor |
| **Testing** | JUnit, `kotlinx-coroutines-test`, OkHttp `MockWebServer` (`mockwebserver3`) |

---

## Branch Comparison

This repository preserves both architecture stages for learning and comparison:

- **`f-v1`** — Manual Dependency Injection (`AppContainer` pattern), `HttpURLConnection`, raw `SQLiteOpenHelper`
- **`f-v1-androidLibraries`** — Full standard Android library stack (**Hilt, Retrofit, OkHttp, Room, DataStore, WorkManager, Navigation Compose, NavigationEvent, MockWebServer**)

---

## Build & Run

```bash
# Run all unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

> Minimum SDK: **26** · Compile/Target SDK: **37** · Java: **11**

---

## Author

**Prasad Perugu** — Senior Android Engineer  
[LinkedIn](https://www.linkedin.com/in/prasadperugu) · [Medium](https://medium.com/@prasadperugu) · [GitHub](https://github.com/prasadperugu)
