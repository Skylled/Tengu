# Onboarding — Tengu

Tengu is a single-module Android app (`dev.skylled.tengu`) for editing markdown
notes stored in git repositories. This is the developer orientation; see
`README.md` for build steps and `tengu-spec.md` for the full product spec.

## Mental model

Three independent stores, deliberately kept separate:

1. **Room (`registry.db`)** — the repo *registry* only: id, display name,
   remote URL, default branch, username, timestamps. Nothing else.
2. **Filesystem (`filesDir/repos/<uuid>/`)** — the actual cloned working trees,
   one directory per repo, each with its own `.git`. The directory name is a
   UUID generated at clone time so two repos can share a display name.
3. **EncryptedSharedPreferences** — the personal access tokens, keyed
   `pat_<uuid>`. Never logged, never in Room.

`RepoRepository` is the one place that coordinates all three (and the git
service). If a change touches more than one store, it belongs there.

## Where things live

- `git/GitService` is an interface — `JGitService` is the real thing,
  `FakeGitService` (test source) is the stub. New git capability: add to the
  interface, implement in both.
- Every git call returns `SyncResult<T>` — `Success`, `AuthFailed`,
  `NetworkError`, `MergeConflict`, `Failure`. The UI never sees a JGit
  exception; translation happens in `JGitService.classify`.
- Each screen is `<Name>Screen.kt` + `<Name>ViewModel.kt` under `ui/<name>/`.
  ViewModels read navigation args from `SavedStateHandle`.

## Gotchas worth knowing before you touch things

- **Storage is sandboxed.** Repos sit in app-private internal storage. Other
  apps cannot open them, and **uninstalling the app wipes every local clone** —
  git push is the only export path. This is an accepted v1 tradeoff; surface it
  to users, don't try to "fix" it by moving to external storage.
- **JGit on Android is fussy.** `AndroidSystemReader` is installed in
  `TenguApplication.onCreate()` so JGit doesn't probe host git config or shell
  out. Don't remove it. Crypto errors on-device → add BouncyCastle.
- **The editor uses an `EditText`, not Compose text.** Markwon Editor needs an
  `Editable`. The buffer survives process death via `SavedStateHandle` in
  `EditorViewModel`. Toolbar formatting mutates the `EditText` directly
  (`MarkdownActions`).
- **Auto-commit on save.** Saving writes the file then `git add` + `git commit`.
  Push is always explicit. One commit per save, no squashing.
- **Merge conflicts are punted.** A divergent pull aborts with a message; there
  is no resolution UI in v1.

## First task suggestion

Run `./gradlew test` and the instrumented `RegistryPatRoundTripTest`, then clone
a real repo on a device to see the full path: clone → browse → edit → save →
commit → push.
