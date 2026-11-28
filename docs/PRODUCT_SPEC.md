# Product Specification — My Comic Story

## Product purpose
A private, single-user Android studio that helps its owner create original English-language books and prepare them for publication and sale through Amazon Kindle Direct Publishing (KDP). This is a personal production tool, not a public multi-user service.

## Fixed product decisions
- App interface: Arabic only, with right-to-left (RTL) layout.
- Generated book content: English only, written as original natural English (not translated from Arabic).
- Primary audience: English-speaking readers in the US, UK, Europe, and other English-language markets.
- Personal use only; no public accounts, subscriptions, or multi-user features.
- Free-only requirement: no paid APIs, subscriptions, purchased credits, or hidden costs. Never promise unlimited free cloud AI.

## Creation options
- Formats: illustrated comic books and text-only novels.
- Age range selectable for each project: 3–5, 6–8, 9–12, 13–17, and 18+; allow a custom range if practical.
- Genres: adventure, fantasy, science fiction, mystery, detective, comedy, historical fiction, superheroes, children's stories, educational, animals and nature, mythology, drama, travel and exploration, light horror, romance where age-appropriate, plus a custom genre.
- Allow combining multiple genres.
- Adjustable story length, chapter count, and page count without an arbitrary app-imposed story-count cap.
- Standalone stories and connected series.

## Series continuity
- Store a series bible with world rules, character profiles, relationships, locations, timeline, and unresolved plot threads.
- Reuse character descriptions and visual references across installments.
- Track previous installments and run continuity checks before finalizing a new part.

## Editorial quality gates
Every manuscript must pass separate review stages before it is marked publication-ready:
1. English proofreading: spelling, grammar, punctuation, vocabulary, natural phrasing, age-appropriate readability.
2. Story review: plot logic, pacing, chronology, character motivation, consistency, and unresolved contradictions.
3. Final proofread of the complete manuscript, title, chapter headings, dialogue, cover text, and any text embedded in artwork.
- Keep the original draft and review suggestions; never silently replace approved text.
- Do not claim zero errors. Provide a review checklist and allow human approval before export.

## Cover and author identity
- Professional editable cover with title, saved default author name, and story-inspired artwork.
- Allow per-book author override without changing the default.
- Offer multiple cover layouts and editable typography, colors, and artwork.
- Validate cover dimensions and bleed against the selected KDP print format.

## Watermark
- Optional author-name watermark on every comic page and every applicable exported page.
- Controls for enable/disable, position, size, and opacity.
- Watermark must be embedded in final export, not only shown in preview.

## Audio
- English narration with selectable available voices (including male/female where the installed TTS engine supports them) and reading speed.
- Prefer Android on-device TextToSpeech for playback without paid services.
- Saving a narrated audio file is a separate capability and must be verified against the installed engine; do not promise it if the engine cannot export audio.

## Library, autosave, and backup
- Local-first private library for projects, series, drafts, artwork references, and exports.
- Autosave edits and recover drafts after an unexpected close.
- Backup and restore user projects.
- No artificial story-count limit; actual device storage is the practical limit.

## Export and KDP preparation
- Export editable DOCX, reflowable EPUB, print-ready PDF, and audio when technically supported.
- Provide separate export profiles for Kindle eBooks and print books.
- Validate trim size, margins, bleed, fonts, images, cover dimensions, page order, and metadata where applicable.
- Clearly explain that KDP acceptance, marketplace demand, and sales are not guaranteed by the app.
- KDP-supported formats and rules can change; keep export validation aligned with current official KDP requirements.

## Privacy and connectivity
- Keep projects on-device by default.
- Any optional online generation provider must be clearly disclosed, with its data handling and actual free-tier limits explained before use.
- Do not upload private manuscripts or images without explicit user action.

## Technical direction
- Native Android app using Kotlin and Jetpack Compose.
- Local persistence and on-device processing first.
- Provider abstraction for optional generation services, but no provider is integrated until it passes the free-only and privacy requirements.
- Automated build checks and manual device testing before calling any release complete.

## Milestones
1. Arabic RTL app shell and English-only project settings.
2. Project setup: format, age range, genres, story length, standalone/series.
3. Local data model, library, editing, and autosave.
4. Character/series bible and continuity tools.
5. Editorial review workflow.
6. Cover designer and watermark.
7. PDF/EPUB/DOCX export and KDP preflight validation.
8. Audio playback and verified audio-file export options.
9. Evaluate genuinely free text/art generation options and document all limits.
10. Build, test, and package a release APK.
