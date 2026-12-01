# PageSwipe - first Android test version

Native Kotlin, Jetpack Compose and Material 3 reading discovery for phones, tablets and foldables. Requires Android 8.0/API 26 or later; compile/target API 35.

## Build an APK on GitHub

1. Create a GitHub repository with `main` as its default branch.
2. Extract `PageSwipe-source.zip` and upload **its contents**, not the ZIP or an extra enclosing folder. The root must contain `settings.gradle.kts`, `app/` and `.github/workflows/build-android-apk.yml`.
3. Commit to `main`. Open **Actions > Build PageSwipe Android APK**. You can also select **Run workflow**.
4. Wait for **Test, lint and build debug APK** to succeed. Download **PageSwipe-v1-Fold-native-apk** from the completed run's artifacts.
5. Extract the artifact and install `app-debug.apk` on your Android device. Allow installation from the app you use to open that file.

The workflow installs Java 17, Android API 35 and Gradle 8.9. No local Android SDK is required. A build is **not verified** until this workflow succeeds. Compilation errors should be fixed from the run log before distribution.

This is a debug-signed test APK, not a production release. GitHub debug signing keys can change between runs, so updating an older test APK may require uninstalling it. **Export a local backup before uninstalling**, then restore after reinstalling. Do not place signing keys or secrets in this repository.

For local builds, install Java 17, Android SDK API 35 and Gradle 8.9, set `ANDROID_HOME`, then run `gradle testDebugUnitTest lintDebug assembleDebug`. This source package uses an explicitly versioned Gradle installation; it does not contain a Gradle wrapper.

## Included in this first test version

- Four themes: Vintage Study, Clean & Modern, Botanical Conservatory, Midnight Lounge.
- Optional personal photo using persistable Android document permission.
- 100 original catalog summaries, with 20 books per style; ISBN/page information is supplied only where available.
- Swipe calibration, explicit pass/read/save actions, early studio unlock after one rating.
- Recommendation ranking, a 16-point slow-burn penalty, Canvas radar and evolving reading personality.
- Five navigation destinations, with Matchmaker in the centre.
- Three-prompt Matchmaker: pace, reading rhythm and genre; random selection only among eligible unswiped books.
- Parallel Google Books/Open Library search, manual additions, title deduplication and CSV import.
- Personal shelf, DNF, completion/rating, chapter progress and three editable quote/vibe fields.
- Fold-aware layouts using available content width and reported separating/occluding fold bounds. Portrait stacks the complete dossier; large screens expose companion content.
- Native PCM lofi chords, subdued bass and filtered rain warmth; stops in the background. Mixer preferences are backed up.
- Automatic local profile saving and full, versioned native JSON export/restore.

## Local backup / restore

Open the palette button at the top right, then **Save local JSON backup**. Android asks where to save the file. Choose a device folder if you want a strictly local copy.

The native JSON includes the complete library, ratings, completed/DNF status, notes, chapter progress, styles, theme, DNA baseline, Matchmaker choices, navigation state and mixer preferences. Live DNA is recalculated on import instead of trusting derived metadata.

**Restore local JSON** validates the entire file and asks before replacing your profile. Invalid, oversized, duplicate-ID, unsupported-version or browser-preview backups are rejected. A corrupt automatic save is not silently overwritten.

Custom backdrop URIs are recorded but image bytes and device permissions are not embedded. Re-select the original photo on another device. Android operating-system/cloud app backup is disabled; the explicit JSON file is your portable backup.

Native backup format: `PageSwipeNativeProfile`, version `1`. Browser mockup backups (`PageSwipeDesignPreview`) are intentionally incompatible.

CSV requires `title,author` columns. Optional columns: `style` (enum name or displayed style), `pacing` (`BREAKNECK`, `STEADY`, `RELAXED`), `pages`, `isbn`. Quoted fields and embedded commas are supported. Duplicate titles are left unchanged. Missing genre defaults visibly to Fiction & Magic; review imported metadata.

## Important limitations / honest metadata

- This is an initial test implementation, not a production-ready or device-validated release. The Browser design is a visual reference, not proof of native rendering parity.
- Pacing, short-chapter tags and Reading DNA are editorial heuristics, not clinical measurements. Some catalogs lack edition/page/ISBN data; covers fall back to original styled spines.
- Live book APIs generally do not provide pace or chapter-length metadata. Unknown pacing is excluded from Matchmaker rather than invented. Add your own pacing/chapter tags to make a discovered book eligible.
- Reading in breaks is a reading preference, not a verified guarantee about chapter structure. Short daily chapters require the explicit editorial/user tag.
- Review summaries, ratings and verified review URLs are **not integrated**. Source-search buttons open a spoiler warning, then search for coverage. No reviewer endorsement or score is fabricated.
- Quote fields contain only text you enter. No copyrighted passages are bundled.
- There are no supplied late-act twist notes or verified tension/finish-time estimates. Progress gating is shown, but it is not an ebook reader.
- Accent randomisation and custom-photo image embedding are not implemented in this test build.
- Network search may be rate-limited. Partial provider failures are surfaced and local/other-provider results remain available.

## First-device test checklist

1. Test setup, all four themes, each calibration action and early unlock.
2. Fold/unfold on each tab, rotate, and try split-screen. Check controls avoid any actual separating hinge.
3. Check compact scrolling reaches synopsis, quote fields, review controls and progress.
4. Rate a slow-burn title Too Slow; confirm DNA/ranking changes.
5. Run all three Matchmaker prompts. Save/pass a result and verify it does not repeat; test an exhausted filter.
6. Search both providers; try airplane mode and provider failure. Confirm errors are visible.
7. Add a book, mark DNF, finish/rate, update progress and edit all three notes.
8. Export JSON, change theme/notes/library, restore, and compare. Reject malformed JSON and a browser-preview backup without losing current data.
9. Close/relaunch; verify automatic local restoration. Reinstall only after exporting JSON.
10. Play/mute audio, change layers, background the app and verify playback stops.

Focused JVM tests for catalog integrity, recommendations, Matchmaker, native backup validation/round-trips and CSV are included. Real-device UI, folding, SAF permissions and audio still require the checks above.
