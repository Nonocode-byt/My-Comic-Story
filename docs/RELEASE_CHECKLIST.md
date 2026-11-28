# Release Checklist — My Comic Story

This file is the single source of truth for release readiness. Update it whenever a feature changes. A checkbox may be marked complete only when the implementation exists, the relevant automated checks pass, and the stated manual checks have been performed. A successful CI build alone does not prove the app works correctly on a physical device.

**Current release status: NOT READY — active development**

## 1. Automated quality gates

- [x] GitHub Actions runs on pushes to `main`, pull requests targeting `main`, and manual dispatch.
- [x] CI runs `testDebugUnitTest` before `assembleDebug`.
- [x] CI uploads the debug APK and fails if the APK artifact is missing.
- [x] CI uses limited repository permissions, a job timeout, and concurrency control.
- [x] Latest verified run for the hardened workflow: [run 46111879412](https://github.com/Nonocode-byt/My-Comic-Story/actions/runs/46111879412). Unit tests, APK assembly, and artifact upload succeeded. GitHub's final cleanup state was still in progress at the time of verification.
- [x] Add focused StoryPromptBuilder tests for comic formatting, series continuity, character/chapter references, defaults, and reference-data boundaries.
- [x] Add ChapterDraftPromptBuilder with tests for single-chapter focus, previous/future chapter context, character references, series continuity, and comic-panel output. The prompt is connected to each chapter editor; it prepares text for an external writing tool and does not generate prose.
- [x] Add Detekt Kotlin static-analysis reporting to CI; initially report-only while the current codebase is baselined.
- [x] Add Android Lint to CI; lint errors fail the workflow.
- [x] Add CodeQL Java/Kotlin security analysis on pushes, pull requests, and weekly schedule.
- [x] Configure Dependabot weekly updates for Gradle and GitHub Actions.
- [x] Add Gradle dependency graph submission to GitHub for dependency insights and Dependabot vulnerability alerts.
- [ ] Review Detekt findings, establish a baseline, and switch it to blocking mode after existing findings are addressed.
- [x] Verify the Android build and CodeQL workflow completed successfully for commit `7a7031a1c6bb3b96ec13417b3d799ad0780e68f5`.
- [x] Verify Gradle dependency graph submission completed successfully on retry after the repository setting was enabled.
- [ ] Verify the latest EPUB changes through the newly triggered CI runs.

## 2. Implemented foundation (not yet device-verified)

- [x] Arabic RTL Compose interface and project setup foundation.
- [x] Local story/project storage and autosave foundation.
- [x] Chapters and character records/editing foundation.
- [x] Cover selection and preview foundation.
- [x] PDF export and configurable author watermark foundation.
- [x] External folder selection and story-file organization foundation.
- [x] Local StoryValidator with initial unit tests.
- [x] Chapter-level local validation connected to the chapter editor: empty drafts, outline-only content, repeated paragraphs/sentences, repeated paragraphs from earlier chapters, placeholders, basic spacing/punctuation, and word count. Results are explicitly heuristic, not semantic proof.
- [x] StoryPromptBuilder for preparing an English story-generation prompt; this prepares instructions but does not generate story text.
- [x] Deterministic editable chapter-outline scaffold for short, medium, and long projects, carrying the premise, target age, genres, character names, comic/prose format, and series installment context. This is a template-based planning aid, not AI-generated prose.
- [ ] Verify each listed feature on a physical Android device and record device/OS/results.

## 3. Story creation and editorial quality

- [x] Build a structured English prompt from story settings, genres, characters, chapters, and existing manuscript.
- [ ] Connect a real story-generation provider or clearly scoped offline generation workflow.
- [ ] Confirm provider pricing/free-tier limits, terms, privacy, and data handling before integration.
- [x] Add a local outline-first scaffold and chapter editing flow; automated tests cover structure and context.
- [x] Add per-chapter prompt preparation in the editor, including prior/future chapter context and a copy action; this is not an AI generation integration.
- [ ] Verify outline editing and autosave on a physical Android device.
- [ ] Connect real chapter-by-chapter drafting with user approval through a verified free provider or documented offline workflow.
- [x] Implement a user-maintained Series Bible stored locally and injected into chapter-drafting prompts; semantic continuity checks remain unimplemented.
- [x] Expand local chapter repetition, placeholder, outline-status, and basic formatting checks with focused unit tests.
- [ ] Expand grammar, semantic continuity, plot-logic, and character checks; these require stronger language analysis than simple local patterns.
- [ ] Add final proofreading and human-review workflow.
- [ ] Never label heuristic checks as proof of global originality or guaranteed publication quality.

## 4. Export and publishing readiness

- [x] Initial PDF export foundation.
- [ ] Validate PDF layout, page breaks, cover, watermark, fonts, and long manuscripts.
- [x] Implement initial EPUB 3 reflowable ebook export with navigation, metadata, manuscript, chapter documents, and optional embedded cover.
- [ ] Validate EPUB package structure and rendering in multiple ebook readers; verify cover and long-manuscript behavior.
- [x] Implement initial editable DOCX export with WordprocessingML package, title/author, manuscript, chapter headings, and unit tests.
- [ ] Validate DOCX opening, page layout, and long-manuscript behavior in Microsoft Word and LibreOffice; physical-device export validation remains pending.
- [ ] Validate age-appropriate content and metadata for the selected audience.
- [ ] Add Amazon KDP preflight guidance and verify current formatting requirements before release.
- [ ] Test exported files in appropriate readers/viewers and inspect sample pages.
- [ ] Confirm the author explicitly approves the final manuscript and cover.

## 5. Device, privacy, and release checks

- [ ] Install and launch the APK on a physical Android device.
- [ ] Test create, edit, autosave, close/reopen, delete, and recovery flows.
- [ ] Test storage permissions, folder selection, and export destinations.
- [ ] Test offline behavior and all network-dependent behavior.
- [ ] Confirm no manuscript is uploaded without clear user consent.
- [ ] Check crashes, accessibility, RTL layout, and small-screen behavior.
- [ ] Produce a release build only after all required gates pass.
- [ ] Verify release artifact, version, and installation before calling the app release-ready.

## 6. Release decision

A release is **READY** only when all required items in sections 1, 4, and 5 are complete, all blocking defects are resolved, and the final CI run succeeds. Otherwise keep the status **NOT READY** and list outstanding blockers below.

### Current blockers / next actions

1. Finish and verify the current story-generation workflow; prompt preparation is not AI story generation.
2. Extend automated tests for StoryValidator and verify chapter prompt/editor behavior in CI.
3. Perform physical-device testing; no device test is claimed yet.
4. Validate EPUB and DOCX output in real readers/editors and complete the remaining publishing workflow.

### Verification log

| Date (UTC) | Commit / run | Result |
|---|---|---|
| 2026-11-28 | Workflow run [46111879412](https://github.com/Nonocode-byt/My-Comic-Story/actions/runs/46111879412) | Unit tests, debug APK assembly, and artifact upload succeeded; final workflow cleanup was still running when checked. |

| 2026-11-28 | ChapterDraftPromptBuilder + editor integration | Implemented and pushed; CI verification pending. |

| 2026-11-28 | Chapter-level StoryValidator + editor integration | Implemented and pushed; CI verification pending. |
| 2026-11-28 | GitHub quality/security tooling | Added Dependabot, CodeQL, Detekt, Android Lint, and Gradle dependency graph submission; CI verification pending. |
| 2026-11-28 | ChapterDraftPromptBuilder test | Corrected a case-sensitive expectation identified by CI; verification pending. |

| 2026-11-28 | Dependency graph retry [run 46113474246](https://github.com/Nonocode-byt/My-Comic-Story/actions/runs/46113474246) | Successful after the repository Dependency Graph setting was enabled. |
| 2026-11-28 | EPUB 3 export | Added reflowable EPUB packaging, navigation, metadata, chapter files, optional embedded cover, and an editor export action. Automated CI verification pending; reader/device validation not performed. |

| 2026-11-28 | DOCX export | Added editable WordprocessingML package, editor export action, folder destination, and unit tests. Automated CI and real-editor validation pending. |
| 2026-11-28 | EPUB cover correction | Fixed the embedded cover page to reference the actual image extension. Automated CI verification pending. |
