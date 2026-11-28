# Story Quality & Validation Engine

## Purpose
Review English-language manuscripts before export. The engine must report findings transparently and preserve the author's original text. A report is advisory until the author reviews and approves it.

## Current local checks
- Required title and at least one non-empty story text source.
- Empty chapter content and missing chapter titles.
- Exact repeated paragraphs and repeated sentences.
- Repeated spaces and common punctuation-spacing problems.
- A small set of high-confidence English spelling/usage hints.
- Registered character names that do not appear in the manuscript.
- Word count.
- Explicit notice that local checks cannot certify global originality or fully judge literary quality.

## Review categories and intended maturity

### 1. Mechanical English review
- Spelling, grammar, punctuation, capitalization, dialogue punctuation, and typography.
- Prefer high-confidence findings; avoid silently rewriting text.
- Every suggestion must show the original passage and a proposed correction.
- The author can accept, reject, or edit each suggestion independently.

### 2. Story logic and continuity
- Maintain a series bible: character profiles, relationships, locations, world rules, timeline, and unresolved plot threads.
- Compare each chapter against established facts and prior installments.
- Detect conflicting ages, names, relationships, locations, dates, object ownership, and character knowledge.
- Flag possible issues for human review rather than treating inference as certainty.

### 3. Character consistency
- Track canonical names, aliases, descriptions, goals, abilities, relationships, and development.
- Detect unexpected name variants and unexplained changes in character traits.
- Allow intentional character growth and explicitly recorded exceptions.

### 4. Repetition and originality assistance
- Detect exact and near-duplicate passages within the user's own manuscript and series.
- Identify repeated plot beats and overused phrasing as editorial warnings.
- Never claim that a local scan proves a story is globally original or plagiarism-free.
- External similarity checking must be optional, privacy-disclosed, and only use a provider after checking its real free-tier limits.

### 5. Literary review
- Assess premise clarity, conflict, pacing, stakes, scene purpose, emotional progression, dialogue, age suitability, and ending satisfaction.
- Provide chapter-level and whole-book feedback with examples.
- Distinguish objective errors from subjective editorial advice.

### 6. Final publication preflight
- Recheck title, author, front matter, chapter order, contents, spelling, dialogue, image captions, cover text, and export metadata.
- Validate layout separately for the selected KDP ebook or print profile.
- Do not label a book publication-ready while blockers remain unresolved.
- Preserve a dated report and the exact manuscript version reviewed.

## Quality gate statuses
- BLOCKED: missing required content or a clear structural problem.
- REVIEW: warnings remain and require author attention.
- READY FOR AUTHOR APPROVAL: automated checks have completed, but the author must still approve.
- APPROVED BY AUTHOR: explicit human approval after reading the manuscript.

## Privacy and cost rules
- Run deterministic checks locally and without paid APIs.
- Do not upload manuscripts or artwork automatically.
- Any future online editorial or generation service must be opt-in and disclose data handling, quotas, and cost before use.
- Never promise unlimited free AI generation or guaranteed KDP acceptance or sales.

## Next implementation stages
1. Add chapter-aware diagnostics and an issue list with navigation to the relevant passage.
2. Add editable character/series bible fields and continuity checks.
3. Add reviewed suggestions with accept/reject controls and immutable original drafts.
4. Add deeper English proofreading only when a genuinely free, privacy-compatible option is verified.
5. Add final manuscript and KDP export preflight checks.
