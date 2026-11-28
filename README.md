# My Comic Story

An Android app for creating illustrated comic stories from a simple idea.

## Product goals
- Create stories in Arabic and English, with a per-story language choice.
- Offer multiple genres, story lengths, and page-count choices.
- Organize stories into chapters, scenes, and comic pages.
- Keep character appearance consistent across a story.
- Create an optional professional cover showing the story title, author name, and an image inspired by the story.
- Save a default author name in app settings, with an optional per-story override.
- Add a configurable author watermark to every exported page, including PDF output.
- No artificial limit on the number of stories stored by the app.

## Free-only requirement
The project must not require paid APIs, subscriptions, purchased credits, or hidden fees. Prefer open-source components and on-device processing where practical. Any genuinely free hosted service must be documented with its real usage limits. The app must never promise unlimited hosted AI generation for free.

## Current status
This repository is the clean Android project workspace. The first milestone is the app foundation and product specification. Image-generation and story-generation providers will be evaluated separately against the free-only requirement before integration.

## Planned milestones
1. Android app foundation and bilingual UI.
2. Story setup: idea, genre, language, length, and page count.
3. Story structure and editable comic-page model.
4. Character reference and visual consistency workflow.
5. Cover designer and author watermark.
6. PDF export and local story library.
7. Integrate only generation options that meet the free-only policy.

## Build
Open this repository in Android Studio and sync the Gradle project. The initial app scaffold uses Kotlin and Jetpack Compose.
