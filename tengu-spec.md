# Tengu — Android Markdown + Git App

## Project goal

A native Android app for editing markdown notes that live in a git repository. The app handles multiple repos, syncs over HTTPS with personal access tokens, renders markdown to a styled preview, and exposes the full repo file tree (markdown editable, other files viewable). Internal app storage is the canonical location for working copies; git is the source of truth.

## Target platform

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3 Expressive)
- **Min SDK:** 28 (Android 9). Target latest stable.
- **Build:** Gradle with Kotlin DSL.
- **Package name:** `dev.skylled.tengu`
- **Single-module app** for v1. No feature modules.

## Tech stack

| Concern | Library | Rationale |
|---|---|---|
| Git | JGit (`org.eclipse.jgit:org.eclipse.jgit:6.10.x`) | Pure Java, runs on Android, mature HTTPS auth |
| Markdown render | Markwon (`io.noties.markwon:core` + `ext-tables`, `ext-strikethrough`, `ext-tasklist`, `linkify`, `image`, `syntax-highlight`) | Best-in-class Android markdown |
| Editor highlighting | Markwon Editor (`io.noties.markwon:editor`) | Inline highlighting that pairs cleanly with the renderer |
| Persistence | Room (for app metadata: repo list, settings) + filesystem (for repo contents) | Repos are files; only the registry needs a DB |
| Async | Kotlin coroutines + Flow | Standard |
| DI | Hilt | Standard for projects this size |
| Secrets | EncryptedSharedPreferences (Jetpack Security) | PAT/OAuth storage |
| Image loading | Coil | For media preview |

Defer: Compose Multiplatform, KMP, server components.

## Storage layout

All repos live under `context.filesDir/repos/<repo-id>/`, where `<repo-id>` is a UUID generated at clone time (avoids collisions when two repos share a name). The repo's display name is stored in the registry, not the directory name.

```
/data/data/dev.kyle.tengu/files/
  repos/
    <uuid-1>/      ← bare working tree, includes .git
    <uuid-2>/
  registry.db      ← Room DB
```

EncryptedSharedPreferences holds PATs keyed by repo UUID.

This is sandboxed, so the user can't open the files from another app. That's an accepted tradeoff — git is the export path. Document this in onboarding.

## Data model (Room)

```kotlin
@Entity
data class Repo(
  @PrimaryKey val id: String,        // UUID
  val displayName: String,
  val remoteUrl: String,             // https://github.com/user/repo.git
  val defaultBranch: String,         // resolved at clone time
  val username: String,              // for HTTPS basic auth
  val lastSyncAt: Long?,             // epoch ms, null until first sync
  val createdAt: Long
)
```

PATs are stored separately in EncryptedSharedPreferences, keyed `pat_<repo-id>`. Never write PATs to the Room DB or logs.

## Screens

### 1. Repo list (launcher screen)

- Vertical list of repos: display name, remote host (e.g. `github.com/user/repo`), last sync time ("synced 2h ago" / "never synced").
- FAB: **Add repository**.
- Tap a row → File browser for that repo.
- Long-press: context menu with **Sync now**, **Remove repository** (deletes local clone and registry entry, with confirmation; PAT also wiped).
- Empty state: short copy explaining the app + Add Repository button.

### 2. Add repository

Form fields:
- **Display name** (free text, defaults to the repo name parsed from URL)
- **Remote URL** (HTTPS only; reject `git@` / `ssh://` with an inline error pointing at "SSH support is coming")
- **Username**
- **Personal access token** (password field, with show/hide toggle)

Action: **Clone**. Shows a determinate progress UI driven by JGit's `ProgressMonitor`. On success, navigate to the file browser. On auth failure, surface a clear error ("Authentication failed. Check your username and token.") without dumping raw JGit exceptions.

### 3. File browser

- Standard tree navigation. Top app bar shows the current path relative to repo root.
- Breadcrumbs row below the app bar for quick parent navigation. Tappable segments.
- Folders sort first, then files, both alphabetical.
- File rows show name + small type badge (MD / TXT / IMG / etc.).
- Tapping a `.md` or `.markdown` file opens the editor.
- Tapping any other file opens a viewer (see below).
- FAB with two actions (use a small expanding FAB or a bottom sheet):
  - **New file** → name prompt → opens empty editor
  - **New folder** → name prompt → creates folder, refreshes list
- Top app bar overflow:
  - **Sync** (pull) — only available when the working tree is clean
  - **Repository status** — shows uncommitted changes count, ahead/behind counts, last sync time
  - **Push** — pushes any committed-but-unpushed commits
- Pull-to-refresh triggers Sync (pull).

### 4. Editor

Two modes, switchable via a top app bar toggle:
- **Edit** — `BasicTextField` with a custom `VisualTransformation` driven by Markwon Editor for inline highlighting (headings, bold/italic, code, links, blockquotes, lists).
- **Preview** — Markwon-rendered view, scrollable, with relative image links resolved against the file's directory.

On tablets (smallest width ≥ 600dp), show edit and preview side-by-side instead of toggling.

Editor toolbar (sticky above the keyboard):
- Bold, italic, code, link, H1/H2/H3 cycle, bullet list, numbered list, task list, blockquote
- Each button wraps the current selection or inserts a placeholder
- A separate "tab/indent" pair for list nesting
- Autoindent: pressing Enter inside a `- `, `* `, `1. `, or `- [ ] ` line continues the list. Pressing Enter on an empty list item exits the list.

Save behavior:
- **Auto-commit on save.** "Save" is triggered explicitly (top app bar checkmark) and on `onPause` if the buffer is dirty.
- Save writes the file, then runs `git add <path> && git commit -m "<message>"` against the local repo.
- Default commit message: `Update <relative/path/to/file.md>`. New files: `Add <path>`. Tappable to edit before committing.
- Push is **not** automatic. The repo can accumulate local commits until the user hits Push or Sync.

Back-navigation with unsaved changes shows a confirm dialog: Save / Discard / Cancel.

### 5. Non-markdown file viewer

- Images: full-screen Coil view with pinch-zoom. JPEG, PNG, WebP, GIF, AVIF.
- Plain text (`.txt`, `.json`, `.yml`, `.yaml`, `.toml`, `.csv`, source code extensions): monospace read-only text view. No syntax highlighting in v1.
- Anything else: "Preview not supported" with file size and a placeholder. No download/export action in v1 (deferred).

### 6. Repository status sheet

Bottom sheet showing:
- Current branch name
- Ahead / behind counts vs. remote tracking branch
- List of uncommitted changes (path + status: M / A / D / ??), tappable rows that open the file
- Buttons: **Pull**, **Push**, **Discard all changes** (with hard confirm)

## Sync semantics

- **Pull:** `git fetch` then fast-forward `git merge`. If a fast-forward isn't possible (divergent history), abort and show: "Remote has changes that conflict with your local commits. Conflict resolution is coming in a future release. For now, push your changes from another git client or discard local commits." This is the day-one merge-conflict story — punt cleanly.
- **Push:** straightforward `git push origin <branch>`. Surface auth failures clearly.
- **Auto-commit on save:** as described above. One commit per save. No squashing in v1.
- **No background sync.** Everything user-triggered (or triggered on pull-to-refresh).

## Auth

HTTPS only in v1. JGit uses `UsernamePasswordCredentialsProvider(username, pat)`. The PAT is fetched from EncryptedSharedPreferences for every git operation; never cached in memory longer than the operation.

If the host requires SSO/OAuth (e.g. some GitHub Enterprise setups), document that fine-grained PATs work and point at GitHub's PAT docs in the Add Repo screen.

## Error handling

- All git operations run on `Dispatchers.IO`, wrapped in `runCatching`, surfaced through a sealed `SyncResult` type to the UI.
- User-facing errors are translated; raw JGit messages go to logs (Timber, debug builds only — never log PATs or full URLs containing credentials).
- Network failures are distinguished from auth failures distinguished from merge failures.

## Settings screen

- Default commit author name + email (used for all repos in v1; per-repo override deferred)
- Theme: System / Light / Dark
- About: version, link to source

## Out of scope for v1 (note these explicitly in code comments where relevant)

- SSH key auth
- Merge conflict resolution UI
- File rename / move / delete (UI; the underlying git ops are straightforward when added)
- Multiple branches / branch switching (v1 stays on the default branch resolved at clone)
- Submodules
- LFS
- Diff viewer
- Search across repo
- Frontmatter-aware editing
- Image insertion from device into a repo
- Sharing files out to other apps
- Widget / quick capture
- Background / scheduled sync

## Development notes for Claude Code

1. Start with the data layer: Room entities, repository registry, PAT storage. Get the round-trip of "save a fake repo entry, retrieve it, decrypt the PAT" working before any git code.
2. Add JGit next, behind a `GitService` interface. Stub it for tests; the real implementation calls JGit. Implement clone first, then status, then commit, then pull, then push.
3. Build the Compose UI bottom-up: file browser before editor, editor before preview integration, preview before toolbar.
4. Markwon Editor's `MarkwonEditor` integrates with `EditText` more naturally than `BasicTextField`. It's acceptable to use `AndroidView { EditText(...) }` for the editor surface in v1 if Compose-native highlighting proves painful — flag the tradeoff in code, don't silently regress.
5. Test on a real device with a real GitHub repo (https://github.com/skylled/skylled-web) early and often. JGit on Android has historically had quirks around `sun.security` and JCE providers; if you hit `NoSuchAlgorithmException` style errors, BouncyCastle may need to be added.
6. Internal storage path: use `context.filesDir`, not `getExternalFilesDir`. Document the implication (uninstall wipes local clones) in the README and onboarding.

## Acceptance criteria for v1

- I can add a GitHub repo by URL + username + PAT, and it clones into the app.
- I can browse the repo's directory tree and see all files.
- I can open a markdown file, edit it, see live highlighting, toggle to preview, save, and have the change appear as a local git commit.
- I can create a new file and a new folder.
- I can pull and push, with clear errors when something goes wrong.
- The app survives process death mid-edit without losing the buffer (use `rememberSaveable` or a draft cache).
- PAT never appears in logs, never leaves EncryptedSharedPreferences except as a credential provider argument.
