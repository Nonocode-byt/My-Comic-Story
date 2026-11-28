# My Comic Story

A private Android production studio for creating original English-language comic books and text novels, then preparing them for Amazon KDP.

## Fixed decisions
- Arabic-only interface with RTL layout.
- English-only story content for English-speaking readers.
- Personal, single-user use; no public user accounts.
- Comic books and text-only novels.
- Per-story age range, multiple genres, standalone stories, and connected series.
- Multi-stage English and story-continuity review before publication.
- Editable professional covers and optional author watermark.
- Autosave, local library, backups, and exports (PDF, EPUB, DOCX; audio where supported).
- Free-only policy: no paid APIs, subscriptions, purchased credits, or hidden fees.

## Important limitations
The app cannot guarantee error-free writing, KDP acceptance, sales, or unlimited free AI generation. Every manuscript requires final human approval. Online providers, if any, must disclose their data handling and free-tier limits. Audio-file export depends on the capabilities of the installed speech engine.

## Release readiness
The project is under active development and is **not release-ready**. The current implementation is an early foundation; the full creation, editing, export, and publishing workflow is not complete.

The [Release Checklist](docs/RELEASE_CHECKLIST.md) is the single source of truth for implemented features, automated checks, device verification, outstanding blockers, and release decisions. A feature is not considered complete merely because the project builds.

## Automated checks
GitHub Actions runs on pushes to `main`, pull requests targeting `main`, and manual dispatch. It runs unit tests before assembling the debug APK, then uploads the APK as a 30-day artifact. A failed test, build, or missing APK fails the workflow.

See [Android build workflow](.github/workflows/android-build.yml) and the [Release Checklist](docs/RELEASE_CHECKLIST.md).

## Build locally
Open the project in Android Studio and sync Gradle. To run the same main checks locally:

```bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon assembleDebug
```
