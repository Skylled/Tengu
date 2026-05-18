# Tengu

A native Android app for editing markdown notes that live in a git repository.
Tengu clones repos over HTTPS, renders markdown to a styled preview, exposes the
full repo file tree, and auto-commits every save. Git is the source of truth.

## Status

v1 implementation of [`tengu-spec.md`](tengu-spec.md). Single-module app,
package `dev.skylled.tengu`.

## Building

The project uses Gradle with the Kotlin DSL and a version catalog
(`gradle/libs.versions.toml`).

- **Android Studio** (Ladybug or newer): open the project folder. Studio
  generates the Gradle wrapper on first sync.
- **Command line:** the wrapper JAR is not committed. Generate it once with a
  local Gradle 8.10+ install:

  ```sh
  gradle wrapper --gradle-version 8.10.2
  ./gradlew assembleDebug
  ```

Requirements: JDK 17, Android SDK with API 35 installed. Min SDK is 28
(Android 9).

## Running the tests

```sh
./gradlew test                 # JVM unit tests (URL parsing, paths, file system, git contract)
./gradlew connectedAndroidTest # instrumented: registry + encrypted PAT round trip
```

The instrumented `RegistryPatRoundTripTest` is the data-layer check the spec
asks for before any git code: register a repo, store its PAT, read both back,
confirm removal wipes both.

## Architecture

```
data/
  local/      Room — Repo entity, RepoDao, TenguDatabase (the registry only)
  registry/   RepoRegistry — registry CRUD
  secrets/    PatStore — PATs in EncryptedSharedPreferences
  settings/   SettingsStore — author identity + theme (SharedPreferences)
  files/      RepoStorage, RepoFileSystem, FileType — working-tree filesystem
  RepoRepository — domain coordinator across all of the above + git
git/
  GitService (interface) + JGitService (JGit impl) + FakeGitService (tests)
  SyncResult — sealed result type; AndroidSystemReader — JGit-on-Android fix
ui/
  repolist / addrepo / browser / editor / viewer / settings — screen + ViewModel
  navigation / theme / markdown / common
di/  Hilt modules
```

Layering: ViewModels → `RepoRepository` / `RepoFileSystem` → `GitService` +
Room + `PatStore`. All git work runs on `Dispatchers.IO`, wrapped in
`runCatching`, and is surfaced to the UI through the sealed `SyncResult` type.
Raw JGit exceptions go to Timber (debug builds only) and never to the UI.

## Storage model — important

All repos live in **app-private internal storage**
(`context.filesDir/repos/<repo-uuid>/`), each a full working tree including
`.git`. Consequences:

- Other apps cannot read repo files. **Git is the only export path.**
- **Uninstalling Tengu deletes every local clone.** Push your work first.
- Cloud backup is disabled (`allowBackup="false"`) so working copies and the
  encrypted PAT never leave the device.

PATs are stored in `EncryptedSharedPreferences`, keyed `pat_<repo-uuid>`, read
on demand for each git operation and never written to the Room DB or to logs.

## Notable v1 decisions

- **Editor surface** uses `AndroidView { EditText }` rather than a Compose
  `BasicTextField`. Markwon Editor highlights through an `Editable`/`TextWatcher`
  that pairs naturally with `EditText`; this is the spec-sanctioned fallback
  (dev-note 4) and is flagged in `MarkdownEditText.kt`.
- **Merge conflicts** are punted: a non-fast-forward pull aborts cleanly with a
  message pointing the user at another git client.
- **Syntax highlighting** in the preview is not wired — it needs a Prism4j
  grammar bundler. Fenced code still renders monospace. See `MarkwonFactory.kt`.
- JGit on Android: `AndroidSystemReader` is installed at startup so JGit does
  not probe `/etc/gitconfig` or shell out (a known clone-crash cause). If you
  hit `NoSuchAlgorithmException`-style errors on a device, add BouncyCastle.

See `tengu-spec.md` for the full out-of-scope list (SSH, branch switching,
rename/move/delete UI, diff viewer, search, background sync, …).

## Testing on a device

Test against a real GitHub repo early — e.g.
`https://github.com/skylled/skylled-web` — with a fine-grained PAT that has
repo contents read/write.
