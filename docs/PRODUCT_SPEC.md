# Product Specification — My Comic Story

## Purpose
Turn a user's short idea into an illustrated comic story with editable text, scenes, pages, dialogue, a cover, and PDF export.

## Core user flow
1. Choose the interface language (Arabic or English).
2. Enter a story idea.
3. Choose the story language independently of the interface language.
4. Choose one or more genres.
5. Choose a length preset or a custom page count.
6. Generate or draft the story structure.
7. Review chapters, scenes, dialogue, and page order.
8. Create/select a cover design.
9. Export the story as a PDF.

## Genres
Adventure, science fiction, fantasy, comedy, mystery, light horror, romance, historical, detective, superheroes, children's stories, educational, animals, mythology, drama, travel and exploration. The list should be extensible and allow genre combinations.

## Story and page model
A story contains metadata, chapters, scenes, and ordered pages. A page may contain one or more panels, artwork references, dialogue, captions, and layout information. Users can edit text and reorder pages before export.

## Languages and direction
- Arabic and English are supported.
- Each story stores its own language.
- Arabic pages use RTL layout; English pages use LTR layout.
- UI language and story language are separate settings.
- Translation between Arabic and English is an explicit action that preserves the original version.

## Cover
Optional professional cover templates. The cover displays the story title and author name and uses an illustration based on story events. Allow choosing among layouts and replacing the cover art.

## Author identity and watermark
- Save a default author name in app settings.
- Use it automatically on new covers and every story page.
- Allow a per-story author override without changing the default.
- Watermark controls: enabled/disabled, position, size, and opacity.
- Watermark must be included in the final exported PDF on every page, not merely shown in the editor preview.

## Story library and limits
Do not impose an arbitrary app-level cap on the number of stories. Actual device storage and third-party provider limits must be explained honestly.

## Free-only policy
No paid API keys, subscriptions, purchased credits, or hidden costs. Prioritize open-source and on-device solutions. Hosted free tiers may be used only when their terms and limits are clear. Do not claim unlimited free cloud generation. If a feature cannot be delivered under this policy, disclose the limitation and provide a genuinely free alternative.

## Initial technical direction
- Native Android app using Kotlin and Jetpack Compose.
- Local-first story library.
- On-device PDF export.
- Provider abstraction for optional text/image generation.

## Milestones
1. Compile-ready Android shell and bilingual home screen.
2. Story setup and genre selection.
3. Local story data model and editing.
4. Cover and watermark configuration.
5. PDF export with watermark applied to all pages.
6. Evaluate and integrate free generation options.
