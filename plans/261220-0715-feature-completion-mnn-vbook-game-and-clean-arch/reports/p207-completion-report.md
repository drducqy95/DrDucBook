# Milestone P207 Completion Report

- **Date:** 2026-12-20
- **Commits:** `662d298` (refactor), `9d3bcef` (CI host native cache fix)
- **CI Run:** https://github.com/drducqy95/DrDucBook/actions/runs/50618354389 (green)
- **Release:** [DrDucBook v1.0.62](https://github.com/drducqy95/DrDucBook/releases/tag/v1.0.62)

## Delivered Scope

1. **Immutable `*UiState` Ratchet (`0` raw collections):**
   - Converted 55 raw `List`/`Set`/`Map` properties across 21 `@Stable *UiState` classes to `kotlinx.collections.immutable.*`.
   - Added `composeUiStateClassesUseImmutableCollections()` ratchet to `app/src/test/java/io/legado/app/architecture/CleanArchitectureBoundaryTest.kt`.
2. **Room Summary Projections (Room stays at `version = 116`):**
   - Added lightweight projections across 6 DAOs: `RssSourceDao` (`RssSourceContextRow`), `SourceCheckDao` (`SourceCheckRunCleanupRow`), `BookChapterDao` (`BookChapterSummary`, `getVolumeIndices`), `AiArtifactDao` (`AiArtifactSummary`), `AiChatDao` (`AiChatConversationSummary`, `AiChatMessageSummary`), and `AiCustomToolDao` (`AiCustomToolVersionSummary`, `getLatestVersionCreatedAt`).
   - Wired 4 list/cleanup callers to summary queries: `SourceDomainIndexRepository`, `SourceCheckRepository.cleanup`, `TocViewModel.collapseAllVolumes`, and `CustomAgentToolRepository.createDraft`.
3. **Compose `ViewModel()` Migration:**
   - Migrated 8 Compose ViewModels from `BaseViewModel(Application)` to `ViewModel()`: `AboutViewModel`, `ImportBookViewModel`, `ChangeCoverViewModel`, `RssArticlesViewModel`, `RssSortViewModel`, `RssFavoritesViewModel`, `ReadRssViewModel`, and `RuleSubViewModel`.
   - Replaced `execute {}` with `viewModelScope.launch` + `withContext(Dispatchers.IO)` and explicit `CancellationException` rethrow.
4. **Navigation 3 (`MainNavGraph`) Folding:**
   - Registered `MainRouteAllBookmark`, `MainRouteTxtTocRule`, `MainRouteDictRule`, `ReplaceRuleRoute`, `ReplaceEditRoute`, `MainRouteRssSource`, and `MainRouteBookStoryMemory` in `MainNavGraph.kt`.
   - Routed `MyScreen`, `RssScreen`, and `BookInfoRouteScreen` through Navigation 3 while retaining thin `BaseComposeActivity` shims for external/legacy/result-returning callers (`KindleSendActivity`, `DictActivity`, `TocActivity`, `BookInfoEditActivity`, `TxtTocRulePreviewActivity`, plus fallbacks).
5. **CI Host Native Library Cache Fix (`9d3bcef`):**
   - Run `#50617283850` hit cache for both `native-runtimes` and `drduc-rust`, passing 1,801/1,802 unit tests; the sole failure (`QuickTranslationRustParityTest.kt:46`) was caused by `Cache DrDuc Rust native core` omitting `native/drduc-rust/target/release/libdrduc_native.so`.
   - Added the host `.so` path and bumped cache key to `drduc-rust-core-v2-...` (logged as `ERR_206_CI_DRDUC_RUST_CACHE_MISSING_HOST_SO` in `all_global_errors.jsonl`).

## Verification Results

### Local (`task-2417` — `BUILD SUCCESSFUL in 6m 20s`)
- `CleanArchitectureBoundaryTest`: 4/4 passed
- `CompatibilityCorpusTest`: 6/6 passed
- `DatabaseMigrationIntegrityTest`: 3/3 passed
- `SourceCheckRepositoryTest`: 4/4 passed
- `SourceDomainIndexTest`: 7/7 passed
- `MainNavigatorTest`: 12/12 passed
- Total targeted: **36/36 passed**
- Secret scan (`task-2397`): `5 allow-listed finding(s), 0 unapproved finding(s)`

### Linux CI (`#50618354389` — `9d3bcef`)
- `prepare`: success (13s)
- `build (release)`: success (42m46s) — `native-runtimes` cache hit
- `create_release`: success (55s)
- Rust 3-ABI alignment: `Summary: checked=2, warnings=0, failures=0`
- Secret Scan: `Secret scan passed: 5 allow-listed finding(s), 0 unapproved finding(s).`
- Native Core + App Unit Tests (`-PrequireNativeParity=true`): **PASS**
- 16 KB ELF Alignment: `Summary: checked=106, warnings=10, failures=0`

### Published Assets (`DrDucBook v1.0.62`)
- `drducbook-1.0.62-arm64-v8a.apk`: `113,242,872` bytes
- `drducbook-1.0.62-x86_64.apk`: `122,576,651` bytes
- `drducbook-1.0.62-universal.apk`: `182,402,053` bytes

## Deferred to P208
- Cohesive delegate extraction from `ReadBookViewModel.kt` (9,206 lines), `QuickTranslationRepository.kt` (5,656 lines), and `AiToolRepository.kt` (4,174 lines) with characterization tests.
- Optional retirement of legacy `BaseComposeActivity` compatibility shims once remaining View-based callers migrate.
