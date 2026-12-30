# Chat summary

Running summary of the conversation, kept lean so a new chat can pick up from here.
Branch: `rich-text` (continues from `ccr-fa459b3f-faju4j`, which continues from
`ccr-08fb97d1-3amr84`). `main` still only holds an empty README.

## Request

Android notes app: easily add notes; force-save button plus save when leaving the app or
pressing home; hide notes and lock/unlock them behind a PIN; open to other suggestions.

## Decisions (answered by the user)

| Topic | Choice |
| --- | --- |
| Tech stack | Kotlin + Jetpack Compose, Room database |
| PIN model | One PIN; hidden notes leave the main list and live in a PIN-protected section |
| Protection | Hidden notes encrypted on the device; forgotten PIN = notes unrecoverable |
| Extras | Search + pin to top, fingerprint unlock, trash with undo, dark mode + colours, undo/redo while editing |
| This summary | Markdown file in the repo (this file) |
| Building | Try the SDK in the cloud session + GitHub Actions workflow that builds a debug APK |

Session 2 choices:

| Topic | Choice |
| --- | --- |
| Next features | Export/import backup and checklists |
| Backup file | Always encrypted with a backup password; includes hidden notes when unlocked |
| Import | Merge: new notes are added, for notes in both the most recently edited wins |
| Checklist | A note can be switched between text and checklist (editor menu) |
| Ticked items | Stay in place, struck through |
| Phone test | Not tried on a phone yet |

Session 3 (other Claude account, 2026-12-30): the user has installed an APK on the phone and
asked for bold, italic and underline.

## Assumptions made

- Package/application id `com.deckers22.notes`, app name "Notes", min Android 8.0 (API 26).
- UI text is English and hard-coded in the Compose code (no translations yet).
- PIN is 4–8 digits. 5 wrong tries, then a delay of 30 s that doubles (max 1 hour).
- Hidden notes lock when the app goes to the background, and via a lock button.
- "Forgot PIN" in Settings erases the hidden notes and the PIN (only possible way out).
- Autosave happens on back, on pause (home, app switch, screen off); new empty notes are
  not saved. No save-while-typing timer.
- Undo/redo covers the note body, not the title; quick typing is undone per burst.
- Trash keeps notes 30 days. Hidden notes in the trash only show while unlocked.
- Android backup is off and screenshots are blocked while hidden notes are unlocked.
- Hiding/unhiding a note removes its "pinned" state.

Session 2 (backup and checklists):

- Backup password is at least 8 characters; there is no way to recover a forgotten one.
- The backup also contains notes that are in the trash. App settings (theme, PIN) are not
  in it. File name `notes-backup-YYYY-MM-DD.json` (JSON envelope, encrypted content).
- Hidden notes that are locked at export time are left out; the export dialog offers to
  unlock first. On import, hidden notes need the PIN (or a new PIN); they can be skipped.
- Import decides per note on "last edited" time; pin/colour/trash state comes along with
  the winning version.
- Checklist items are stored in the note text as lines starting with `[ ] ` or `[x] `.
- Text to checklist: every non-blank line becomes an item. Checklist to text: the ticks
  are dropped. Switching starts a fresh undo history.
- Items are added with Enter or "Add item", removed with the X; no drag-to-reorder.

Session 3 (bold/italic/underline):

- Works in the note text, not in titles or checklists. Turning a formatted note into a
  checklist removes the formatting, after a confirmation.
- Buttons sit below the text. With a selection they change it; without one they apply to
  what is typed next. Undo/redo covers formatting.
- The note text stays plain; formatting is a separate `formatting` column (e.g. `b0-4;bi10-12`),
  encrypted for hidden notes. Database version 3. Backups carry it as an extra field; the
  backup format version is unchanged, so old backups import and old apps ignore the field.
- Copy/paste takes plain text only.
- Signing: GitHub used a new debug key for every build, so no APK could update an installed
  one. The workflow now uses the secret `NOTES_KEYSTORE` (base64 PKCS12, alias `notes`).
  The repo is public: never commit the key. Losing it means a reinstall (backup first).

## State

- v1 implemented: list, editor, hidden notes, trash, settings (see `README.md`).
- Unit tests for encryption and undo history in `app/src/test`.
- Session 2: Google hosts are now reachable from the cloud session. With the Android SDK
  (platform 35, build-tools 35.0.0) installed, `./gradlew testDebugUnitTest assembleDebug`
  succeeds there without code changes: debug APK built, 15 unit tests pass.
- Maven Central sometimes answers 429 (rate limit) in the cloud session; re-running the
  build with `--max-workers=1` until the libraries are cached gets past it.
- Session 2 added checklists and backup export/import (app version 1.1, database
  version 2 with a migration that adds the `checklist` column).
- 35 unit tests pass (encryption, undo history, checklist format, backup file, merge rules).
- Still not tested on a device or emulator (the cloud session has no KVM, so no emulator):
  the new screens (checklist editor, backup dialogs, file picker) compile but have not been
  seen running. The APK also comes out of GitHub Actions (`.github/workflows/build.yml`).

- Session 3: version 1.2. GitHub never started the build (cause unknown), so it was built in the
  cloud session instead, signed with the user's key (`NOTES_KEYSTORE_FILE` = path of the .p12).
  That needs `dl.google.com`, `repo.maven.apache.org`, `plugins.gradle.org` etc. allowed in the
  Claude network settings; use the preinstalled `gradle` and retry on 429. All 47 unit tests
  pass. The database upgrade (2 to 3) and the
  formatting buttons have not been seen running on a device.

## Next step

- The user adds the `NOTES_KEYSTORE` secret, exports a backup, uninstalls the old app once,
  installs the newly signed APK and imports the backup. Later versions install as updates.
  (Secret added and backup exported on 2026-12-30.)
- After the user has tested 1.2 on the phone: move the `rich-text` code to `main` (agreed);
  keep the older branches.
- On 2026-12-30 GitHub left the build queued for over an hour without a machine; the workflow
  was switched from `ubuntu-latest` to `ubuntu-24.04` to try to get past that.

## To do (asked by the user, not built yet)

- Sorting options for the notes list: most recently edited, size.
- Show the number of words / the size of a note.

## Ideas not built

- Cloud backup, reminders, labels/folders, home-screen widget, Dutch translation,
  save-while-typing, drag-to-reorder checklist items, a maximum note size (see below).

## Known limits

- No maximum note size is enforced. A note above roughly 2 MB of text (hidden: ~1.5 MB)
  cannot be read back from the database; typing gets slow long before that. Offered a cap
  of e.g. 100,000 characters; the user has not decided.
